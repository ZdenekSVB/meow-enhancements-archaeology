package dev.meow.archaeology.compat;

import dev.meow.archaeology.ArchaeologyConfig;
import dev.meow.archaeology.site.OtherworldlyBrushable;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The line Jade and WTHIT show under suspicious blocks that only a netherite brush uncovers. The server decides (the
 * loot table is known only there), so suspicious sand that other mods put in the End is not marked by mistake.
 */
public final class SuspiciousTooltip {
    static final String KEY = "meow_archaeology_otherworldly";

    private SuspiciousTooltip() {
    }

    /** Server side: marks the data when this suspicious block needs an otherworldly brush. */
    public static void write(CompoundTag data, BlockEntity entity) {
        if (entity instanceof OtherworldlyBrushable block && block.meow_archaeology$needsOtherworldlyBrush()) data.putBoolean(KEY, true);
    }

    public static List<Component> lines(CompoundTag data) {
        if (!ArchaeologyConfig.gameplay().otherworldlyBrush || !data.getBooleanOr(KEY, false)) return List.of();
        return List.of(Component.translatable("meow_archaeology.tooltip.needs_netherite_brush").withStyle(ChatFormatting.GRAY));
    }
}
