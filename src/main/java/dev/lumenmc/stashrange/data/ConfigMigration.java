package dev.lumenmc.stashrange.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** One-time copy of a config file from the mod's old name (stashrange*) to the new one (lumenstashrange*). */
public final class ConfigMigration {
    private ConfigMigration() {}

    /** Copies {@code old} to {@code current} when only the old one exists. Never deletes the old file. True when copied. */
    public static boolean migrate(Path old, Path current) {
        try {
            if (Files.exists(old) && !Files.exists(current)) {
                Files.copy(old, current);
                return true;
            }
        } catch (IOException ignored) {
            // keep going with defaults
        }
        return false;
    }

    /** Same, for a config directory and a file name pair. */
    public static boolean migrate(Path dir, String oldName, String newName) {
        return migrate(dir.resolve(oldName), dir.resolve(newName));
    }
}
