package dev.meow.archaeology;

import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactAbilities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Things a player would try by hand: every artifact ability, cooldowns and advancements. Real worldgen and screens are checked by the client test. */
public final class GameplayGameTest {
    private static ServerPlayer playerOnFloor(GameTestHelper test, int size, double x, double z, float yRot) {
        for (int i = 0; i < size; i++) for (int j = 0; j < size; j++) test.setBlock(new BlockPos(i, 1, j), Blocks.STONE);
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        player.snapTo(test.absoluteVec(new Vec3(x, 2, z)), yRot, 0);
        return player;
    }

    @GameTest
    public void scarabDashesAndCancelsFallDamage(GameTestHelper test) {
        ServerPlayer player = playerOnFloor(test, 5, 2.5, 2.5, -90);
        test.assertTrue(ArtifactAbilities.activate(Artifact.SCARAB_AMULET, test.getLevel(), player), "scarab fires");
        test.assertTrue(player.getDeltaMovement().x > 1.0 && player.getDeltaMovement().y > 0.2, "dash pushes forward and up: " + player.getDeltaMovement());
        float before = player.getHealth();
        player.hurtServer(test.getLevel(), test.getLevel().damageSources().fall(), 6);
        test.assertTrue(player.getHealth() == before, "first fall after the dash does no damage");
        test.succeed();
    }

    @GameTest
    public void sunDiskBurnsUndeadAndHeals(GameTestHelper test) {
        ServerPlayer player = playerOnFloor(test, 7, 3.5, 3.5, 0);
        player.setHealth(6);
        var zombie = test.spawn(EntityTypes.ZOMBIE, new BlockPos(5, 2, 5));
        var cow = test.spawn(EntityTypes.COW, new BlockPos(1, 2, 5));
        test.assertTrue(ArtifactAbilities.activate(Artifact.SUN_DISK, test.getLevel(), player), "sun disk fires");
        test.assertTrue(zombie.isOnFire() && zombie.getHealth() < zombie.getMaxHealth(), "zombie burns and is hurt");
        test.assertFalse(cow.isOnFire(), "a cow is not undead");
        test.assertTrue(player.getHealth() >= 14, "player healed to " + player.getHealth());
        test.succeed();
    }

    @GameTest
    public void lanternMakesCreaturesGlow(GameTestHelper test) {
        ServerPlayer player = playerOnFloor(test, 7, 3.5, 3.5, 0);
        var cow = test.spawn(EntityTypes.COW, new BlockPos(5, 2, 5));
        test.assertTrue(ArtifactAbilities.activate(Artifact.PILGRIM_LANTERN, test.getLevel(), player), "lantern fires");
        test.assertTrue(cow.hasEffect(MobEffects.GLOWING), "cow glows");
        test.succeed();
    }

    @GameTest
    public void witheredBoneFiresASkull(GameTestHelper test) {
        ServerPlayer player = playerOnFloor(test, 5, 2.5, 2.5, -90);
        test.assertTrue(ArtifactAbilities.activate(Artifact.WITHERED_BONE, test.getLevel(), player), "bone fires");
        var skulls = test.getLevel().getEntitiesOfClass(WitherSkull.class, new AABB(player.blockPosition()).inflate(4));
        test.assertTrue(skulls.size() == 1 && skulls.get(0).getOwner() == player, "one wither skull owned by the player, got " + skulls);
        skulls.forEach(s -> s.discard());
        test.succeed();
    }

    @GameTest
    public void netherHeartRingsFireAndProtects(GameTestHelper test) {
        ServerPlayer player = playerOnFloor(test, 7, 3.5, 3.5, 0);
        var zombie = test.spawn(EntityTypes.ZOMBIE, new BlockPos(5, 2, 3));
        test.assertTrue(ArtifactAbilities.activate(Artifact.NETHER_HEART, test.getLevel(), player), "heart fires");
        test.assertTrue(zombie.isOnFire(), "zombie nearby burns");
        test.assertTrue(player.hasEffect(MobEffects.FIRE_RESISTANCE), "player resists fire");
        test.succeed();
    }

    @GameTest
    public void shulkerPearlLevitatesMobsInFront(GameTestHelper test) {
        ServerPlayer player = playerOnFloor(test, 8, 1.5, 1.5, -90);
        var ahead = test.spawn(EntityTypes.ZOMBIE, new BlockPos(5, 2, 1));
        var behind = test.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 2, 6));
        test.assertTrue(ArtifactAbilities.activate(Artifact.SHULKER_PEARL, test.getLevel(), player), "pearl fires");
        test.assertTrue(ahead.hasEffect(MobEffects.LEVITATION), "zombie in front levitates");
        test.assertFalse(behind.hasEffect(MobEffects.LEVITATION), "zombie elsewhere does not");
        test.succeed();
    }

    @GameTest
    public void voidEyeTeleportsWhereYouLook(GameTestHelper test) {
        ServerPlayer player = playerOnFloor(test, 8, 0.5, 1.5, -90);
        for (int x = 0; x < 8; x++) for (int z = 0; z < 3; z++) test.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        double startX = player.getX();
        test.assertTrue(ArtifactAbilities.activate(Artifact.VOID_EYE, test.getLevel(), player), "eye fires");
        test.assertTrue(player.getX() - startX >= 2.5, "moved forward by " + (player.getX() - startX));
        test.succeed();
    }

    @GameTest
    public void chronicleTakesYouToRespawn(GameTestHelper test) {
        ServerPlayer player = playerOnFloor(test, 3, 1.5, 1.5, 0);
        Vec3 start = player.position();
        test.assertTrue(ArtifactAbilities.activate(Artifact.ANCESTOR_CHRONICLE, test.getLevel(), player), "chronicle fires");
        var now = test.getLevel().getServer().getPlayerList().getPlayer(player.getUUID());
        test.assertTrue(now != null && now.position().distanceTo(start) > 1, "player moved to the respawn point");
        test.succeed();
    }

    @GameTest
    public void cooldownIsHalvedAtHome(GameTestHelper test) {
        var item = (dev.meow.archaeology.artifact.ArtifactItem) ArchaeologyContent.ARTIFACTS.get(Artifact.TIDE_SHELL);
        int full = Artifact.TIDE_SHELL.cooldownTicks;
        test.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        test.setBlock(new BlockPos(3, 1, 1), Blocks.STONE);
        test.setBlock(new BlockPos(3, 2, 1), Blocks.WATER);
        test.setBlock(new BlockPos(3, 3, 1), Blocks.WATER);
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        for (boolean inWater : new boolean[] {false, true}) {
            player.snapTo(test.absoluteVec(new Vec3(inWater ? 3.5 : 1.5, 2, 1.5)));
            player.baseTick();
            test.assertTrue(player.isInWater() == inWater, "player in water: " + player.isInWater());
            int expected = inWater ? full / 2 : full;
            test.assertTrue(item.cooldownFor(player) == expected,
                (inWater ? "at home" : "away from home") + " the cooldown is " + expected + ", got " + item.cooldownFor(player));
        }
        test.succeed();
    }

    @GameTest
    public void advancementsAreGrantedByItems(GameTestHelper test) {
        ServerPlayer player = test.makeMockServerPlayerInLevel();
        var manager = test.getLevel().getServer().getAdvancements();
        player.getInventory().add(new ItemStack(ArchaeologyContent.TABLE_ITEM));
        player.getInventory().add(new ItemStack(ArchaeologyContent.FRAGMENTS.get(dev.meow.archaeology.artifact.ArtifactSite.OCEAN)));
        player.getInventory().add(new ItemStack(ArchaeologyContent.ARTIFACTS.get(Artifact.DROWNED_CROWN)));
        player.inventoryMenu.broadcastChanges();
        for (String path : new String[] {"root", "ocean_fragment", "ocean_strong"}) {
            var holder = manager.get(MeowArchaeology.id("collection/" + path));
            test.assertTrue(holder != null && player.getAdvancements().getOrStartProgress(holder).isDone(), path + " should be granted");
        }
        var curator = manager.get(MeowArchaeology.id("collection/curator"));
        test.assertFalse(player.getAdvancements().getOrStartProgress(curator).isDone(), "curator needs all ten");
        test.succeed();
    }
}
