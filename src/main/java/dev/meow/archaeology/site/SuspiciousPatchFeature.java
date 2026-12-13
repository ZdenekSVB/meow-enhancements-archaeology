package dev.meow.archaeology.site;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.meow.archaeology.ArchaeologyConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A few suspicious blocks in the open landscape: near the origin it looks for {@code target} blocks with air above and
 * solid ground below, swaps up to {@code count} of them for {@code suspicious} and gives each the loot table.
 */
public record SuspiciousPatchFeature(Block target, Block suspicious, ResourceKey<LootTable> lootTable, int count, int tries)
    implements Feature {
    public static final MapCodec<SuspiciousPatchFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("target").forGetter(SuspiciousPatchFeature::target),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("suspicious").forGetter(SuspiciousPatchFeature::suspicious),
            ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("loot_table").forGetter(SuspiciousPatchFeature::lootTable),
            Codec.intRange(1, 16).optionalFieldOf("count", 3).forGetter(SuspiciousPatchFeature::count),
            Codec.intRange(1, 256).optionalFieldOf("tries", 48).forGetter(SuspiciousPatchFeature::tries))
        .apply(i, SuspiciousPatchFeature::new));

    /** How far up and down from a try's starting point the column is searched for an exposed target block. */
    private static final int SCAN = 6;

    @Override
    public MapCodec<SuspiciousPatchFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        // The settings scale how many blocks a site gets; at 0 % no new sites appear.
        int percent = ArchaeologyConfig.gameplay().otherworldSites;
        int scaled = (1 + random.nextInt(count)) * percent;
        int wanted = scaled / 100 + (random.nextInt(100) < scaled % 100 ? 1 : 0);
        if (wanted == 0) return false;
        int placed = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int attempt = 0; attempt < tries && placed < wanted; attempt++) {
            int x = origin.getX() + random.nextInt(7) - 3;
            int z = origin.getZ() + random.nextInt(7) - 3;
            for (int dy = SCAN; dy >= -SCAN; dy--) {
                pos.set(x, origin.getY() + dy, z);
                if (level.isOutsideBuildHeight(pos) || !fits(level, pos)) continue;
                level.setBlock(pos, suspicious.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (level.getBlockEntity(pos) instanceof BrushableBlockEntity brushable) {
                    brushable.setLootTable(lootTable, random.nextLong());
                }
                placed++;
                break;
            }
        }
        return placed > 0;
    }

    /** A target block you can see (air above) that will not fall (sturdy block below). */
    private boolean fits(WorldGenLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(target)
            && level.getBlockState(pos.above()).isAir()
            && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }
}
