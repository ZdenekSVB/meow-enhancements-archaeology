package dev.meow.archaeology.client;

import dev.meow.archaeology.ArchaeologyContent;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public final class MeowArchaeologyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ArchaeologyContent.TABLE_MENU, ArchaeologistTableScreen::new);
    }
}
