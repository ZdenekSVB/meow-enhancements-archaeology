package dev.meow.archaeology;

import com.mojang.blaze3d.platform.InputConstants;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactSite;
import dev.meow.archaeology.client.ArchaeologistTableScreen;
import dev.meow.archaeology.site.OtherworldSites;
import dev.meow.archaeology.test.mixin.TestContainerScreenAccessor;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import dev.meow.archaeology.workshop.ArchaeologistTableMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.sdl.SDLVideo;

/**
 * Plays the mod in a real singleplayer world (hidden window, no sound): the creative tab, the blocks and the table,
 * the brush gate and an artifact in survival, the advancement tab, and the dig sites in real Nether and End worldgen.
 * Screenshots go to build/run/clientGameTest/screenshots.
 */
public final class ArchaeologyClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> {
            if ((SDLVideo.SDL_GetWindowFlags(client.getWindow().handle()) & SDLVideo.SDL_WINDOW_HIDDEN) == 0)
                throw new AssertionError("Test window must be hidden");
            if (!"null".equals(System.getenv("ALSOFT_DRIVERS"))) throw new AssertionError("Expected silent audio");
        });
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
            settings.setSeed("meow archaeology");
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            context.waitFor(client -> client.player != null && client.level != null);
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("weather clear");
            // Command feedback would cover the action bar in the screenshots.
            context.runOnClient(client -> client.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN));
            world.getConnection().waitForChunksRender();

            creativeTab(context);
            BlockPos origin = showcase(context, world);
            table(context, world, origin);
            survival(context, world, origin);
            advancements(context, world);
            netherSites(context, world);
            endSites(context, world);
        }
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void creativeTab(ClientGameTestContext context) {
        context.getInput().pressKey(InputConstants.KEY_E);
        context.waitForScreen(CreativeModeInventoryScreen.class);
        context.runOnClient(client -> {
            var screen = (FabricCreativeModeInventoryScreen) client.gui.screen();
            var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(ArchaeologyContent.TAB);
            int page = screen.getPage(tab);
            if (page < 0) throw new AssertionError("Archaeology tab has no page");
            screen.switchToPage(page);
            screen.setSelectedTab(tab);
            if (screen.getSelectedTab() != tab) throw new AssertionError("Cannot open the archaeology tab");
        });
        context.getInput().setCursorPos(0, 0);
        context.waitTicks(5);
        context.takeScreenshot("creative-tab");
        context.setScreen(() -> null);
    }

    /** A sandstone platform in the sky: the suspicious soul sand and end stone in all four dust stages, the table between. */
    private static BlockPos showcase(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos origin = world.getServer().computeOnServer(server -> {
            ServerPlayer player = player(server);
            ServerLevel level = player.level();
            BlockPos o = player.blockPosition().above(24);
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y = -1; y <= 5; y++) {
                level.setBlockAndUpdate(o.offset(x, y, z), y == -1 ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            for (int d = 0; d < 4; d++) {
                level.setBlockAndUpdate(o.offset(-4 + d, 0, -3),
                    OtherworldSites.SUSPICIOUS_SOUL_SAND.defaultBlockState().setValue(BlockStateProperties.DUSTED, d));
                level.setBlockAndUpdate(o.offset(1 + d, 0, -3),
                    OtherworldSites.SUSPICIOUS_END_STONE.defaultBlockState().setValue(BlockStateProperties.DUSTED, d));
            }
            level.setBlockAndUpdate(o.offset(0, 0, -3), ArchaeologyContent.TABLE.defaultBlockState());
            return o;
        });
        lookFrom(context, world, "minecraft:overworld", origin.getX() + 0.5, origin.getY() + 0.6, origin.getZ() + 1.2,
            origin.getX() + 0.5, origin.getY() + 0.2, origin.getZ() - 2.5);
        context.waitFor(client -> client.level.getBlockState(origin.offset(-4, 0, -3)).is(OtherworldSites.SUSPICIOUS_SOUL_SAND));
        reloadChunks(context, world);
        cleanShot(context, "blocks-dusted");
        return origin;
    }

    private static void table(ClientGameTestContext context, TestSingleplayerContext world, BlockPos origin) {
        BlockPos pos = origin.offset(0, 0, -3);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            var table = (ArchaeologistTableBlockEntity) player.level().getBlockEntity(pos);
            table.setItem(ArchaeologistTableBlockEntity.FRAGMENT, new ItemStack(ArchaeologyContent.FRAGMENTS.get(ArtifactSite.DESERT), 2));
            table.setItem(ArchaeologistTableBlockEntity.BRUSH, new ItemStack(Items.BRUSH));
            for (int i = 0; i < 3; i++)
                table.setItem(ArchaeologistTableBlockEntity.GRID + i, new ItemStack(ArchaeologyContent.PIECES.get(Artifact.SCARAB_AMULET)));
            player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        });
        context.waitForScreen(ArchaeologistTableScreen.class);
        context.waitFor(client -> {
            float progress = ((ArchaeologistTableMenu) client.player.containerMenu).cleaningProgress();
            return progress > 0.4f && progress < 0.8f;
        });
        context.getInput().setCursorPos(0, 0);
        context.takeScreenshot("table-cleaning");
        context.waitFor(client -> !client.player.containerMenu.getSlot(ArchaeologistTableBlockEntity.GRID + 3).getItem().isEmpty());

        fillGrid(world, pos, Artifact.SCARAB_AMULET, 4);
        context.waitFor(client -> client.player.containerMenu.getSlot(ArchaeologistTableMenu.RESULT_SLOT).getItem()
            .is(ArchaeologyContent.ARTIFACTS.get(Artifact.SCARAB_AMULET)));
        hoverSlot(context, ArchaeologistTableMenu.RESULT_SLOT);
        context.takeScreenshot("table-weak-artifact");

        fillGrid(world, pos, Artifact.SUN_DISK, 9);
        context.waitFor(client -> client.player.containerMenu.getSlot(ArchaeologistTableMenu.RESULT_SLOT).getItem()
            .is(ArchaeologyContent.ARTIFACTS.get(Artifact.SUN_DISK)));
        hoverSlot(context, ArchaeologistTableMenu.RESULT_SLOT);
        context.takeScreenshot("table-strong-artifact");
        context.getInput().setCursorPos(0, 0);
        context.runOnClient(client -> client.player.closeContainer());
        // The server must have closed the table too before the next step changes the player's inventory.
        context.waitFor(client -> client.gui.screen() == null);
        for (int tick = 0; !world.getServer().computeOnServer(server -> player(server).containerMenu == player(server).inventoryMenu); tick++) {
            if (tick > 100) throw new AssertionError("The server never closed the table menu");
            context.waitTick();
        }
        world.getServer().runOnServer(server -> {
            var table = (ArchaeologistTableBlockEntity) player(server).level().getBlockEntity(pos);
            table.clearContent();
        });
    }

    private static void fillGrid(TestSingleplayerContext world, BlockPos pos, Artifact artifact, int pieces) {
        world.getServer().runOnServer(server -> {
            var table = (ArchaeologistTableBlockEntity) player(server).level().getBlockEntity(pos);
            table.setItem(ArchaeologistTableBlockEntity.FRAGMENT, ItemStack.EMPTY);
            for (int i = 0; i < ArchaeologistTableBlockEntity.GRID_SIZE; i++) {
                table.setItem(ArchaeologistTableBlockEntity.GRID + i,
                    i < pieces ? new ItemStack(ArchaeologyContent.PIECES.get(artifact)) : ItemStack.EMPTY);
            }
        });
    }

    /** Survival: a plain brush is turned away by suspicious soul sand, a netherite one uncovers it; an artifact goes on cooldown. */
    private static void survival(ClientGameTestContext context, TestSingleplayerContext world, BlockPos origin) {
        BlockPos soul = origin.offset(-4, 0, -3);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.getInventory().setSelectedSlot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BRUSH));
            ServerLevel level = player.level();
            var block = (BrushableBlockEntity) level.getBlockEntity(soul);
            block.setLootTable(OtherworldSites.SOUL_SAND_VALLEY, 7);
            if (block.brush(level.getGameTime(), level, player, Direction.UP, player.getMainHandItem()))
                throw new AssertionError("A plain brush must not uncover suspicious soul sand");
        });
        try {
            context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.SURVIVAL && client.player.getMainHandItem().is(Items.BRUSH));
        } catch (AssertionError e) {
            String client = context.computeOnClient(c -> c.gameMode.getPlayerMode() + ", holds " + c.player.getMainHandItem()
                + ", screen " + c.gui.screen() + ", menu " + c.player.containerMenu.getClass().getSimpleName());
            String server = world.getServer().computeOnServer(s -> {
                ServerPlayer p = player(s);
                return p.gameMode() + ", holds " + p.getMainHandItem() + ", menu " + p.containerMenu.getClass().getSimpleName();
            });
            throw new AssertionError("Survival with a brush never reached the client. Client: " + client + "; server: " + server, e);
        }
        context.waitTicks(4);
        context.takeScreenshot("brush-gate-message");

        String found = world.getServer().computeOnServer(server -> {
            ServerPlayer player = player(server);
            ServerLevel level = player.level();
            ItemStack brush = new ItemStack(MeowArchaeology.BRUSHES.get(BrushTier.NETHERITE));
            player.setItemInHand(InteractionHand.MAIN_HAND, brush);
            var block = (BrushableBlockEntity) level.getBlockEntity(soul);
            long time = level.getGameTime() + 100;
            for (int stroke = 0; stroke < 40 && level.getBlockState(soul).is(OtherworldSites.SUSPICIOUS_SOUL_SAND); stroke++) {
                block.brush(time += 20, level, player, Direction.UP, brush);
            }
            if (!level.getBlockState(soul).is(Blocks.SOUL_SAND)) throw new AssertionError("The netherite brush must uncover the soul sand");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(soul).inflate(2));
            if (drops.isEmpty()) throw new AssertionError("Uncovered soul sand dropped nothing");
            String names = drops.stream().map(e -> e.getItem().toString()).toList().toString();
            drops.forEach(e -> e.discard());
            level.setBlockAndUpdate(soul, OtherworldSites.SUSPICIOUS_SOUL_SAND.defaultBlockState());
            return names;
        });
        MeowArchaeology.LOGGER.info("Client test: netherite brush uncovered suspicious soul sand: {}", found);

        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            Artifact[] hotbar = {Artifact.PILGRIM_LANTERN, Artifact.SCARAB_AMULET, Artifact.SUN_DISK, Artifact.TIDE_SHELL,
                Artifact.DROWNED_CROWN, Artifact.ANCESTOR_CHRONICLE, Artifact.WITHERED_BONE, Artifact.NETHER_HEART, Artifact.VOID_EYE};
            for (int i = 0; i < hotbar.length; i++) player.getInventory().setItem(i, new ItemStack(ArchaeologyContent.ARTIFACTS.get(hotbar[i])));
            player.inventoryMenu.broadcastChanges();
            ServerLevel level = player.level();
            for (int i = 0; i < 3; i++) {
                var cow = EntityTypes.COW.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                cow.snapTo(origin.getX() - 1.5 + i * 2, origin.getY(), origin.getZ() - 1.0, 180 + (i - 1) * 30, 0);
                cow.setNoAi(true);
                level.addFreshEntity(cow);
            }
        });
        context.waitFor(client -> client.player.getMainHandItem().is(ArchaeologyContent.ARTIFACTS.get(Artifact.PILGRIM_LANTERN))
            && client.level.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, new AABB(origin).inflate(6)).size() == 3);
        context.runOnClient(client -> client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND));
        context.waitFor(client -> client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem()));
        world.getServer().runOnServer(server -> {
            var cows = player(server).level().getEntitiesOfClass(Mob.class, new AABB(origin).inflate(6));
            if (cows.isEmpty() || !cows.stream().allMatch(cow -> cow.hasEffect(MobEffects.GLOWING)))
                throw new AssertionError("The lantern must make the cows glow");
        });
        context.waitTicks(8);
        context.takeScreenshot("lantern-glow-and-cooldown");
        world.getServer().runOnServer(server -> {
            player(server).level().getEntitiesOfClass(Mob.class, new AABB(origin).inflate(6)).forEach(mob -> mob.discard());
            player(server).setGameMode(GameType.CREATIVE);
        });
    }

    private static void advancements(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("advancement grant @a through meow_archaeology:collection/desert_strong");
        world.getServer().runCommand("advancement grant @a only meow_archaeology:collection/ocean_fragment");
        world.getServer().runCommand("advancement grant @a only meow_archaeology:collection/nether_fragment");
        var strong = MeowArchaeology.id("collection/desert_strong");
        context.waitFor(client -> {
            var all = client.player.connection.getAdvancements();
            var holder = all.get(strong);
            return holder != null && all.progress().containsKey(holder) && all.progress().get(holder).isDone();
        });
        context.runOnClient(client -> {
            client.gui.toastManager().clear();
            var all = client.player.connection.getAdvancements();
            client.gui.setScreen(new AdvancementsScreen(all));
            all.setSelectedTab(all.get(MeowArchaeology.id("collection/root")), true);
        });
        context.getInput().setCursorPos(0, 0);
        context.waitTicks(5);
        context.takeScreenshot("advancements");
        context.setScreen(() -> null);
    }

    private static void netherSites(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos valley = world.getServer().computeOnServer(server -> closest(server.getLevel(Level.NETHER), Biomes.SOUL_SAND_VALLEY, BlockPos.ZERO));
        if (valley == null) throw new AssertionError("No soul sand valley near the Nether origin");
        Sites sites = scan(world, Level.NETHER, valley, 4, Biomes.SOUL_SAND_VALLEY, 40);
        MeowArchaeology.LOGGER.info("Client test: soul sand valley at {}: {} suspicious soul sand, {} suspicious gravel with this mod's loot, "
            + "{} with a wrong loot table, in 9x9 chunks ({} of them in the valley)", valley, sites.first.size(), sites.second.size(),
            sites.wrongLoot, sites.biomeChunks);
        if (sites.first.isEmpty()) throw new AssertionError("No suspicious soul sand generated in a soul sand valley");
        if (sites.second.isEmpty()) throw new AssertionError("No Nether gravel site generated");
        if (sites.wrongLoot > 0) throw new AssertionError(sites.wrongLoot + " site blocks have no or a wrong loot table");
        showSite(context, world, "minecraft:the_nether", sites.first.getFirst(), OtherworldSites.SUSPICIOUS_SOUL_SAND, "nether-site");
        showSite(context, world, "minecraft:the_nether", sites.second.getFirst(), Blocks.SUSPICIOUS_GRAVEL, "nether-gravel-site");
    }

    private static void endSites(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos highlands = world.getServer().computeOnServer(server -> closest(server.getLevel(Level.END), Biomes.END_HIGHLANDS, new BlockPos(1500, 64, 0)));
        if (highlands == null) throw new AssertionError("No End highlands found");
        Sites sites = scan(world, Level.END, highlands, 5, Biomes.END_HIGHLANDS, 64);
        MeowArchaeology.LOGGER.info("Client test: End highlands at {}: {} suspicious end stone, {} with a wrong loot table, in 11x11 chunks ({} of them highlands)",
            highlands, sites.first.size(), sites.wrongLoot, sites.biomeChunks);
        if (sites.first.isEmpty()) throw new AssertionError("No suspicious end stone generated in the outer End");
        if (sites.wrongLoot > 0) throw new AssertionError(sites.wrongLoot + " site blocks have no or a wrong loot table");
        showSite(context, world, "minecraft:the_end", sites.first.getFirst(), OtherworldSites.SUSPICIOUS_END_STONE, "end-site");
    }

    private static BlockPos closest(ServerLevel level, ResourceKey<Biome> biome, BlockPos from) {
        var found = level.findClosestBiome3d(holder -> holder.is(biome), from, 6400, 32, 64);
        return found == null ? null : found.getFirst();
    }

    private record Sites(List<BlockPos> first, List<BlockPos> second, int wrongLoot, int biomeChunks) {
    }

    /** Generates (2r+1)^2 chunks around the position, one row per server call, collects the site blocks and counts chunks of the biome. */
    private static Sites scan(TestSingleplayerContext world, ResourceKey<Level> dimension, BlockPos center, int radius,
                              ResourceKey<Biome> biome, int biomeY) {
        List<BlockPos> first = new ArrayList<>(), second = new ArrayList<>();
        int[] wrong = {0}, inBiome = {0};
        int cx = center.getX() >> 4, cz = center.getZ() >> 4;
        for (int dx = -radius; dx <= radius; dx++) {
            int x = cx + dx;
            world.getServer().runOnServer(server -> {
                ServerLevel level = server.getLevel(dimension);
                for (int z = cz - radius; z <= cz + radius; z++) {
                    var chunk = (LevelChunk) level.getChunk(x, z, ChunkStatus.FULL, true);
                    if (level.getBiome(new BlockPos(x * 16 + 8, biomeY, z * 16 + 8)).is(biome)) inBiome[0]++;
                    var sections = chunk.getSections();
                    for (int s = 0; s < sections.length; s++) {
                        var section = sections[s];
                        if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(OtherworldSites.SUSPICIOUS_SOUL_SAND)
                            || state.is(OtherworldSites.SUSPICIOUS_END_STONE) || state.is(Blocks.SUSPICIOUS_GRAVEL))) continue;
                        int baseY = level.getSectionYFromSectionIndex(s) << 4;
                        for (int i = 0; i < 16; i++) for (int j = 0; j < 16; j++) for (int k = 0; k < 16; k++) {
                            var state = section.getBlockState(i, j, k);
                            BlockPos pos = new BlockPos(x * 16 + i, baseY + j, z * 16 + k);
                            String loot = state.is(OtherworldSites.SUSPICIOUS_SOUL_SAND) || state.is(OtherworldSites.SUSPICIOUS_END_STONE)
                                || state.is(Blocks.SUSPICIOUS_GRAVEL) ? lootOf(level, pos) : null;
                            if (loot == null) continue;
                            if (state.is(OtherworldSites.SUSPICIOUS_SOUL_SAND)) {
                                first.add(pos);
                                if (!loot.equals(OtherworldSites.SOUL_SAND_VALLEY.identifier().toString())) wrong[0]++;
                            } else if (state.is(OtherworldSites.SUSPICIOUS_END_STONE)) {
                                first.add(pos);
                                if (!loot.equals(OtherworldSites.OUTER_END.identifier().toString())) wrong[0]++;
                            } else if (loot.equals(OtherworldSites.NETHER_GRAVEL.identifier().toString())) {
                                second.add(pos);
                            }
                        }
                    }
                }
            });
        }
        return new Sites(first, second, wrong[0], inBiome[0]);
    }

    private static String lootOf(ServerLevel level, BlockPos pos) {
        var entity = level.getBlockEntity(pos);
        if (!(entity instanceof BrushableBlockEntity)) return "";
        return entity.saveWithoutMetadata(level.registryAccess()).getStringOr("LootTable", "");
    }

    /** Clears a little room in front of the site block, flies the player there and takes a screenshot without the HUD. */
    private static void showSite(ClientGameTestContext context, TestSingleplayerContext world, String dimension, BlockPos target,
                                 Block block, String name) {
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,
                net.minecraft.resources.Identifier.parse(dimension)));
            for (int x = -1; x <= 1; x++) for (int y = 1; y <= 3; y++) for (int z = 1; z <= 3; z++) {
                level.setBlockAndUpdate(target.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        });
        lookFrom(context, world, dimension, target.getX() + 0.5, target.getY() + 1.2, target.getZ() + 3.2,
            target.getX() + 0.5, target.getY() + 0.8, target.getZ() + 0.5);
        context.waitFor(client -> client.level.dimension().identifier().toString().equals(dimension)
            && client.level.getBlockState(target).is(block), 20 * 60);
        world.getConnection().waitForChunksRender();
        cleanShot(context, name);
    }

    private static void lookFrom(ClientGameTestContext context, TestSingleplayerContext world, String dimension,
                                 double x, double y, double z, double fx, double fy, double fz) {
        world.getServer().runCommand(String.format(Locale.ROOT, "execute in %s run tp @a %.2f %.2f %.2f facing %.2f %.2f %.2f",
            dimension, x, y, z, fx, fy, fz));
        world.getServer().runCommand("effect give @a night_vision infinite 0 true");
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        });
    }

    /** F3+A: rebuilds every chunk mesh, so blocks placed right before a screenshot are surely drawn. */
    private static void reloadChunks(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().holdKey(InputConstants.KEY_F3);
        context.getInput().pressKey(InputConstants.KEY_A);
        context.getInput().releaseKey(InputConstants.KEY_F3);
        context.waitTicks(5);
        world.getConnection().waitForChunksRender();
    }

    private static void cleanShot(ClientGameTestContext context, String name) {
        context.getInput().pressKey(InputConstants.KEY_F1);
        context.waitFor(client -> client.gui.hud.isHidden());
        context.waitTicks(10);
        context.takeScreenshot(name);
        context.getInput().pressKey(InputConstants.KEY_F1);
        context.waitFor(client -> !client.gui.hud.isHidden());
    }

    private static void hoverSlot(ClientGameTestContext context, int index) {
        double[] cursor = context.computeOnClient(client -> slotCenter(client, index));
        context.getInput().setCursorPos(cursor[0], cursor[1]);
        context.waitTicks(4);
    }

    private static double[] slotCenter(Minecraft client, int index) {
        var screen = (TestContainerScreenAccessor) client.gui.screen();
        var slot = client.player.containerMenu.getSlot(index);
        double scale = client.getWindow().getGuiScale();
        return new double[] {(screen.meow_archaeology_test$left() + slot.x + 8) * scale, (screen.meow_archaeology_test$top() + slot.y + 8) * scale};
    }
}
