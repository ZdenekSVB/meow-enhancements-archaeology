package dev.meow.archaeology.client.jei;

import dev.meow.archaeology.ArchaeologyContent;
import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.artifact.Artifact;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Archaeologist's table, the 3×3 grid: 4 pieces make a weak artifact, 9 a strong one, in any slots.
 * The nine input slots match the table's grid slots in order, so JEI can move pieces in (see the transfer handler).
 */
final class AssemblyCategory extends AbstractRecipeCategory<Artifact> {
    static final IRecipeType<Artifact> TYPE = IRecipeType.create(MeowArchaeology.id("assembly"), Artifact.class);

    AssemblyCategory(IGuiHelper gui) {
        super(TYPE, Component.translatable("jei.meow_archaeology.assembly"),
            gui.createDrawableItemLike(ArchaeologyContent.TABLE_ITEM), 118, 56);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Artifact artifact, IFocusGroup focuses) {
        for (int i = 0; i < 9; i++) {
            IRecipeSlotBuilder slot = builder.addInputSlot(1 + (i % 3) * 18, 1 + (i / 3) * 18).setStandardSlotBackground();
            if (i < artifact.piecesNeeded()) slot.add(ArchaeologyContent.PIECES.get(artifact));
        }
        builder.addOutputSlot(97, 20).setOutputSlotBackground().add(ArchaeologyContent.ARTIFACTS.get(artifact));
        builder.setShapeless(100, 0);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Artifact artifact, IFocusGroup focuses) {
        builder.addRecipeArrow().setPosition(63, 19);
    }

    @Override
    public @Nullable Identifier getIdentifier(Artifact artifact) {
        return MeowArchaeology.id("assembly/" + artifact.name);
    }
}
