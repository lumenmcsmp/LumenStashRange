package dev.leivur.stashrange.client;

import dev.leivur.stashrange.client.gui.StashPanelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Only called when LeivurUI is installed. Constructing the screen straight from {@link StashRangeClient} made the
 * JVM verifier load StashPanelScreen (a LeivurUI subclass) while linking that class, which crashed without the library.
 */
final class LibGate {
    private LibGate() {
    }

    static void openPanel(Minecraft client, Screen from) {
        client.setScreenAndShow(new StashPanelScreen(from));
    }
}
