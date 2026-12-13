package dev.meow.archaeology;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;

public final class ArchaeologyGameTest {
    private static final BlockPos SAND = new BlockPos(1, 2, 1);

    @GameTest
    public void extraFindTablesLoadForEveryVanillaSite(GameTestHelper test) {
        var registries = test.getLevel().getServer().reloadableRegistries();
        for (ResourceKey<LootTable> site : new ResourceKey[] {BuiltInLootTables.DESERT_PYRAMID_ARCHAEOLOGY, BuiltInLootTables.DESERT_WELL_ARCHAEOLOGY,
            BuiltInLootTables.OCEAN_RUIN_COLD_ARCHAEOLOGY, BuiltInLootTables.OCEAN_RUIN_WARM_ARCHAEOLOGY,
            BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_COMMON, BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_RARE}) {
            var extra = ArchaeologyLoot.extraTable(site);
            test.assertTrue(extra != null && registries.getLootTable(extra) != LootTable.EMPTY, "missing extra finds for " + site.identifier());
        }
        test.succeed();
    }

    /** Dungeons and Taverns (spelled "archaelogy") and Moog's End Structures: their suspicious blocks find our fragments too. */
    @GameTest
    public void extraFindTablesForStructureMods(GameTestHelper test) {
        var registries = test.getLevel().getServer().reloadableRegistries();
        String[][] sites = {
            {"minecraft:archaelogy/ruins", "meow_archaeology:archaeology/ruins", "trail"},
            {"minecraft:archaelogy/jungle_ruins", "meow_archaeology:archaeology/jungle_ruins", "trail"},
            {"nova_structures:archaelogy/archeology_toxic", "meow_archaeology:archaeology/nova_structures/archeology_toxic", "trail"},
            {"nova_structures:archaelogy/cave_chamber", "meow_archaeology:archaeology/nova_structures/cave_chamber", "trail"},
            {"nova_structures:archaelogy/crypt", "meow_archaeology:archaeology/nova_structures/crypt", "trail"},
            {"nova_structures:archaelogy/solitary_tree", "meow_archaeology:archaeology/nova_structures/solitary_tree", "trail"},
            {"nova_structures:archaelogy/conduit_ruin", "meow_archaeology:archaeology/nova_structures/conduit_ruin", "ocean"},
            {"nova_structures:archaelogy/conduit_ruin_treasure", "meow_archaeology:archaeology/nova_structures/conduit_ruin_treasure", "ocean"},
            {"nova_structures:archaelogy/desert_ruin_ruins", "meow_archaeology:archaeology/nova_structures/desert_ruin_ruins", "desert"},
            {"nova_structures:archaelogy/desert_ruin_inside_temple", "meow_archaeology:archaeology/nova_structures/desert_ruin_inside_temple", "desert"},
            {"mes:archaeology/end_sand", "meow_archaeology:archaeology/mes/end_sand", "end"}};
        for (String[] site : sites) {
            var extra = ArchaeologyLoot.extraTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(site[0])));
            test.assertTrue(extra != null && extra.identifier().toString().equals(site[1]), site[0] + " maps to " + extra);
            var table = registries.getLootTable(extra);
            test.assertTrue(table != LootTable.EMPTY, "missing " + site[1]);
            var fragment = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(MeowArchaeology.id(site[2] + "_encrusted_fragment"));
            test.assertTrue(fragment != Items.AIR, "no fragment " + site[2]);
        }
        test.assertTrue(ArchaeologyLoot.extraTable(ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.parse("nova_structures:chests/dungeon_1"))) == null, "chest tables are not dig sites");
        test.assertTrue(!dev.meow.archaeology.site.OtherworldSites.isOtherworldly(ArchaeologyLoot.extraTable(ResourceKey.create(
            Registries.LOOT_TABLE, Identifier.parse("mes:archaeology/end_sand")))), "End structure sand needs no netherite brush");
        test.succeed();
    }

    @GameTest
    public void fletchingClaspJoinsTrailFindsOnlyWhenInjected(GameTestHelper test) {
        var server = test.getLevel().getServer();
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(test.getLevel())
            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(test.absolutePos(SAND)))
            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, player)
            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new ItemStack(Items.BRUSH))
            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ARCHAEOLOGY);
        for (var entry : dev.meow.archaeology.compat.FletchingCompat.weights().entrySet()) {
            LootTable original = server.reloadableRegistries().getLootTable(entry.getKey());
            test.assertTrue(original != LootTable.EMPTY, "missing " + entry.getKey().identifier());
            // Fletching is not installed here, so the real table must stay as it is; a stand-in item shows the injection.
            LootTable injected = dev.meow.archaeology.compat.FletchingCompat.addFind(
                net.fabricmc.fabric.api.loot.v3.FabricLootTableBuilder.copyOf(original), Items.NAUTILUS_SHELL, entry.getValue()).build();
            int inOriginal = 0, inInjected = 0, total = 0;
            for (long seed = 1; seed <= 4000; seed++) {
                for (ItemStack stack : original.getRandomItems(params, seed)) if (stack.is(Items.NAUTILUS_SHELL)) inOriginal++;
                var drops = injected.getRandomItems(params, seed);
                test.assertTrue(drops.size() <= 1, "one brush must give at most one stack, got " + drops);
                for (ItemStack stack : drops) if (stack.is(Items.NAUTILUS_SHELL)) inInjected++;
                total++;
            }
            if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(dev.meow.archaeology.compat.FletchingCompat.MOD_ID)) {
                // With Fletching installed (only when its jar is dropped into the test run), the real table gives clasps.
                var clasp = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(dev.meow.archaeology.compat.FletchingCompat.CLASP);
                int clasps = 0;
                for (long seed = 1; seed <= 4000; seed++) {
                    for (ItemStack stack : original.getRandomItems(params, seed)) if (stack.is(clasp)) clasps++;
                }
                MeowArchaeology.LOGGER.info("Fletching loaded: {} clasps in 4000 rolls of {}", clasps, entry.getKey().identifier());
                test.assertTrue(clasps > 0, "Fletching is loaded but no clasp in " + entry.getKey().identifier());
            }
            test.assertTrue(inOriginal == 0, "table changed by something else");
            double share = inInjected / (double) total;
            test.assertTrue(share > entry.getValue() / 2000.0 && share < entry.getValue() / 500.0,
                "clasp share " + share + " for weight " + entry.getValue() + " in " + entry.getKey().identifier());
        }
        test.succeed();
    }

    @GameTest
    public void relicCollectionTabLoads(GameTestHelper test) {
        var advancements = test.getLevel().getServer().getAdvancements();
        var tab = advancements.getAllAdvancements().stream()
            .filter(a -> a.id().getNamespace().equals(MeowArchaeology.MOD_ID) && a.id().getPath().startsWith("collection/")).toList();
        test.assertTrue(tab.size() == 17, "expected 17 collection advancements, got " + tab.size());
        var curator = advancements.get(MeowArchaeology.id("collection/curator"));
        test.assertTrue(curator != null && curator.value().criteria().size() == 10, "curator should need all ten artifacts");
        for (var holder : tab) {
            test.assertTrue(holder.value().display().isPresent(), "advancement without display: " + holder.id());
        }
        test.succeed();
    }

    @GameTest
    public void goldenBrushUncoversInHalfTheTime(GameTestHelper test) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        test.assertTrue(brushUntilDone(test, player, new ItemStack(MeowArchaeology.BRUSHES.get(BrushTier.GOLDEN)), 5),
            "golden brush should finish after 10 strokes 5 ticks apart");
        test.assertFalse(brushUntilDone(test, player, new ItemStack(Items.BRUSH), 5),
            "vanilla brush must still ignore strokes faster than every 10 ticks");
        test.succeed();
    }

    @GameTest(maxTicks = 200)
    public void desertPyramidSometimesGivesExtraFinds(GameTestHelper test) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        Set<Item> extras = Set.of(Items.GOLD_INGOT, Items.GOLDEN_CARROT, Items.GOLDEN_APPLE, Items.GOLDEN_HORSE_ARMOR, Items.BOOK,
            Items.ENCHANTED_BOOK, Items.TOTEM_OF_UNDYING, Items.ENCHANTED_GOLDEN_APPLE);
        Set<Item> found = new HashSet<>();
        for (int trial = 0; trial < 200; trial++) {
            test.setBlock(SAND.below(), Blocks.STONE);
            test.setBlock(SAND, Blocks.SUSPICIOUS_SAND);
            var sand = test.getBlockEntity(SAND, BrushableBlockEntity.class);
            sand.setLootTable(BuiltInLootTables.DESERT_PYRAMID_ARCHAEOLOGY, 0x9E3779B97F4A7C15L * (trial + 1));
            brushUntilDone(test, player, new ItemStack(Items.BRUSH), 10);
            for (ItemEntity drop : test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(test.absolutePos(SAND)).inflate(2))) {
                found.add(drop.getItem().getItem());
                drop.discard();
            }
        }
        test.assertTrue(found.stream().anyMatch(extras::contains), "no extra find in 200 brushed blocks: " + found);
        test.assertTrue(found.contains(Items.TNT) || found.contains(Items.EMERALD) || found.contains(Items.DIAMOND)
            || found.contains(Items.GUNPOWDER), "vanilla finds must still drop: " + found);
        test.succeed();
    }

    /** Brushes a fresh suspicious sand ten times, {@code spacing} ticks apart, and says whether it was uncovered. */
    private static boolean brushUntilDone(GameTestHelper test, Player player, ItemStack brush, int spacing) {
        test.setBlock(SAND.below(), Blocks.STONE);
        if (!test.getBlockState(SAND).is(Blocks.SUSPICIOUS_SAND)) test.setBlock(SAND, Blocks.SUSPICIOUS_SAND);
        var sand = test.getBlockEntity(SAND, BrushableBlockEntity.class);
        long time = test.getLevel().getGameTime();
        for (int stroke = 0; stroke < 10; stroke++) {
            if (sand.brush(time + (long) stroke * spacing, test.getLevel(), player, Direction.UP, brush)) return true;
        }
        boolean done = !test.getBlockState(SAND).is(Blocks.SUSPICIOUS_SAND);
        test.setBlock(SAND, Blocks.AIR);
        return done;
    }
}
