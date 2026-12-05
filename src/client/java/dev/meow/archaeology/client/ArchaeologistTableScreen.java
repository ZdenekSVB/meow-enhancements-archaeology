package dev.meow.archaeology.client;

import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.CLEAN_ARROW_X;
import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.CLEAN_ARROW_Y;
import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.GRID_X;
import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.GRID_Y;
import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.RESULT_ARROW_X;
import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.RESULT_ARROW_Y;
import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.RESULT_SLOT;

import dev.meow.archaeology.ArchaeologyContent;
import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactPieceItem;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import dev.meow.archaeology.workshop.ArchaeologistTableMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Variant A "skládačka": cleaning column on the left, the 3×3 assembly grid in the middle, the artifact on the right.
 * Empty grid slots show the missing pieces of the artifact being assembled as faded ghosts.
 */
public final class ArchaeologistTableScreen extends AbstractContainerScreen<ArchaeologistTableMenu> {
    private static final Identifier TEXTURE = MeowArchaeology.id("textures/gui/container/archaeologist_table.png");
    private static final Identifier PROGRESS = Identifier.withDefaultNamespace("container/furnace/burn_progress");

    public ArchaeologistTableScreen(ArchaeologistTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int x = leftPos, y = topPos;
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, imageWidth, imageHeight, 256, 256);
        int cleaned = Mth.ceil(menu.cleaningProgress() * 24);
        if (cleaned > 0) g.blitSprite(RenderPipelines.GUI_TEXTURED, PROGRESS, 24, 16, 0, 0, x + CLEAN_ARROW_X, y + CLEAN_ARROW_Y, cleaned, 16);
        if (menu.getSlot(RESULT_SLOT).hasItem()) g.blitSprite(RenderPipelines.GUI_TEXTURED, PROGRESS, x + RESULT_ARROW_X, y + RESULT_ARROW_Y, 24, 16);
        drawGhosts(g, x, y);
    }

    /** Faded pieces in the empty slots, one per piece still missing. */
    private void drawGhosts(GuiGraphicsExtractor g, int x, int y) {
        Artifact target = menu.target();
        if (target == null) return;
        int have = 0;
        for (int i = 0; i < ArchaeologistTableBlockEntity.GRID_SIZE; i++) {
            if (menu.gridItem(i).getItem() instanceof ArtifactPieceItem piece && piece.artifact == target) have++;
        }
        int missing = target.piecesNeeded() - have;
        ItemStack ghost = new ItemStack(ArchaeologyContent.PIECES.get(target));
        for (int i = 0; i < ArchaeologistTableBlockEntity.GRID_SIZE && missing > 0; i++) {
            if (!menu.gridItem(i).isEmpty()) continue;
            int sx = x + GRID_X + (i % 3) * 18, sy = y + GRID_Y + (i / 3) * 18;
            g.fakeItem(ghost, sx, sy);
            g.fill(sx, sy, sx + 16, sy + 16, 0xA08B8B8B);
            missing--;
        }
        if (!menu.getSlot(RESULT_SLOT).hasItem()) {
            int rx = x + ArchaeologistTableMenu.RESULT_X, ry = y + ArchaeologistTableMenu.RESULT_Y;
            g.fakeItem(new ItemStack(ArchaeologyContent.ARTIFACTS.get(target)), rx, ry);
            g.fill(rx, ry, rx + 16, ry + 16, 0xB08B8B8B);
        }
    }
}
