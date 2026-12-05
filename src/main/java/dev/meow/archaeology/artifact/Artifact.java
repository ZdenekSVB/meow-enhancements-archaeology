package dev.meow.archaeology.artifact;

import java.util.Arrays;
import java.util.List;

/**
 * The ten artifacts. A weak one is assembled from 4 pieces, a strong one from 9.
 * Cooldowns are in ticks and are halved in the artifact's home site (see {@link ArtifactSite#isHome}).
 */
public enum Artifact {
    SCARAB_AMULET("scarab_amulet", ArtifactSite.DESERT, false, 25),
    SUN_DISK("sun_disk", ArtifactSite.DESERT, true, 90),
    TIDE_SHELL("tide_shell", ArtifactSite.OCEAN, false, 20),
    DROWNED_CROWN("drowned_crown", ArtifactSite.OCEAN, true, 120),
    PILGRIM_LANTERN("pilgrim_lantern", ArtifactSite.TRAIL, false, 30),
    ANCESTOR_CHRONICLE("ancestor_chronicle", ArtifactSite.TRAIL, true, 120),
    WITHERED_BONE("withered_bone", ArtifactSite.NETHER, false, 20),
    NETHER_HEART("nether_heart", ArtifactSite.NETHER, true, 90),
    SHULKER_PEARL("shulker_pearl", ArtifactSite.END, false, 25),
    VOID_EYE("void_eye", ArtifactSite.END, true, 60);

    public final String name;
    public final ArtifactSite site;
    public final boolean strong;
    public final int cooldownTicks;

    Artifact(String name, ArtifactSite site, boolean strong, int cooldownSeconds) {
        this.name = name;
        this.site = site;
        this.strong = strong;
        this.cooldownTicks = cooldownSeconds * 20;
    }

    public int piecesNeeded() {
        return strong ? 9 : 4;
    }

    public static List<Artifact> from(ArtifactSite site) {
        return Arrays.stream(values()).filter(artifact -> artifact.site == site).toList();
    }
}
