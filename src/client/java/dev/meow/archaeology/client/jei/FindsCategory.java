package dev.meow.archaeology.client.jei;

import dev.meow.archaeology.MeowArchaeology;
import java.util.Locale;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** What brushing a suspicious block at one dig site can give, with the chance per block. */
final class FindsCategory extends AbstractRecipeCategory<SiteFinds> {
    static final IRecipeType<SiteFinds> TYPE = IRecipeType.create(MeowArchaeology.id("finds"), SiteFinds.class);
    private static final int COLUMNS = 7;
    private static final int GRID_X = 27, GRID_Y = 13;

    FindsCategory(IGuiHelper gui) {
        super(TYPE, Component.translatable("jei.meow_archaeology.finds"), gui.createDrawableItemLike(Items.BRUSH), 154, 49);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SiteFinds site, IFocusGroup focuses) {
        builder.addInputSlot(1, GRID_Y).setStandardSlotBackground().add(site.block())
            .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(site.replacesVanilla()
                ? "jei.meow_archaeology.finds.extra" : "jei.meow_archaeology.finds.own").withStyle(ChatFormatting.GRAY)));
        builder.addInputSlot(1, GRID_Y + 18).setStandardSlotBackground().addItemStacks(site.brushes());
        for (int i = 0; i < site.finds().size(); i++) {
            SiteFinds.Find find = site.finds().get(i);
            String chance = String.format(Locale.ROOT, find.chance() < 1 ? "%.2f" : "%.1f", find.chance());
            builder.addOutputSlot(GRID_X + (i % COLUMNS) * 18, GRID_Y + (i / COLUMNS) * 18).setStandardSlotBackground()
                .add(find.stack())
                .addRichTooltipCallback((view, tooltip) -> {
                    tooltip.add(Component.translatable("jei.meow_archaeology.chance", chance).withStyle(ChatFormatting.GOLD));
                    if (find.max() > find.min()) {
                        tooltip.add(Component.translatable("jei.meow_archaeology.count", find.min(), find.max()).withStyle(ChatFormatting.GRAY));
                    }
                });
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, SiteFinds site, IFocusGroup focuses) {
        builder.addText(Component.translatable(site.translationKey()), getWidth(), 11)
            .setPosition(0, 0, getWidth(), 11, HorizontalAlignment.LEFT, VerticalAlignment.TOP)
            .setColor(0xFF404040);
    }

    @Override
    public @Nullable Identifier getIdentifier(SiteFinds site) {
        return MeowArchaeology.id("finds/" + site.key());
    }
}
