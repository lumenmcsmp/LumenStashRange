package dev.lumenmc.stashrange.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/**
 * Adds a button to a vanilla screen. With LumenUI the player can hide or drag it (Mod Menu, LumenUI, "Screen buttons");
 * without it the button just sits at its default spot. Only {@link Lib} touches LumenUI classes.
 */
final class UiButtons {
    private UiButtons() {
    }

    static void add(Screen screen, String id, String nameKey, AbstractWidget button, Supplier<int[]> defaultPos) {
        add(screen, id, nameKey, button, defaultPos, false);
    }

    /**
     * @param hiddenByDefault the button starts hidden the first time; the player turns it on in LumenUI, "Screen buttons".
     *                        Without LumenUI there is no way to turn it on, so it is shown.
     */
    static void add(Screen screen, String id, String nameKey, AbstractWidget button, Supplier<int[]> defaultPos,
                    boolean hiddenByDefault) {
        if (FabricLoader.getInstance().isModLoaded("lumenui")) {
            Lib.add(screen, id, nameKey, button, defaultPos, hiddenByDefault);
            return;
        }
        Screens.getWidgets(screen).add(button);
        Runnable place = () -> {
            int[] p = defaultPos.get();
            button.setX(p[0]);
            button.setY(p[1]);
        };
        place.run();
        ScreenEvents.beforeExtract(screen).register((s, g, mx, my, dt) -> place.run());
    }

    private static final class Lib {
        static void add(Screen screen, String id, String nameKey, AbstractWidget button, Supplier<int[]> defaultPos,
                        boolean hiddenByDefault) {
            if (hiddenByDefault) hideOnFirstRun(id);
            dev.lumenmc.ui.overlay.ScreenButtons.add(screen, id, Component.translatable(nameKey), button, defaultPos);
        }

        /** Saves "hidden" for the id once, unless the player already has a saved choice for it. */
        private static void hideOnFirstRun(String id) {
            var cfg = ClientConfig.get();
            if (cfg.unloadButtonSeeded) return;
            cfg.unloadButtonSeeded = true;
            ClientConfig.save();
            var prefs = dev.lumenmc.ui.overlay.ButtonStore.prefs();
            if (prefs.savedIds().contains(id)) return;
            prefs.setEnabled(id, false);
            dev.lumenmc.ui.overlay.ButtonStore.save();
        }
    }
}
