package dev.lumenmc.stashrange.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.lumenmc.stashrange.LumenStashRange;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;

/** Per-player settings at config/lumenstashrange-client.json. */
public final class ClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ClientConfig instance = new ClientConfig();

    /** Inventory slots (0-35, 40 = offhand) that quick stack must never move. Alt+click a slot to toggle. */
    public TreeSet<Integer> lockedSlots = new TreeSet<>();
    /** Play the flying-item particles and the pickup sound. */
    public boolean animation = true;
    /** Tint the whole locked slot red; off = only the small corner mark (the default). */
    public boolean lockTintSlot = false;
    /** Play the pickup sound after a quick stack or restock. */
    public boolean sound = true;
    /** The unload button was already set to hidden once (first run), so the player's later choice is respected. */
    public boolean unloadButtonSeeded = false;

    public static ClientConfig get() {
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("lumenstashrange-client.json");
    }

    public static void load() {
        dev.lumenmc.stashrange.data.ConfigMigration.migrate(file().getParent(), "stashrange-client.json", "lumenstashrange-client.json");
        loadFile(file());
    }

    /** {@link #load()} for an explicit file (tests). A broken file is copied aside, because the next save replaces it. */
    public static void loadFile(Path file) {
        try {
            if (Files.exists(file)) {
                ClientConfig read = GSON.fromJson(Files.readString(file), ClientConfig.class);
                if (read != null && read.lockedSlots != null) instance = read;
            }
        } catch (IOException | RuntimeException e) {
            Path backup = file.resolveSibling(file.getFileName() + ".broken");
            LumenStashRange.LOGGER.error("Could not read {}, using defaults; a copy is kept at {}", file, backup, e);
            try {
                Files.copy(file, backup, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException copy) {
                LumenStashRange.LOGGER.error("Could not back up {}", file, copy);
            }
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(instance));
        } catch (IOException e) {
            LumenStashRange.LOGGER.error("Could not write {}", file(), e);
        }
    }

    /** Mask sent with every request; TidyUp's locks win when it is installed (one set of locks for both mods). */
    public long lockedMask() {
        if (tidyUp()) {
            Object m = tidy("mask");
            if (m instanceof Long l) {
                // bit 36 there = offhand, bit 40 here
                return (l & (1L << 36)) != 0 ? (l & ~(1L << 36)) | (1L << 40) : l;
            }
        }
        return dev.lumenmc.stashrange.client.gui.LockGrid.mask(lockedSlots);
    }

    public boolean isLocked(int slot) {
        if (tidyUp() && tidy("isLocked", slot) instanceof Boolean b) return b;
        return lockedSlots.contains(slot);
    }

    /** Toggles a slot lock (in TidyUp's store when installed). False when that slot cannot be locked. */
    public boolean toggleLock(int slot) {
        if (!dev.lumenmc.stashrange.client.gui.LockGrid.lockable(slot)) return false;
        if (tidyUp() && tidy("toggle", slot) != null) return true;
        return dev.lumenmc.stashrange.client.gui.LockGrid.toggle(lockedSlots, slot);
    }

    public int lockCount() {
        if (tidyUp() && tidy("mask") instanceof Long l) return Long.bitCount(l);
        return lockedSlots.size();
    }

    public void clearLocks() {
        if (tidyUp() && tidy("clear") != null) return;
        lockedSlots.clear();
    }

    public static boolean tidyUp() {
        return FabricLoader.getInstance().isModLoaded("lumentidyup") || FabricLoader.getInstance().isModLoaded("tidyup");
    }

    /** LumenTidyUp's LockStore, falling back to the old TidyUp 0.3.x class. */
    private static Class<?> lockStore() throws ClassNotFoundException {
        try {
            return Class.forName("dev.lumenmc.tidyup.client.LockStore");
        } catch (ClassNotFoundException e) {
            return Class.forName("dev.leivur.tidyup.client.LockStore");
        }
    }

    /** Calls a static method of TidyUp's LockStore by reflection (it is optional). Null when it fails; void methods return TRUE. */
    private static Object tidy(String method, int... args) {
        try {
            Class<?> c = lockStore();
            Object r = args.length == 0 ? c.getMethod(method).invoke(null) : c.getMethod(method, int.class).invoke(null, args[0]);
            return r == null ? Boolean.TRUE : r;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
