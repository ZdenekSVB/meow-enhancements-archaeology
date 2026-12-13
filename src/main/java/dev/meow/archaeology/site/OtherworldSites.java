package dev.meow.archaeology.site;

import dev.meow.archaeology.MeowArchaeology;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/**
 * Dig sites in the Nether and the End, free in the landscape: suspicious soul sand in soul sand valleys, suspicious
 * gravel on Nether gravel and suspicious end stone on the outer End islands. Only a netherite brush uncovers them.
 */
public final class OtherworldSites {
    public static final Block SUSPICIOUS_SOUL_SAND = block("suspicious_soul_sand", Blocks.SOUL_SAND,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).instrument(NoteBlockInstrument.COW_BELL)
            .strength(0.25f).sound(BlockSoundSets.SOUL_SAND).pushReaction(PushReaction.POPPED));
    public static final Block SUSPICIOUS_END_STONE = block("suspicious_end_stone", Blocks.END_STONE,
        BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instrument(NoteBlockInstrument.BASEDRUM)
            .strength(0.25f).sound(BlockSoundSets.STONE).pushReaction(PushReaction.POPPED));
    public static final BlockItem SUSPICIOUS_SOUL_SAND_ITEM = item(SUSPICIOUS_SOUL_SAND);
    public static final BlockItem SUSPICIOUS_END_STONE_ITEM = item(SUSPICIOUS_END_STONE);

    public static final ResourceKey<LootTable> SOUL_SAND_VALLEY = loot("nether/soul_sand_valley");
    public static final ResourceKey<LootTable> NETHER_GRAVEL = loot("nether/gravel");
    public static final ResourceKey<LootTable> OUTER_END = loot("end/outer_islands");

    private OtherworldSites() {
    }

    public static void initialize() {
        BlockEntityTypes.BRUSHABLE_BLOCK.addValidBlock(SUSPICIOUS_SOUL_SAND);
        BlockEntityTypes.BRUSHABLE_BLOCK.addValidBlock(SUSPICIOUS_END_STONE);
        Registry.register(BuiltInRegistries.FEATURE_TYPE, MeowArchaeology.id("suspicious_patch"), SuspiciousPatchFeature.CODEC);
        GenerationStep.Decoration step = GenerationStep.Decoration.TOP_LAYER_MODIFICATION;
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.SOUL_SAND_VALLEY), step, placed("soul_sand_valley_site"));
        BiomeModifications.addFeature(BiomeSelectors.foundInTheNether(), step, placed("nether_gravel_site"));
        // Every End biome (#minecraft:is_end) but the central island, so End biomes of other mods (Biomes O' Plenty) get
        // sites too. The tag, not the dimension's biome source, so it does not depend on how the world was set up.
        BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_END).and(BiomeSelectors.excludeByKey(Biomes.THE_END)), step,
            placed("outer_end_site"));
    }

    /** Whether this loot table belongs to a Nether or End site, so the block needs an otherworldly brush. */
    public static boolean isOtherworldly(@Nullable ResourceKey<LootTable> table) {
        if (table == null || !table.identifier().getNamespace().equals(MeowArchaeology.MOD_ID)) return false;
        String path = table.identifier().getPath();
        return path.startsWith("archaeology/nether/") || path.startsWith("archaeology/end/");
    }

    private static Block block(String name, Block turnsInto, BlockBehaviour.Properties properties) {
        var key = ResourceKey.create(Registries.BLOCK, MeowArchaeology.id(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, new BrushableBlock(turnsInto,
            turnsInto == Blocks.SOUL_SAND ? SoundEvents.BRUSH_SAND : SoundEvents.BRUSH_GRAVEL,
            turnsInto == Blocks.SOUL_SAND ? SoundEvents.BRUSH_SAND_COMPLETED : SoundEvents.BRUSH_GRAVEL_COMPLETED,
            properties.setId(key)));
    }

    private static BlockItem item(Block block) {
        var id = BuiltInRegistries.BLOCK.getKey(block);
        return Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block,
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
    }

    private static ResourceKey<LootTable> loot(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, MeowArchaeology.id("archaeology/" + path));
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, MeowArchaeology.id(name));
    }
}
