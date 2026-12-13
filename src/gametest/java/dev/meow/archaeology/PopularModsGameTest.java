package dev.meow.archaeology;

import com.google.gson.JsonParser;
import dev.meow.archaeology.site.ModdedBiomeSites;
import dev.meow.archaeology.site.SiteMarkers;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Popular mods of the test instance (they are on the game test classpath, see build.gradle): Dungeons and Taverns
 * and Moog's End Structures for fragments, Biomes O' Plenty for dig sites in its biomes, and the map points.
 * Each check that needs a mod runs only when it is loaded, so the tests pass without them too.
 */
public final class PopularModsGameTest {
    private static final ResourceKey<PlacedFeature> OUTER_END_SITE =
        ResourceKey.create(Registries.PLACED_FEATURE, MeowArchaeology.id("outer_end_site"));

    /** Every table of this mod is a known kind of site, and its fragment belongs to that kind. */
    @GameTest
    public void everySiteTableHasItsKind(GameTestHelper test) {
        var resources = test.getLevel().getServer().getResourceManager().listResources("loot_table/archaeology",
            id -> id.getNamespace().equals(MeowArchaeology.MOD_ID) && id.getPath().endsWith(".json"));
        test.assertTrue(resources.size() == SiteMarkers.kinds().size(),
            resources.size() + " tables but " + SiteMarkers.kinds().size() + " kinds of site");
        resources.forEach((id, resource) -> {
            String path = id.getPath().substring("loot_table/".length(), id.getPath().length() - ".json".length());
            var kind = SiteMarkers.kinds().get(path);
            test.assertTrue(kind != null, "no kind of site for " + path);
            try (var reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                String json = JsonParser.parseReader(reader).toString();
                test.assertTrue(json.contains("meow_archaeology:" + kind.name + "_encrusted_fragment"),
                    path + " should hold the " + kind.name + " fragment");
            } catch (java.io.IOException e) {
                throw new AssertionError(e);
            }
        });
        test.assertTrue(SiteMarkers.siteTable(ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.withDefaultNamespace("chests/desert_pyramid"))) == null, "chests are no dig sites");
        test.succeed();
    }

    @GameTest
    public void structureModTablesAreReal(GameTestHelper test) {
        var tables = test.getLevel().getServer().reloadableRegistries();
        if (FabricLoader.getInstance().isModLoaded("mr_dungeons_andtaverns")) {
            for (String id : new String[] {"minecraft:archaelogy/ruins", "minecraft:archaelogy/jungle_ruins",
                "nova_structures:archaelogy/crypt", "nova_structures:archaelogy/archeology_toxic",
                "nova_structures:archaelogy/conduit_ruin", "nova_structures:archaelogy/desert_ruin_ruins"}) {
                var key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(id));
                test.assertTrue(tables.getLootTable(key) != LootTable.EMPTY, "Dungeons and Taverns lost " + id);
                test.assertTrue(SiteMarkers.kind(SiteMarkers.siteTable(key)) != null, "no kind of site for " + id);
            }
        }
        if (FabricLoader.getInstance().isModLoaded("mes")) {
            var key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("mes:archaeology/end_sand"));
            test.assertTrue(tables.getLootTable(key) != LootTable.EMPTY, "Moog's End Structures lost its end sand table");
        }
        test.succeed();
    }

    @GameTest
    public void moddedBiomesGetDigSites(GameTestHelper test) {
        var biomes = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        test.assertTrue(has(biomes.getOrThrow(Biomes.END_HIGHLANDS).value(), OUTER_END_SITE), "End highlands lost their sites");
        test.assertFalse(has(biomes.getOrThrow(Biomes.THE_END).value(), OUTER_END_SITE), "the central End island has no sites");
        if (FabricLoader.getInstance().isModLoaded("biomesoplenty")) {
            for (String name : new String[] {"dryland", "lush_desert"}) {
                var biome = biomes.getOrThrow(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("biomesoplenty", name)));
                test.assertTrue(has(biome.value(), ModdedBiomeSites.DESERT_WELL), name + " should get desert wells");
                test.assertTrue(biome.is(BiomeTags.HAS_DESERT_PYRAMID), name + " should get desert pyramids");
            }
            for (String name : new String[] {"end_corruption", "end_flats", "end_reef", "end_wilds"}) {
                var biome = biomes.getOrThrow(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("biomesoplenty", name)));
                test.assertTrue(has(biome.value(), OUTER_END_SITE), name + " should get End dig sites");
            }
        }
        test.succeed();
    }

    private static boolean has(Biome biome, ResourceKey<PlacedFeature> feature) {
        return biome.getGenerationSettings().features().stream().flatMap(HolderSet::stream).anyMatch(h -> h.is(feature));
    }
}
