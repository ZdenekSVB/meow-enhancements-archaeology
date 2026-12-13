package dev.meow.archaeology.client;

import dev.meow.archaeology.ArchaeologyContent;
import java.util.Objects;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;

public final class MeowArchaeologyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // MC 26.4 keeps the screen of each menu type in a client registry.
        MenuScreens.ScreenConstructor<?, ?> screen = (MenuScreens.ScreenConstructor<dev.meow.archaeology.workshop.ArchaeologistTableMenu, ArchaeologistTableScreen>) ArchaeologistTableScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, ResourceKey.create(ClientRegistries.MENU_SCREEN,
            Objects.requireNonNull(BuiltInRegistries.MENU.getKey(ArchaeologyContent.TABLE_MENU))), screen);
        ArchaeologySettings.initialize();
        dev.meow.archaeology.client.compat.MapMarkers.initialize();
    }
}
