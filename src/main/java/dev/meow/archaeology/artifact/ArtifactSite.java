package dev.meow.archaeology.artifact;

import dev.meow.archaeology.MeowArchaeology;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;

/** Where a group of artifacts is dug up. Its artifacts recharge twice as fast in its home biomes. */
public enum ArtifactSite {
    DESERT("desert"),
    OCEAN("ocean"),
    TRAIL("trail"),
    NETHER("nether"),
    END("end");

    public final String name;
    /** {@code meow_archaeology:artifact_home/<site>}, a biome tag so datapacks can extend it. */
    public final TagKey<Biome> home;

    ArtifactSite(String name) {
        this.name = name;
        this.home = TagKey.create(Registries.BIOME, MeowArchaeology.id("artifact_home/" + name));
    }

    public boolean isHome(Player player) {
        if (this == OCEAN && player.isInWater()) return true;
        return player.level().getBiome(player.blockPosition()).is(home);
    }
}
