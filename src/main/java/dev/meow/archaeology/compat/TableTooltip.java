package dev.meow.archaeology.compat;

import dev.meow.archaeology.ArchaeologyTags;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import dev.meow.archaeology.workshop.ArtifactAssembly;
import dev.meow.archaeology.ArchaeologyContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * What Jade and WTHIT show under the archaeologist's table. The client does not know what lies in a table it has not
 * opened, so the server writes a few values through Jade's or WTHIT's own data request ({@link #write}); without
 * either mod on the server, the tooltip simply has no extra lines.
 */
public final class TableTooltip {
    private TableTooltip() {
    }

    /** Server side: the state of the table, in the tag Jade or WTHIT sends to the player looking at it. */
    public static void write(CompoundTag data, ArchaeologistTableBlockEntity table) {
        ItemStack fragment = table.getItem(ArchaeologistTableBlockEntity.FRAGMENT);
        data.putInt("progress", table.progress());
        data.putInt("total", table.total());
        if (!fragment.isEmpty()) data.putString("fragment", BuiltInRegistries.ITEM.getKey(fragment.getItem()).toString());
        data.putBoolean("brush", table.getItem(ArchaeologistTableBlockEntity.BRUSH).is(ArchaeologyTags.BRUSHES));
        data.putBoolean("full", table.firstFreeGridSlot() < 0);
        var grid = (java.util.function.IntFunction<ItemStack>) i -> table.getItem(ArchaeologistTableBlockEntity.GRID + i);
        Artifact target = ArtifactAssembly.target(grid);
        if (target != null) {
            data.putString("artifact", BuiltInRegistries.ITEM.getKey(ArchaeologyContent.ARTIFACTS.get(target)).toString());
            data.putInt("pieces", ArtifactAssembly.count(grid).getOrDefault(target, 0));
            data.putInt("needed", target.piecesNeeded());
        }
    }

    /** Client side: at most two lines, in the series style (state grey, the artifact being built dark grey, a ready one aqua). */
    public static List<Component> lines(CompoundTag data) {
        if (!data.contains("progress")) return List.of();
        var lines = new ArrayList<Component>();
        boolean hasFragment = data.contains("fragment");
        String state;
        if (!hasFragment) state = "idle";
        else if (!data.getBooleanOr("brush", false)) state = "no_brush";
        else if (data.getBooleanOr("full", false)) state = "full";
        else state = "cleaning";
        if (state.equals("cleaning")) {
            int total = Math.max(1, data.getIntOr("total", 1));
            lines.add(Component.translatable("meow_archaeology.tooltip.table.cleaning", data.getIntOr("progress", 0) * 100 / total)
                .withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("meow_archaeology.tooltip.table." + state).withStyle(ChatFormatting.GRAY));
        }
        // The items themselves are listed by Jade and WTHIT (container contents), so they are not repeated here.
        if (data.contains("artifact")) {
            int pieces = data.getIntOr("pieces", 0), needed = data.getIntOr("needed", 1);
            Component artifact = name(data.getStringOr("artifact", ""));
            lines.add(pieces >= needed
                ? Component.literal("✦ ").append(Component.translatable("meow_archaeology.tooltip.table.ready", artifact)).withStyle(ChatFormatting.DARK_AQUA)
                : Component.translatable("meow_archaeology.tooltip.table.assembling", artifact, pieces, needed).withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    private static Component name(String id) {
        var key = Identifier.tryParse(id);
        return key == null ? Component.literal(id) : new ItemStack(BuiltInRegistries.ITEM.getValue(key)).getHoverName();
    }
}
