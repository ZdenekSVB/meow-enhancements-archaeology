package dev.meow.archaeology.compat;

import dev.meow.archaeology.MeowArchaeology;
import java.util.Map;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;

/**
 * Optional tie-in with Meow Enhancements: Fletching Table. When it is installed, its Ancient Quiver Clasp can turn up
 * at trail ruins (about 0.6 % of common and 1.5 % of rare suspicious gravel, more with luck). Without the mod nothing
 * changes and nothing refers to its items.
 */
public final class FletchingCompat {
    public static final String MOD_ID = "meow_fletching";
    public static final Identifier CLASP = Identifier.fromNamespaceAndPath(MOD_ID, "ancient_quiver_clasp");
    /** Weight of the clasp in this mod's extra-find tables (each table weighs about 1000 in total). */
    static final Map<ResourceKey<LootTable>, Integer> WEIGHTS = Map.of(
        table("trail_ruins_common"), 6,
        table("trail_ruins_rare"), 15);

    private FletchingCompat() {
    }

    public static void initialize() {
        if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) return;
        LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
            Integer weight = WEIGHTS.get(key);
            Item clasp = BuiltInRegistries.ITEM.getValue(CLASP);
            if (weight != null && clasp != Items.AIR) addFind(builder, clasp, weight);
        });
        MeowArchaeology.LOGGER.info("Fletching Table found: ancient quiver clasps can be dug up at trail ruins");
    }

    /** Adds the item to the table's single pool, so it competes with the other finds instead of dropping on top. */
    public static LootTable.Builder addFind(LootTable.Builder builder, Item item, int weight) {
        return builder.modifyPools(pool -> pool.add(LootItem.lootTableItem(item).setWeight(weight).setQuality(2).build()));
    }

    public static Map<ResourceKey<LootTable>, Integer> weights() {
        return WEIGHTS;
    }

    private static ResourceKey<LootTable> table(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, MeowArchaeology.id("archaeology/" + path));
    }
}
