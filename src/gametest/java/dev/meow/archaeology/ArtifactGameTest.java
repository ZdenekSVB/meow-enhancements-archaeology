package dev.meow.archaeology;

import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactAbilities;
import dev.meow.archaeology.artifact.ArtifactAllies;
import dev.meow.archaeology.artifact.ArtifactPieceItem;
import dev.meow.archaeology.artifact.ArtifactSite;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import dev.meow.archaeology.workshop.ArchaeologistTableMenu;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class ArtifactGameTest {
    private static final BlockPos TABLE = new BlockPos(1, 2, 1);

    @GameTest(maxTicks = 100)
    public void tableCleansFragmentIntoPieceOfItsSite(GameTestHelper test) {
        test.setBlock(TABLE, ArchaeologyContent.TABLE);
        var table = test.getBlockEntity(TABLE, ArchaeologistTableBlockEntity.class);
        table.setItem(ArchaeologistTableBlockEntity.FRAGMENT, new ItemStack(ArchaeologyContent.FRAGMENTS.get(ArtifactSite.OCEAN), 2));
        table.setItem(ArchaeologistTableBlockEntity.BRUSH, new ItemStack(MeowArchaeology.BRUSHES.get(BrushTier.GOLDEN)));
        test.succeedWhen(() -> {
            test.assertTrue(table.getItem(ArchaeologistTableBlockEntity.FRAGMENT).isEmpty(), "both fragments cleaned");
            for (int i = 0; i < 2; i++) {
                var piece = table.getItem(ArchaeologistTableBlockEntity.GRID + i);
                test.assertTrue(piece.getItem() instanceof ArtifactPieceItem p && p.artifact.site == ArtifactSite.OCEAN,
                    "grid slot " + i + " holds an ocean piece, got " + piece);
            }
            test.assertTrue(table.getItem(ArchaeologistTableBlockEntity.BRUSH).getDamageValue() == 2, "brush wore by one per fragment");
        });
    }

    @GameTest
    public void weakArtifactNeedsFourPiecesAndConsumesThem(GameTestHelper test) {
        test.setBlock(TABLE, ArchaeologyContent.TABLE);
        var table = test.getBlockEntity(TABLE, ArchaeologistTableBlockEntity.class);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var menu = new ArchaeologistTableMenu(0, player.getInventory(), table, new SimpleContainerData(2));
        var piece = ArchaeologyContent.PIECES.get(Artifact.SCARAB_AMULET);
        for (int i = 0; i < 3; i++) table.setItem(ArchaeologistTableBlockEntity.GRID + i, new ItemStack(piece));
        table.setItem(ArchaeologistTableBlockEntity.GRID + 3, new ItemStack(ArchaeologyContent.PIECES.get(Artifact.SUN_DISK)));
        menu.broadcastChanges();
        var result = menu.getSlot(ArchaeologistTableMenu.RESULT_SLOT);
        test.assertFalse(result.hasItem(), "3 of 4 pieces must not assemble");
        table.setItem(ArchaeologistTableBlockEntity.GRID + 8, new ItemStack(piece));
        menu.broadcastChanges();
        test.assertTrue(result.getItem().is(ArchaeologyContent.ARTIFACTS.get(Artifact.SCARAB_AMULET)), "4 pieces assemble the amulet");
        var taken = result.remove(1);
        result.onTake(player, taken);
        int scarabLeft = 0;
        for (int i = 0; i < 9; i++) if (table.getItem(ArchaeologistTableBlockEntity.GRID + i).is(piece)) scarabLeft++;
        test.assertTrue(scarabLeft == 0, "assembling used the 4 scarab pieces");
        test.assertTrue(table.getItem(ArchaeologistTableBlockEntity.GRID + 3).is(ArchaeologyContent.PIECES.get(Artifact.SUN_DISK)),
            "other pieces stay in the grid");
        test.succeed();
    }

    @GameTest
    public void strongArtifactNeedsNinePieces(GameTestHelper test) {
        test.setBlock(TABLE, ArchaeologyContent.TABLE);
        var table = test.getBlockEntity(TABLE, ArchaeologistTableBlockEntity.class);
        var menu = new ArchaeologistTableMenu(0, test.makeMockPlayer(GameType.SURVIVAL).getInventory(), table, new SimpleContainerData(2));
        var piece = ArchaeologyContent.PIECES.get(Artifact.VOID_EYE);
        for (int i = 0; i < 8; i++) table.setItem(ArchaeologistTableBlockEntity.GRID + i, new ItemStack(piece));
        menu.broadcastChanges();
        test.assertFalse(menu.getSlot(ArchaeologistTableMenu.RESULT_SLOT).hasItem(), "8 of 9 pieces must not assemble");
        table.setItem(ArchaeologistTableBlockEntity.GRID + 8, new ItemStack(piece));
        menu.broadcastChanges();
        test.assertTrue(menu.getSlot(ArchaeologistTableMenu.RESULT_SLOT).getItem().is(ArchaeologyContent.ARTIFACTS.get(Artifact.VOID_EYE)),
            "9 pieces assemble the void eye");
        test.succeed();
    }

    @GameTest
    public void drownedCrownSummonsTwoAllies(GameTestHelper test) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) test.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        var player = test.makeMockServerPlayerInLevel();
        player.snapTo(test.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2, 2.5)));
        test.assertTrue(ArtifactAbilities.activate(Artifact.DROWNED_CROWN, test.getLevel(), player), "crown fires");
        var allies = test.getLevel().getEntitiesOfClass(Drowned.class, new AABB(player.blockPosition()).inflate(4), ArtifactAllies::isAlly);
        test.assertTrue(allies.size() == 2, "two allied drowned, got " + allies.size());
        allies.forEach(drowned -> drowned.discard());
        test.succeed();
    }

    @GameTest
    public void tideShellPushesMobsAway(GameTestHelper test) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 3; z++) test.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        var player = test.makeMockServerPlayerInLevel();
        player.snapTo(test.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)), -90, 0);
        var zombie = test.spawn(EntityTypes.ZOMBIE, new BlockPos(4, 2, 1));
        test.assertTrue(ArtifactAbilities.activate(Artifact.TIDE_SHELL, test.getLevel(), player), "shell fires");
        test.assertTrue(zombie.getDeltaMovement().x > 0.5, "zombie in front is pushed away, motion " + zombie.getDeltaMovement());
        test.succeed();
    }

    @GameTest
    public void fragmentsTagHoldsEverySite(GameTestHelper test) {
        for (ArtifactSite site : ArtifactSite.values()) {
            test.assertTrue(new ItemStack(ArchaeologyContent.FRAGMENTS.get(site)).is(
                net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, MeowArchaeology.id("encrusted_fragments"))),
                site + " fragment is tagged");
        }
        test.assertFalse(new ItemStack(Items.BRUSH).isEmpty(), "sanity");
        test.succeed();
    }
}
