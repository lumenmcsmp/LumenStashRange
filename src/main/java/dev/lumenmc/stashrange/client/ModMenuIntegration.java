package dev.lumenmc.stashrange.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.lumenmc.stashrange.client.gui.OptionsScreen;
import net.fabricmc.loader.api.FabricLoader;

/** Only loaded when Mod Menu is installed. The options screen needs LumenUI, so without it there is no config button. */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        if (!FabricLoader.getInstance().isModLoaded("lumenui")) return parent -> null;
        return OptionsScreen::create;
    }
}
