package dev.meow.archaeology;

import dev.meow.archaeology.site.OtherworldSites;
import dev.meow.archaeology.site.SuspiciousPatchFeature;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

public final class OtherworldSitesGameTest {
    private static final BlockPos SPOT = new BlockPos(1, 2, 1);

    @GameTest
    public void siteLootTablesAndWorldgenLoad(GameTestHelper test) {
        var server = test.getLevel().getServer();
        for (ResourceKey<LootTable> table : new ResourceKey[] {OtherworldSites.SOUL_SAND_VALLEY, OtherworldSites.NETHER_GRAVEL,
            OtherworldSites.OUTER_END}) {
            test.assertTrue(server.reloadableRegistries().getLootTable(table) != LootTable.EMPTY, "missing loot table " + table.identifier());
            test.assertTrue(OtherworldSites.isOtherworldly(table), "site table must need the netherite brush: " + table.identifier());
        }
        var placed = test.getLevel().registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        for (String name : new String[] {"soul_sand_valley_site", "nether_gravel_site", "outer_end_site"}) {
            test.assertTrue(placed.getValue(MeowArchaeology.id(name)) != null, "missing placed feature " + name);
        }
        test.succeed();
    }

    @GameTest
    public void onlyNetheriteBrushUncoversOtherworldlyFinds(GameTestHelper test) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        ItemStack netherite = new ItemStack(MeowArchaeology.BRUSHES.get(BrushTier.NETHERITE));
        ItemStack diamond = new ItemStack(MeowArchaeology.BRUSHES.get(BrushTier.DIAMOND));
        record Site(Block block, ResourceKey<LootTable> table, Block leftover) {}
        for (Site site : new Site[] {
            new Site(OtherworldSites.SUSPICIOUS_SOUL_SAND, OtherworldSites.SOUL_SAND_VALLEY, Blocks.SOUL_SAND),
            new Site(OtherworldSites.SUSPICIOUS_END_STONE, OtherworldSites.OUTER_END, Blocks.END_STONE),
            new Site(Blocks.SUSPICIOUS_GRAVEL, OtherworldSites.NETHER_GRAVEL, Blocks.GRAVEL)}) {
            String name = site.block().getDescriptionId();
            test.assertFalse(brush(test, player, site.block(), site.table(), new ItemStack(Items.BRUSH)), "vanilla brush must not uncover " + name);
            test.assertFalse(brush(test, player, site.block(), site.table(), diamond), "diamond brush must not uncover " + name);
            test.assertTrue(brush(test, player, site.block(), site.table(), netherite), "netherite brush should uncover " + name);
            test.assertBlockPresent(site.leftover(), SPOT);
        }
        test.succeed();
    }

    @GameTest
    public void vanillaSuspiciousGravelStillTakesAnyBrush(GameTestHelper test) {
        Player player = test.makeMockPlayer(GameType.SURVIVAL);
        test.setBlock(SPOT.below(), Blocks.STONE);
        test.setBlock(SPOT, Blocks.SUSPICIOUS_GRAVEL);
        test.getBlockEntity(SPOT, BrushableBlockEntity.class).setLootTable(
            BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_COMMON, 7L);
        test.assertTrue(strokes(test, player, new ItemStack(Items.BRUSH)), "trail ruins gravel must still give way to any brush");
        test.succeed();
    }

    @GameTest
    public void patchFeaturePlacesOnExposedSoulSand(GameTestHelper test) {
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 6; z++) {
                test.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                test.setBlock(new BlockPos(x, 2, z), Blocks.SOUL_SAND);
            }
        }
        var level = test.getLevel();
        var feature = level.registryAccess().lookupOrThrow(Registries.FEATURE).getValue(MeowArchaeology.id("soul_sand_valley_site"));
        test.assertTrue(feature instanceof SuspiciousPatchFeature, "feature should be a suspicious patch: " + feature);
        test.assertTrue(feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(42L), test.absolutePos(new BlockPos(3, 3, 3))),
            "feature should place at least one block");
        int found = 0;
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 6; z++) {
                BlockPos pos = new BlockPos(x, 2, z);
                if (!test.getBlockState(pos).is(OtherworldSites.SUSPICIOUS_SOUL_SAND)) continue;
                found++;
                var entity = test.getBlockEntity(pos, BrushableBlockEntity.class);
                String table = entity.saveWithoutMetadata(level.registryAccess()).getStringOr("LootTable", "");
                test.assertTrue(table.equals(OtherworldSites.SOUL_SAND_VALLEY.identifier().toString()), "placed block carries " + table);
            }
        }
        test.assertTrue(found >= 1 && found <= 3, "expected 1-3 suspicious soul sand, found " + found);
        test.succeed();
    }

    /** Places a fresh suspicious block with the table and brushes it like a player would; true if it was uncovered. */
    private static boolean brush(GameTestHelper test, Player player, Block block, ResourceKey<LootTable> table, ItemStack brush) {
        test.setBlock(SPOT.below(), Blocks.STONE);
        test.setBlock(SPOT, block);
        test.getBlockEntity(SPOT, BrushableBlockEntity.class).setLootTable(table, 11L);
        return strokes(test, player, brush);
    }

    private static boolean strokes(GameTestHelper test, Player player, ItemStack brush) {
        var entity = test.getBlockEntity(SPOT, BrushableBlockEntity.class);
        long time = test.getLevel().getGameTime();
        for (int stroke = 0; stroke < 12; stroke++) {
            if (entity.brush(time + stroke * 10L, test.getLevel(), player, Direction.UP, brush)) return true;
        }
        return false;
    }
}
