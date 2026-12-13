package dev.meow.archaeology.client.jei;

import dev.meow.archaeology.ArchaeologyContent;
import dev.meow.archaeology.BrushTier;
import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactSite;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Archaeologist's table, left column: a brush cleans an encrusted fragment into a random piece of its site's artifacts. */
final class CleaningCategory extends AbstractRecipeCategory<ArtifactSite> {
    static final IRecipeType<ArtifactSite> TYPE = IRecipeType.create(MeowArchaeology.id("cleaning"), ArtifactSite.class);

    CleaningCategory(IGuiHelper gui) {
        super(TYPE, Component.translatable("jei.meow_archaeology.cleaning"),
            gui.createDrawableItemLike(ArchaeologyContent.FRAGMENTS.get(ArtifactSite.DESERT)), 100, 40);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ArtifactSite site, IFocusGroup focuses) {
        builder.addInputSlot(1, 1).setStandardSlotBackground().add(ArchaeologyContent.FRAGMENTS.get(site));
        List<ItemStack> brushes = new ArrayList<>();
        brushes.add(new ItemStack(Items.BRUSH));
        MeowArchaeology.BRUSHES.values().forEach(brush -> brushes.add(new ItemStack(brush)));
        builder.addInputSlot(1, 23).setStandardSlotBackground().addItemStacks(brushes);
        List<Artifact> pieces = Artifact.from(site);
        String chance = String.format(Locale.ROOT, "%.0f", 100.0 / pieces.size());
        for (int i = 0; i < pieces.size(); i++) {
            builder.addOutputSlot(61 + i * 20, 12).setStandardSlotBackground().add(ArchaeologyContent.PIECES.get(pieces.get(i)))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                    Component.translatable("jei.meow_archaeology.piece_chance", chance).withStyle(ChatFormatting.GOLD)));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ArtifactSite site, IFocusGroup focuses) {
        int vanilla = ArchaeologistTableBlockEntity.cleaningTime(new ItemStack(Items.BRUSH));
        int golden = ArchaeologistTableBlockEntity.cleaningTime(new ItemStack(MeowArchaeology.BRUSHES.get(BrushTier.GOLDEN)));
        builder.addAnimatedRecipeArrowWidget(vanilla).setPosition(26, 12).setTooltip(List.of(
            Component.translatable("jei.meow_archaeology.cleaning_time", seconds(vanilla)),
            Component.translatable("jei.meow_archaeology.cleaning_time.golden", seconds(golden)).withStyle(ChatFormatting.GRAY),
            Component.translatable("jei.meow_archaeology.cleaning_wear").withStyle(ChatFormatting.GRAY)));
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, ticks % 20 == 0 ? "%.0f" : "%.1f", ticks / 20.0);
    }

    @Override
    public @Nullable Identifier getIdentifier(ArtifactSite site) {
        return MeowArchaeology.id("cleaning/" + site.name);
    }
}
