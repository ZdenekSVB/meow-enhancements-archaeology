package dev.meow.archaeology;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
 * {@code meow_archaeology:archaeology/<namespace>/<path>}. Tables spelled {@code archaelogy/} (Dungeons and Taverns) are
 * matched the same way. If it gives something, that replaces the original
 * find; most rolls hit its {@code minecraft:empty} entry and the original find stays. Vanilla tables are never
 * rewritten, so what other mods and datapacks add to them still drops.
 */
public final class ArchaeologyLoot {
    private ArchaeologyLoot() {
    }

    /** Folders of suspicious-block tables; Dungeons and Taverns keeps its own in a misspelled one. */
    private static final List<String> FOLDERS = List.of("archaeology/", "archaelogy/");

    public static @Nullable ResourceKey<LootTable> extraTable(ResourceKey<LootTable> original) {
        Identifier id = original.identifier();
        if (id.getNamespace().equals(MeowArchaeology.MOD_ID)) return null;
        String folder = FOLDERS.stream().filter(id.getPath()::startsWith).findFirst().orElse(null);
        if (folder == null) return null;
        String rest = id.getPath().substring(folder.length());
        String path = id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? "archaeology/" + rest
            : "archaeology/" + id.getNamespace() + "/" + rest;
        return ResourceKey.create(Registries.LOOT_TABLE, MeowArchaeology.id(path));
    }

    public static ObjectArrayList<ItemStack> extraFinds(ServerLevel level, @Nullable ResourceKey<LootTable> original,
                                                        LootParams params, long seed) {
        if (original == null) return new ObjectArrayList<>();
        ResourceKey<LootTable> key = extraTable(original);
        if (key == null) return new ObjectArrayList<>();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        if (table == LootTable.EMPTY) return new ObjectArrayList<>();
        int attempts = attempts(ArchaeologyConfig.gameplay().findsChance, seed == 0L ? level.getRandom() : RandomSource.create(seed ^ 0x4D454F57L));
        for (int i = 0; i < attempts; i++) {
            // Keep seeded blocks deterministic, but do not reuse the exact seed of the original roll.
            var finds = table.getRandomItems(params, seed == 0L ? 0L : seed * 31L + 0x4D454F57L + i * 0x9E3779B97F4A7C15L);
            if (!finds.isEmpty()) return finds;
        }
        return new ObjectArrayList<>();
    }

    /**
     * How many times this mod's table rolls for one block: 100 % is one roll (the tables are balanced for it),
     * 250 % is two rolls and a third one half the time, 0 % none. The first roll that finds something wins.
     */
    public static int attempts(int percent, RandomSource random) {
        return percent / 100 + (random.nextInt(100) < percent % 100 ? 1 : 0);
    }

    /** The chance that this mod's table finds something for one block, given its chance for a single roll. */
    public static double chanceWithSettings(double singleRoll, int percent) {
        double miss = Math.pow(1 - singleRoll, percent / 100) * (1 - (percent % 100) / 100.0 * singleRoll);
        return 1 - miss;
    }
}
