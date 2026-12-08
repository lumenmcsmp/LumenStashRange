package dev.lumenmc.stashrange;

import dev.lumenmc.stashrange.data.ConfigMigration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigMigrationTest {
    @Test
    void copiesOldOnceAndKeepsIt(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("stashrange.json"), "{\"range\":7}");
        assertTrue(ConfigMigration.migrate(dir, "stashrange.json", "lumenstashrange.json"));
        assertEquals("{\"range\":7}", Files.readString(dir.resolve("lumenstashrange.json")));
        assertTrue(Files.exists(dir.resolve("stashrange.json")));
        Files.writeString(dir.resolve("lumenstashrange.json"), "{\"range\":9}");
        assertFalse(ConfigMigration.migrate(dir, "stashrange.json", "lumenstashrange.json"));
        assertEquals("{\"range\":9}", Files.readString(dir.resolve("lumenstashrange.json")));
    }

    @Test
    void nothingToMigrate(@TempDir Path dir) {
        assertFalse(ConfigMigration.migrate(dir, "stashrange.json", "lumenstashrange.json"));
        assertFalse(Files.exists(dir.resolve("lumenstashrange.json")));
    }
}
