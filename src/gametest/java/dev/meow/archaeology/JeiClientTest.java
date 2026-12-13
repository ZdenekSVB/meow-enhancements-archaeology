package dev.meow.archaeology;

import com.mojang.blaze3d.platform.InputConstants;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactSite;
import dev.meow.archaeology.client.ArchaeologistTableScreen;
import dev.meow.archaeology.client.jei.ArchaeologyJeiPlugin;
import dev.meow.archaeology.client.jei.SiteFinds;
import dev.meow.archaeology.test.mixin.TestContainerScreenAccessor;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import dev.meow.archaeology.workshop.ArchaeologistTableMenu;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

/**
 * JEI integration, run only when JEI is in the test run (it is in the dev runtime, see build.gradle): the three
 * categories and their recipes, the clickable arrow in the table and moving pieces into the grid with JEI's "+".
 * Screenshots of the JEI pages go to build/run/clientGameTest/screenshots.
 */
public final class JeiClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!FabricLoader.getInstance().isModLoaded("jei")) return;
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
            settings.setSeed("meow archaeology jei");
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
            settings.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            context.waitFor(client -> client.player != null && client.level != null);
            context.waitFor(client -> ArchaeologyJeiPlugin.runtime != null, 20 * 60);
            Checks.recipes(context);
            Checks.pages(context);
            Checks.tableArrowAndTransfer(context, world);
        }
    }

    /** Kept apart so the JEI classes load only when JEI is present. */
    private static final class Checks {
        private static IJeiRuntime jei() {
            IJeiRuntime runtime = ArchaeologyJeiPlugin.runtime;
            if (runtime == null) throw new AssertionError("JEI runtime went away");
            return runtime;
        }

        static void recipes(ClientGameTestContext context) {
            context.runOnClient(client -> {
                IRecipeManager recipes = jei().getRecipeManager();
                expect(recipes, ArchaeologyJeiPlugin.CLEANING, ArtifactSite.values().length);
                expect(recipes, ArchaeologyJeiPlugin.ASSEMBLY, Artifact.values().length);
                expect(recipes, ArchaeologyJeiPlugin.FINDS, 9);
                List<SiteFinds> sites = recipes.createRecipeLookup(ArchaeologyJeiPlugin.FINDS).get().toList();
                for (SiteFinds site : sites) {
                    double total = site.finds().stream().mapToDouble(SiteFinds.Find::chance).sum();
                    if (site.finds().isEmpty() || total <= 0 || total > 100.0001)
                        throw new AssertionError(site.key() + ": " + site.finds().size() + " finds, " + total + " % in total");
                }
                for (ArtifactSite site : ArtifactSite.values()) {
                    var fragment = ArchaeologyContent.FRAGMENTS.get(site);
                    if (sites.stream().noneMatch(s -> s.finds().stream().anyMatch(f -> f.stack().is(fragment))))
                        throw new AssertionError("No dig site shows the " + site.name + " fragment");
                }
                if (FabricLoader.getInstance().isModLoaded("meow_fletching")) {
                    for (String trail : List.of("trail_ruins_common", "trail_ruins_rare")) {
                        SiteFinds site = sites.stream().filter(s -> s.key().equals(trail)).findFirst().orElseThrow();
                        if (site.finds().stream().noneMatch(f -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(f.stack().getItem())
                            .equals(dev.meow.archaeology.compat.FletchingCompat.CLASP)))
                            throw new AssertionError(trail + " does not show the Fletching clasp");
                    }
                    MeowArchaeology.LOGGER.info("JEI: Fletching clasp shown at trail ruins");
                }
                MeowArchaeology.LOGGER.info("JEI: {} dig sites, {} finds in all", sites.size(),
                    sites.stream().mapToInt(s -> s.finds().size()).sum());
            });
        }

        private static void expect(IRecipeManager recipes, IRecipeType<?> type, long count) {
            long found = recipes.createRecipeLookup(type).get().count();
            if (found != count) throw new AssertionError(type.getUid() + ": " + found + " recipes, expected " + count);
        }

        static void pages(ClientGameTestContext context) {
            for (IRecipeType<?> type : List.of(ArchaeologyJeiPlugin.FINDS, ArchaeologyJeiPlugin.CLEANING, ArchaeologyJeiPlugin.ASSEMBLY)) {
                context.runOnClient(client -> jei().getGuiRuntime().getRecipesGui().showTypes(List.of(type)));
                context.waitFor(client -> jei().getGuiRuntime().getRecipesGui().isOpen()
                    && jei().getGuiRuntime().getRecipesGui().getSelectedRecipeCategory().map(c -> c.getRecipeType().equals(type)).orElse(false));
                context.getInput().setCursorPos(0, 0);
                context.waitTicks(10);
                context.takeScreenshot("jei-" + type.getUid().getPath());
                context.setScreen(() -> null);
                context.waitFor(client -> client.gui.screen() == null);
            }
        }

        /** Opens the table with 4 scarab pieces in the inventory, clicks the right arrow, then lets JEI fill the grid. */
        static void tableArrowAndTransfer(ClientGameTestContext context, TestSingleplayerContext world) {
            BlockPos pos = world.getServer().computeOnServer(server -> {
                ServerPlayer player = player(server);
                BlockPos at = player.blockPosition().above(20);
                // A small floor, so the survival player stands next to the table instead of falling away from it.
                for (int x = -1; x <= 1; x++) for (int z = 0; z <= 3; z++)
                    player.level().setBlockAndUpdate(at.offset(x, -1, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                player.level().setBlockAndUpdate(at, ArchaeologyContent.TABLE.defaultBlockState());
                player.getInventory().clearContent();
                player.getInventory().add(new ItemStack(ArchaeologyContent.PIECES.get(Artifact.SCARAB_AMULET), 4));
                player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 2.5);
                return at;
            });
            world.getServer().runOnServer(server -> {
                ServerPlayer player = player(server);
                player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            });
            context.waitForScreen(ArchaeologistTableScreen.class);
            context.waitFor(client -> client.player.getInventory().countItem(ArchaeologyContent.PIECES.get(Artifact.SCARAB_AMULET)) == 4);

            // The arrow between the grid and the result is a JEI click area for the assembly page.
            double[] arrow = context.computeOnClient(client -> {
                var screen = (TestContainerScreenAccessor) client.gui.screen();
                double scale = client.getWindow().getGuiScale();
                return new double[] {(screen.meow_archaeology_test$left() + ArchaeologistTableMenu.RESULT_ARROW_X + 12) * scale,
                    (screen.meow_archaeology_test$top() + ArchaeologistTableMenu.RESULT_ARROW_Y + 8) * scale};
            });
            context.getInput().setCursorPos(arrow[0], arrow[1]);
            context.waitTicks(4);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitFor(client -> jei().getGuiRuntime().getRecipesGui().isOpen() && jei().getGuiRuntime().getRecipesGui().getSelectedRecipeCategory()
                .map(c -> c.getRecipeType().equals(ArchaeologyJeiPlugin.ASSEMBLY)).orElse(false));
            context.getInput().setCursorPos(0, 0);
            context.takeScreenshot("jei-from-table-arrow");
            context.runOnClient(client -> jei().getGuiRuntime().getRecipesGui().getParentScreen().ifPresent(client.gui::setScreen));
            context.waitForScreen(ArchaeologistTableScreen.class);

            // JEI's "+" for the scarab amulet: the same call the button makes.
            context.runOnClient(client -> {
                IJeiRuntime jei = jei();
                IRecipeCategory<Artifact> category = jei.getRecipeManager().getRecipeCategory(ArchaeologyJeiPlugin.ASSEMBLY);
                Optional<IRecipeLayoutDrawable<Artifact>> layout = jei.getRecipeManager().createRecipeLayoutDrawable(
                    category, Artifact.SCARAB_AMULET, jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup());
                @SuppressWarnings("unchecked")
                var screen = (AbstractContainerScreen<ArchaeologistTableMenu>) client.gui.screen();
                var error = jei.getRecipeTransferManager().transferRecipe(screen, layout.orElseThrow(), client.player, false, true);
                if (error.isPresent()) throw new AssertionError("JEI could not move the pieces: " + error.get().getType());
            });
            for (int tick = 0; ; tick++) {
                int inGrid = world.getServer().computeOnServer(server -> {
                    var table = (ArchaeologistTableBlockEntity) player(server).level().getBlockEntity(pos);
                    int n = 0;
                    for (int i = 0; i < ArchaeologistTableBlockEntity.GRID_SIZE; i++)
                        if (table.getItem(ArchaeologistTableBlockEntity.GRID + i).is(ArchaeologyContent.PIECES.get(Artifact.SCARAB_AMULET))) n++;
                    return n;
                });
                if (inGrid == 4) break;
                if (tick > 100) throw new AssertionError("JEI moved " + inGrid + " of 4 pieces into the grid");
                context.waitTick();
            }
            context.waitFor(client -> client.player.containerMenu.getSlot(ArchaeologistTableMenu.RESULT_SLOT).getItem()
                .is(ArchaeologyContent.ARTIFACTS.get(Artifact.SCARAB_AMULET)));
            context.takeScreenshot("jei-transfer-filled-grid");
            context.runOnClient(client -> client.player.closeContainer());
            context.waitFor(client -> client.gui.screen() == null);
        }

        private static ServerPlayer player(MinecraftServer server) {
            return server.getPlayerList().getPlayers().getFirst();
        }
    }
}
