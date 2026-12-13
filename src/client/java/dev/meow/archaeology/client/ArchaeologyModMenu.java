package dev.meow.archaeology.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Loaded only when Mod Menu is installed: its mod list then opens the settings screen. */
public final class ArchaeologyModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ArchaeologyConfigScreen::create;
    }
}
