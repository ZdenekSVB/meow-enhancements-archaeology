package dev.meow.archaeology.compat;

import dev.meow.archaeology.ArchaeologyConfig;
import dev.meow.archaeology.ArchaeologyTags;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The line Jade and WTHIT show under suspicious blocks of the Nether and the End: only a netherite brush uncovers them.
 * Everything is known on the client: the block tag, and for suspicious gravel the dimension (vanilla has no dig sites
 * in the Nether or the End, so a suspicious block there is one of this mod's sites).
 */
public final class SuspiciousTooltip {
    private SuspiciousTooltip() {
    }

    public static List<Component> lines(BlockState state, Level level) {
        if (!ArchaeologyConfig.gameplay().otherworldlyBrush) return List.of();
        boolean otherworldly = state.is(ArchaeologyTags.NEEDS_OTHERWORLDLY_BRUSH)
            || state.getBlock() instanceof BrushableBlock && (level.dimension() == Level.NETHER || level.dimension() == Level.END);
        return otherworldly ? List.of(Component.translatable("meow_archaeology.tooltip.needs_netherite_brush").withStyle(ChatFormatting.GRAY))
            : List.of();
    }
}
