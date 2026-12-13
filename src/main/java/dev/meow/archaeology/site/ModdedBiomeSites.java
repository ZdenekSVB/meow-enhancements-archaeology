package dev.meow.archaeology.site;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Vanilla dig sites in deserts of other mods (Biomes O' Plenty: dryland, lush desert), found by the convention tag
 * {@code c:is_desert}. Desert wells are placed here; desert pyramids come from the biome tag
 * {@code minecraft:has_structure/desert_pyramid} in this mod's data. Without such mods nothing changes.
 */
public final class ModdedBiomeSites {
    public static final TagKey<Biome> DESERTS = TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", "is_desert"));
    public static final ResourceKey<PlacedFeature> DESERT_WELL =
        ResourceKey.create(Registries.PLACED_FEATURE, Identifier.withDefaultNamespace("desert_well"));

    private ModdedBiomeSites() {
    }

    public static void initialize() {
        BiomeModifications.addFeature(BiomeSelectors.tag(DESERTS).and(BiomeSelectors.excludeByKey(Biomes.DESERT)),
            GenerationStep.Decoration.SURFACE_STRUCTURES, DESERT_WELL);
    }
}
