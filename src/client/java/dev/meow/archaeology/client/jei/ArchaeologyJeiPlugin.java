package dev.meow.archaeology.client.jei;

import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.CLEAN_ARROW_X;
import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.CLEAN_ARROW_Y;
import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.RESULT_ARROW_X;
import static dev.meow.archaeology.workshop.ArchaeologistTableMenu.RESULT_ARROW_Y;

import dev.meow.archaeology.ArchaeologyContent;
import dev.meow.archaeology.BrushTier;
import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.artifact.Artifact;
import dev.meow.archaeology.artifact.ArtifactSite;
import dev.meow.archaeology.client.ArchaeologistTableScreen;
import dev.meow.archaeology.site.OtherworldSites;
import dev.meow.archaeology.workshop.ArchaeologistTableBlockEntity;
import dev.meow.archaeology.workshop.ArchaeologistTableMenu;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * JEI support, loaded only when JEI is installed (entrypoint {@code jei_mod_plugin}). Adds the table's two steps,
 * the finds of every dig site, info pages for the brushes and the otherworldly blocks, clickable arrows in the
 * table screen and moving pieces into the grid with JEI's "+" button.
 */
public final class ArchaeologyJeiPlugin implements IModPlugin {
    /** Inventory slots of {@link ArchaeologistTableMenu}: they follow the table's slots and the result slot. */
    private static final int INVENTORY_START = ArchaeologistTableBlockEntity.SIZE + 1;
    public static final IRecipeType<ArtifactSite> CLEANING = CleaningCategory.TYPE;
    public static final IRecipeType<Artifact> ASSEMBLY = AssemblyCategory.TYPE;
    public static final IRecipeType<SiteFinds> FINDS = FindsCategory.TYPE;
    /** Set while a world is open; the client game test reads JEI through it. */
    public static volatile @Nullable IJeiRuntime runtime;

    @Override
    public Identifier getPluginUid() {
        return MeowArchaeology.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new CleaningCategory(gui), new AssemblyCategory(gui), new FindsCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(CleaningCategory.TYPE, List.of(ArtifactSite.values()));
        registration.addRecipes(AssemblyCategory.TYPE, List.of(Artifact.values()));
        registration.addRecipes(FindsCategory.TYPE, SiteFinds.load());

        for (BrushTier tier : BrushTier.values()) {
            registration.addIngredientInfo(MeowArchaeology.BRUSHES.get(tier), Component.translatable("jei.meow_archaeology.info." + tier.name));
        }
        registration.addIngredientInfo(OtherworldSites.SUSPICIOUS_SOUL_SAND_ITEM, Component.translatable("jei.meow_archaeology.info.otherworldly_block"));
        registration.addIngredientInfo(OtherworldSites.SUSPICIOUS_END_STONE_ITEM, Component.translatable("jei.meow_archaeology.info.otherworldly_block"));
        registration.addIngredientInfo(ArchaeologyContent.TABLE_ITEM, Component.translatable("jei.meow_archaeology.info.archaeologist_table"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(CleaningCategory.TYPE, ArchaeologyContent.TABLE_ITEM);
        registration.addCraftingStation(AssemblyCategory.TYPE, ArchaeologyContent.TABLE_ITEM);
        registration.addCraftingStation(FindsCategory.TYPE, Items.BRUSH);
        for (BrushTier tier : BrushTier.values()) registration.addCraftingStation(FindsCategory.TYPE, MeowArchaeology.BRUSHES.get(tier));
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(ArchaeologistTableScreen.class, CLEAN_ARROW_X, CLEAN_ARROW_Y, 24, 16, CleaningCategory.TYPE);
        registration.addRecipeClickArea(ArchaeologistTableScreen.class, RESULT_ARROW_X, RESULT_ARROW_Y, 24, 16, AssemblyCategory.TYPE);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(ArchaeologistTableMenu.class, ArchaeologyContent.TABLE_MENU, CleaningCategory.TYPE,
            ArchaeologistTableBlockEntity.FRAGMENT, 2, INVENTORY_START, 36);
        registration.addRecipeTransferHandler(ArchaeologistTableMenu.class, ArchaeologyContent.TABLE_MENU, AssemblyCategory.TYPE,
            ArchaeologistTableBlockEntity.GRID, ArchaeologistTableBlockEntity.GRID_SIZE, INVENTORY_START, 36);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }
}
