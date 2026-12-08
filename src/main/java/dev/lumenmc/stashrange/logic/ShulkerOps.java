package dev.lumenmc.stashrange.logic;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * Shulker-aware step of the quick stack. It reads the vanilla container component, which is also what
 * EasyShulkerBoxes / Item Interactions store, so it needs no extra dependency.
 * <ul>
 *   <li>Extract: what the player's shulkers hold goes to the container when it already has that item loose.
 *       What does not fit stays in the shulker.</li>
 *   <li>Insert: the player's loose items go into a container shulker that already holds them.</li>
 * </ul>
 */
public final class ShulkerOps {
    public static final int SLOTS = 27;

    private ShulkerOps() {}

    /** A single shulker box item (stacked boxes are left alone). */
    public static boolean isShulker(ItemStack s) {
        return s.getCount() == 1 && s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock;
    }

    /** Always read from the live stack: another mod may have changed it since the last look. */
    public static NonNullList<ItemStack> read(ItemStack box) {
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    public static void write(ItemStack box, NonNullList<ItemStack> items) {
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    /** Bulk storage: every slot holds a full stack of the same item (same components). Usually meant to stay as is. */
    public static boolean isUniformFull(ItemStack box) {
        NonNullList<ItemStack> items = read(box);
        ItemStack first = items.get(0);
        if (first.isEmpty()) return false;
        for (ItemStack s : items) {
            if (s.isEmpty() || !ItemStack.isSameItemSameComponents(s, first) || s.getCount() < s.getMaxStackSize()) return false;
        }
        return true;
    }

    private static boolean eligible(ItemStack st, boolean skipUniform) {
        return isShulker(st) && !(skipUniform && isUniformFull(st));
    }

    /** A loose (not shulker-held) stack of the same item and components. */
    private static boolean hasLoose(Container c, ItemStack st) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack t = c.getItem(i);
            if (!t.isEmpty() && !isShulker(t) && ItemStack.isSameItemSameComponents(t, st)) return true;
        }
        return false;
    }

    /**
     * Fills the container's shulkers with the player's loose items that they already hold. Shulkers are never emptied.
     *
     * @param invSlots player slots that may be touched (hotbar rule and locks already applied)
     * @return number of items moved; item types that moved are added to {@code movedTypes}
     */
    public static int pass(Container inv, IntPredicate invSlots, Container target, Predicate<ItemStack> allowed,
                           boolean skipUniform, Set<Item> movedTypes) {
        int moved = 0;
        // insert: loose player items into container shulkers that already hold them
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (!invSlots.test(i)) continue;
            ItemStack st = inv.getItem(i);
            if (st.isEmpty() || !st.getItem().canFitInsideContainerItems() || !allowed.test(st)) continue;
            ItemStack rest = st.copy();
            for (int j = 0; j < target.getContainerSize() && !rest.isEmpty(); j++) {
                ItemStack box = target.getItem(j);
                if (!eligible(box, skipUniform)) continue;
                NonNullList<ItemStack> inner = read(box);
                if (inner.stream().noneMatch(s -> ItemStack.isSameItemSameComponents(s, rest))) continue;
                int before = rest.getCount();
                insert(inner, rest);
                if (rest.getCount() != before) {
                    write(box, inner);
                    target.setChanged();
                }
            }
            int done = st.getCount() - rest.getCount();
            if (done > 0) {
                inv.setItem(i, rest.isEmpty() ? ItemStack.EMPTY : rest);
                moved += done;
                if (movedTypes != null) movedTypes.add(st.getItem());
            }
        }
        if (moved > 0) {
            inv.setChanged();
            target.setChanged();
        }
        return moved;
    }


    /** Partial stacks first, then empty slots; whatever does not fit stays in {@code rest}. */
    static void insert(NonNullList<ItemStack> inner, ItemStack rest) {
        for (ItemStack t : inner) {
            if (rest.isEmpty()) return;
            if (t.isEmpty() || !ItemStack.isSameItemSameComponents(t, rest)) continue;
            int n = Math.min(t.getMaxStackSize() - t.getCount(), rest.getCount());
            if (n <= 0) continue;
            t.grow(n);
            rest.shrink(n);
        }
        for (int i = 0; i < inner.size() && !rest.isEmpty(); i++) {
            if (!inner.get(i).isEmpty()) continue;
            int n = Math.min(rest.getCount(), rest.getMaxStackSize());
            inner.set(i, rest.copyWithCount(n));
            rest.shrink(n);
        }
    }
}
