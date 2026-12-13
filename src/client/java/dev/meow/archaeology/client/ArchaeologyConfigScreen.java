package dev.meow.archaeology.client;

import dev.meow.archaeology.ArchaeologyConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Cloth Config screen, opened from Mod Menu or from the button in Options. */
public final class ArchaeologyConfigScreen {
    private ArchaeologyConfigScreen() {
    }

    private static Component text(String key) {
        return Component.translatable("meow_archaeology.config." + key);
    }

    public static Screen create(Screen parent) {
        var game = ArchaeologyConfig.local().gameplay;
        var g = new ArchaeologyConfig.Gameplay();
        var builder = ConfigBuilder.create().setParentScreen(parent).setTitle(text("title"))
            .setSavingRunnable(ArchaeologyConfigScreen::saved);
        ConfigEntryBuilder entries = builder.entryBuilder();

        ConfigCategory play = builder.getOrCreateCategory(text("gameplay"));
        play.addEntry(entries.startTextDescription(text("gameplay.note")).build());
        play.addEntry(entries.startIntSlider(text("finds_chance"), game.findsChance, 0, 300)
            .setDefaultValue(g.findsChance).setTextGetter(v -> Component.literal(v + " %"))
            .setTooltip(text("finds_chance.tip")).setSaveConsumer(v -> game.findsChance = v).build());
        play.addEntry(entries.startIntSlider(text("otherworld_sites"), game.otherworldSites, 0, 300)
            .setDefaultValue(g.otherworldSites).setTextGetter(v -> Component.literal(v + " %"))
            .setTooltip(text("otherworld_sites.tip")).setSaveConsumer(v -> game.otherworldSites = v).build());
        play.addEntry(entries.startIntSlider(text("cleaning_seconds"), game.cleaningSeconds, 1, 10)
            .setDefaultValue(g.cleaningSeconds).setTextGetter(v -> Component.translatable("meow_archaeology.config.seconds", v))
            .setTooltip(text("cleaning_seconds.tip")).setSaveConsumer(v -> game.cleaningSeconds = v).build());
        play.addEntry(entries.startBooleanToggle(text("fast_brushes"), game.fastBrushes)
            .setDefaultValue(g.fastBrushes).setTooltip(text("fast_brushes.tip"))
            .setSaveConsumer(v -> game.fastBrushes = v).build());
        play.addEntry(entries.startBooleanToggle(text("otherworldly_brush"), game.otherworldlyBrush)
            .setDefaultValue(g.otherworldlyBrush).setTooltip(text("otherworldly_brush.tip"))
            .setSaveConsumer(v -> game.otherworldlyBrush = v).build());

        var own = ArchaeologyConfig.local().client;
        var c = new ArchaeologyConfig.Client();
        ConfigCategory client = builder.getOrCreateCategory(text("client"));
        client.addEntry(entries.startBooleanToggle(text("map_markers"), own.mapMarkers)
            .setDefaultValue(c.mapMarkers).setTooltip(text("map_markers.tip"))
            .setSaveConsumer(v -> own.mapMarkers = v).build());
        return builder.build();
    }

    private static void saved() {
        ArchaeologyConfig.save();
        // In singleplayer and LAN this game hosts the world, so its gameplay values apply to everyone in it.
        var server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            var values = ArchaeologyConfig.local().gameplay;
            server.execute(() -> server.getPlayerList().getPlayers().forEach(player ->
                ServerPlayNetworking.send(player, new ArchaeologyConfig.Sync(values))));
        }
    }
}
