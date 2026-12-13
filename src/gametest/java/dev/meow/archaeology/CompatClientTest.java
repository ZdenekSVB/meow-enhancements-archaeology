package dev.meow.archaeology;

import dev.lambdaurora.lambdynlights.api.DynamicLightsContext;
import dev.lambdaurora.lambdynlights.api.DynamicLightsInitializer;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactSite;
import dev.meow.archaeology.client.ArchaeologistTableScreen;
import dev.meow.archaeology.client.compat.MapMarkers;
import dev.meow.archaeology.client.ArchaeologyConfigScreen;
import dev.meow.archaeology.site.OtherworldSites;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

/**
 * Runs with Jade, WTHIT, Mod Menu and the popular mods of the test instance (see build.gradle): the settings screen
 * opens, looking at a cleaning table and at suspicious end stone shows the lines of Jade and WTHIT, brushing a dig
 * site puts one point on Xaero's and JourneyMap's map, the pilgrim's lantern glows with LambDynamicLights and the
 * table opens with Controlify, Sodium and Iris. Screenshots go to build/run/clientGameTest/screenshots.
 */
public final class CompatClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        for (String mod : new String[] {"jade", "wthit", "modmenu", "cloth-config", "controlify", "xaerominimap", "xaeroworldmap",
            "journeymap", "sodium", "iris", "lambdynlights", "entityculling", "immediatelyfast", "ferritecore", "lithium",
            "moreculling", "c2me", "modernfix", "sodium-extra", "particle_core", "biomesoplenty", "mr_dungeons_andtaverns", "advancednetherite"}) {
            if (!FabricLoader.getInstance().isModLoaded(mod)) throw new AssertionError(mod + " is not loaded");
        }
        context.setScreen(() -> ArchaeologyConfigScreen.create(null));
        context.waitTicks(5);
        context.takeScreenshot("settings");
        context.setScreen(() -> null);

        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
            settings.setSeed("meow archaeology compat");
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            context.waitFor(client -> client.player != null && client.level != null);
            BlockPos at = world.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                BlockPos base = player.blockPosition().above(30);
                for (int x = -2; x <= 2; x++) for (int z = -1; z <= 3; z++)
                    player.level().setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
                player.level().setBlockAndUpdate(base, ArchaeologyContent.TABLE.defaultBlockState());
                player.level().setBlockAndUpdate(base.east(2), OtherworldSites.SUSPICIOUS_END_STONE.defaultBlockState());
                if (player.level().getBlockEntity(base) instanceof ArchaeologistTableBlockEntity table) {
                    table.setItem(ArchaeologistTableBlockEntity.FRAGMENT, new ItemStack(ArchaeologyContent.FRAGMENTS.get(ArtifactSite.TRAIL), 16));
                    table.setItem(ArchaeologistTableBlockEntity.BRUSH, new ItemStack(Items.BRUSH));
                }
                player.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 2.5);
                return base;
            });
            context.waitTicks(10);
            look(context, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5);
            context.waitTicks(30);
            context.takeScreenshot("jade-wthit-table");
            look(context, at.getX() + 2.5, at.getY() + 0.5, at.getZ() + 0.5);
            context.waitTicks(20);
            context.takeScreenshot("jade-wthit-end-stone");

            // Map points: brushing two blocks of one desert pyramid gives one point in each map.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                for (BlockPos sand : new BlockPos[] {at.west(2), at.offset(-2, 0, 3)}) {
                    player.level().setBlockAndUpdate(sand, Blocks.SUSPICIOUS_SAND.defaultBlockState());
                    var block = (BrushableBlockEntity) player.level().getBlockEntity(sand);
                    block.setLootTable(BuiltInLootTables.DESERT_PYRAMID_ARCHAEOLOGY, 7L);
                    block.brush(player.level().getGameTime(), player.level(), player, Direction.UP, new ItemStack(Items.BRUSH));
                }
            });
            context.waitTicks(20);
            String name = context.computeOnClient(client -> MapMarkers.name("desert"));
            int xaero = context.computeOnClient(client -> MapMarkers.xaeroCount(name));
            int journeyMap = context.computeOnClient(client -> MapMarkers.journeyMapCount());
            if (xaero != 1) throw new AssertionError("Xaero's Minimap should hold one point \"" + name + "\", holds " + xaero);
            if (journeyMap != 1) throw new AssertionError("JourneyMap should hold one point of this mod, holds " + journeyMap);
            context.waitTicks(10);
            context.takeScreenshot("map-point");

            // LambDynamicLights: the pilgrim's lantern lights up like a lantern.
            int lantern = context.computeOnClient(client -> lights == null ? -1
                : lights.itemLightSourceManager().getLuminance(new ItemStack(ArchaeologyContent.ARTIFACTS.get(Artifact.PILGRIM_LANTERN))));
            if (lantern != 15) throw new AssertionError("pilgrim's lantern should give light 15, gives " + lantern);

            // Controlify handles container screens itself; the table must open with it (and Sodium, Iris) loaded.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                if (player.level().getBlockEntity(at) instanceof ArchaeologistTableBlockEntity table) player.openMenu(table);
            });
            context.waitFor(client -> client.gui.screen() instanceof ArchaeologistTableScreen);
            context.waitTicks(10);
            context.takeScreenshot("table-controlify");
            context.setScreen(() -> null);
        }
    }

    static volatile DynamicLightsContext lights;

    /** A test-only LambDynamicLights initializer that hands its context to the test. */
    public static final class LightCatcher implements DynamicLightsInitializer {
        @Override
        public void onInitializeDynamicLights(DynamicLightsContext context) {
            lights = context;
        }
    }

    private static void look(ClientGameTestContext context, double x, double y, double z) {
        context.runOnClient(client -> {
            var player = client.player;
            double dx = x - player.getX(), dy = y - player.getEyeY(), dz = z - player.getZ();
            player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
            player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        });
    }
}
