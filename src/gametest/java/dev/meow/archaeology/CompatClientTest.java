package dev.meow.archaeology;

import dev.meow.archaeology.artifact.ArtifactSite;
import dev.meow.archaeology.client.ArchaeologyConfigScreen;
import dev.meow.archaeology.site.OtherworldSites;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Runs with Jade, WTHIT and Mod Menu (see build.gradle): the settings screen opens, and looking at a cleaning table
 * and at suspicious end stone shows the lines of both. Screenshots go to build/run/clientGameTest/screenshots.
 */
public final class CompatClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        for (String mod : new String[] {"jade", "wthit", "modmenu", "cloth-config"}) {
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
