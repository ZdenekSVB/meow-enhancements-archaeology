package dev.meow.archaeology;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/**
 * Extra finds for suspicious blocks, kept as plain loot tables in {@code data/meow_archaeology/loot_table/archaeology/}.
 *
 * <p>Every time a suspicious block decides what it hides, its own loot table rolls as usual. Then the matching
 * table of this mod rolls with the same parameters (luck, brush): {@code minecraft:archaeology/desert_pyramid}
 * is matched by {@code meow_archaeology:archaeology/desert_pyramid}, any other namespace by
 * {@code meow_archaeology:archaeology/<namespace>/<path>}. If it gives something, that replaces the original
 * find; most rolls hit its {@code minecraft:empty} entry and the original find stays. Vanilla tables are never
 * rewritten, so what other mods and datapacks add to them still drops.
 */
public final class ArchaeologyLoot {
    private ArchaeologyLoot() {
    }

    public static @Nullable ResourceKey<LootTable> extraTable(ResourceKey<LootTable> original) {
        Identifier id = original.identifier();
        if (id.getNamespace().equals(MeowArchaeology.MOD_ID) || !id.getPath().startsWith("archaeology/")) return null;
        String path = id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? id.getPath()
            : "archaeology/" + id.getNamespace() + "/" + id.getPath().substring("archaeology/".length());
        return ResourceKey.create(Registries.LOOT_TABLE, MeowArchaeology.id(path));
    }

    public static ObjectArrayList<ItemStack> extraFinds(ServerLevel level, @Nullable ResourceKey<LootTable> original,
                                                        LootParams params, long seed) {
        if (original == null) return new ObjectArrayList<>();
        ResourceKey<LootTable> key = extraTable(original);
        if (key == null) return new ObjectArrayList<>();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        if (table == LootTable.EMPTY) return new ObjectArrayList<>();
        // Keep seeded blocks deterministic, but do not reuse the exact seed of the original roll.
        return table.getRandomItems(params, seed == 0L ? 0L : seed * 31L + 0x4D454F57L);
    }
}
