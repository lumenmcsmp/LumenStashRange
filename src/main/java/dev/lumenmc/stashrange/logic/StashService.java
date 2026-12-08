package dev.lumenmc.stashrange.logic;

import dev.lumenmc.stashrange.data.StashConfig;
import dev.lumenmc.stashrange.net.StashResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/** Finds storage near a player and runs a stack/restock pass, all inside the current tick. */
public final class StashService {
    public static final int STACK = 0;
    public static final int RESTOCK = 1;
    private static final int OFFHAND = 40;

    private StashService() {}

    /** Item types each player moved with their last quick stack, so Restock (FILL) can bring them back. */
    private static final Map<UUID, Set<Item>> STASHED = new HashMap<>();

    /** Drops the memory of a player who left. */
    public static void forget(UUID player) {
        STASHED.remove(player);
    }

    private record Source(BlockPos pos, Container container, double distSqr) {}

    public static StashResult run(ServerPlayer player, int mode, long lockedMask, String itemId) {
        StashConfig cfg = StashConfig.get();
        ServerLevel level = player.level();
        List<Source> sources = findContainers(player, level, cfg);
        Inventory inv = player.getInventory();

        Predicate<ItemStack> allowed = s -> {
            String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
            return (itemId.isEmpty() || itemId.equals(id)) && !cfg.blacklist.contains(id);
        };
        int moved = 0;
        Set<BlockPos> touchedSet = new LinkedHashSet<>();
        if (mode == STACK) {
            IntPredicate stackSlots = i -> i < 36
                    && (cfg.stackHotbar || !Inventory.isHotbarSlot(i))
                    && (lockedMask & (1L << i)) == 0;
            Set<Item> movedTypes = new HashSet<>();
            for (Source src : sources) {
                // shulkers first: items that a container shulker already holds stay inside shulkers
                int n = 0;
                if (cfg.shulkerExtract)
                    n += ShulkerOps.pass(inv, stackSlots, src.container(), allowed, cfg.shulkerSkipUniformFull, movedTypes);
                n += StashOps.stack(inv, stackSlots, src.container(), allowed, movedTypes);
                if (n > 0) {
                    moved += n;
                    touchedSet.add(src.pos());
                }
            }
            if (!movedTypes.isEmpty()) STASHED.computeIfAbsent(player.getUUID(), k -> new HashSet<>()).addAll(movedTypes);
        } else {
            moved = restock(player, inv, sources, cfg, allowed, touchedSet, lockedMask);
        }
        if (moved > 0) player.containerMenu.broadcastChanges();
        List<BlockPos> touched = new ArrayList<>(touchedSet);
        if (touched.size() > 64) touched = touched.subList(0, 64);
        return new StashResult(mode, moved, touchedSet.size(), touched, sources.size(), cfg.range);
    }

    /**
     * Pass 1 tops up partial stacks from every container (nearest first). Then, depending on the mode, pass 2 brings
     * new stacks into free slots: FILL only for item types you carry or just stashed, TAKE_ALL for everything.
     */
    private static int restock(ServerPlayer player, Inventory inv, List<Source> sources, StashConfig cfg,
                               Predicate<ItemStack> allowed, Set<BlockPos> touched, long lockedMask) {
        IntPredicate topUpSlots = i -> i < 36 || i == OFFHAND;
        int moved = 0;
        for (Source src : sources) {
            int n = StashOps.restock(inv, topUpSlots, src.container(), allowed);
            if (n > 0) {
                moved += n;
                touched.add(src.pos());
            }
        }
        if (cfg.restockMode == StashConfig.RestockMode.TOP_UP) return moved;

        Predicate<ItemStack> wanted = allowed;
        if (cfg.restockMode == StashConfig.RestockMode.FILL) {
            Set<Item> types = new HashSet<>(STASHED.getOrDefault(player.getUUID(), Set.of()));
            for (int i = 0; i < 36; i++) if (!inv.getItem(i).isEmpty()) types.add(inv.getItem(i).getItem());
            if (!inv.getItem(OFFHAND).isEmpty()) types.add(inv.getItem(OFFHAND).getItem());
            wanted = s -> types.contains(s.getItem()) && allowed.test(s);
        }
        // a locked slot is reserved: new stacks are never brought into it, even when it is empty
        IntPredicate newSlots = i -> (i >= 9 && i < 36 || (cfg.restockFillHotbar && Inventory.isHotbarSlot(i)))
                && (lockedMask & (1L << i)) == 0;
        for (Source src : sources) {
            int n = StashOps.pull(inv, newSlots, src.container(), wanted, cfg.restockKeepFreeSlots);
            if (n > 0) {
                moved += n;
                touched.add(src.pos());
            }
        }
        return moved;
    }

    /**
     * A container is only touched if reading it cannot have side effects: an unopened loot table would be generated
     * by the first {@code getItem}, so it must be rejected before anything reads the contents.
     */
    private static boolean isUsable(ServerPlayer player, ServerLevel level, BlockEntity be) {
        if (be.isRemoved() || !(be instanceof Container)) return false;
        if (be instanceof RandomizableContainer r && r.getLootTable() != null) return false;
        if (be instanceof BaseContainerBlockEntity b && !b.canOpen(player)) return false;
        return player.mayInteract(level, be.getBlockPos());
    }

    private static List<Source> findContainers(ServerPlayer player, ServerLevel level, StashConfig cfg) {
        int range = cfg.range;
        BlockPos origin = player.blockPosition();
        double maxSqr = (double) range * range;
        int minCx = (origin.getX() - range) >> 4, maxCx = (origin.getX() + range) >> 4;
        int minCz = (origin.getZ() - range) >> 4, maxCz = (origin.getZ() + range) >> 4;
        Set<BlockPos> done = new HashSet<>();
        List<Source> out = new ArrayList<>();

        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : new ArrayList<>(chunk.getBlockEntities().values())) {
                    BlockPos pos = be.getBlockPos();
                    if (be.isRemoved() || done.contains(pos) || !(be instanceof Container)) continue;
                    double d = Vec3.atCenterOf(pos).distanceToSqr(player.position());
                    if (d > maxSqr) continue;
                    if (!cfg.containerTypes.contains(String.valueOf(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType())))) continue;
                    if (!isUsable(player, level, be)) continue;

                    BlockState state = level.getBlockState(pos);
                    Container container = (Container) be;
                    if (state.getBlock() instanceof ChestBlock chestBlock) {
                        if (ChestBlock.isChestBlockedAt(level, pos)) continue;
                        if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                            BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
                            if (ChestBlock.isChestBlockedAt(level, other)) continue;
                            BlockEntity otherBe = level.getBlockEntity(other);
                            // Reading the combined container touches both halves, so both must pass every check.
                            if (otherBe == null || !isUsable(player, level, otherBe)) continue;
                            done.add(other);
                        }
                        Container combined = ChestBlock.getContainer(chestBlock, state, level, pos, false);
                        if (combined == null) continue;
                        container = combined;
                    }
                    done.add(pos);
                    out.add(new Source(pos, container, d));
                }
            }
        }
        out.sort(Comparator.comparingDouble(Source::distSqr));
        return out;
    }
}
