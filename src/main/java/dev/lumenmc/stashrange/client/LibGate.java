package dev.lumenmc.stashrange.client;

import dev.lumenmc.stashrange.client.gui.StashPanelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Only called when LumenUI is installed. Constructing the screen straight from {@link LumenStashRangeClient} made the
 * JVM verifier load StashPanelScreen (a LumenUI subclass) while linking that class, which crashed without the library.
 */
final class LibGate {
    private LibGate() {
    }

    static void openPanel(Minecraft client, Screen from) {
        client.setScreenAndShow(new StashPanelScreen(from));
    }
}
