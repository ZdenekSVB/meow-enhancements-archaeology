package dev.meow.archaeology.client;

import dev.meow.archaeology.ArchaeologyBrushItem;
import dev.meow.archaeology.ArchaeologyConfig;
import dev.meow.archaeology.BrushTier;
import dev.meow.archaeology.MeowArchaeology;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Keeps the client's gameplay values in line with the server and puts the settings button into Options. */
final class ArchaeologySettings {
    private ArchaeologySettings() {
    }

    static void initialize() {
        ClientPlayNetworking.registerGlobalReceiver(ArchaeologyConfig.Sync.TYPE, (packet, context) ->
            ArchaeologyConfig.useServerValues(packet.values()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ArchaeologyConfig.useOwnValues());
        // Players without Mod Menu still reach the settings from Options. The button goes in after the other mods'
        // (a later event phase), below any button another Meow mod already put in the top right corner.
        Identifier late = MeowArchaeology.id("after_other_mods");
        ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, late);
        ScreenEvents.AFTER_INIT.register(late, (client, screen, width, height) -> {
            if (!(screen instanceof OptionsScreen)) return;
            var label = Component.translatable("meow_archaeology.settings.open");
            int buttonWidth = client.font.width(label) + 16;
            long taken = Screens.getWidgets(screen).stream()
                .filter(w -> w instanceof Button && w.getX() + w.getWidth() >= width - 8 && w.getY() < 80).count();
            Screens.getWidgets(screen).add(Button.builder(label, b -> client.gui.setScreen(ArchaeologyConfigScreen.create(screen)))
                .bounds(width - buttonWidth - 6, 5 + 24 * (int) Math.min(taken, 3), buttonWidth, 20).build());
        });
        // A brush whose speed is turned off in the settings says so.
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (stack.getItem() instanceof ArchaeologyBrushItem brush && brush.tier.strokeInterval < BrushTier.VANILLA_STROKE_INTERVAL
                && !ArchaeologyConfig.gameplay().fastBrushes) {
                lines.add(Component.translatable("meow_archaeology.tooltip.speed_off").withStyle(ChatFormatting.DARK_GRAY));
            }
        });
    }
}
