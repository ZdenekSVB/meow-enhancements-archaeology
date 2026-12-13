package dev.meow.archaeology.site;

import dev.meow.archaeology.ArchaeologyLoot;
import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.artifact.ArtifactSite;
import io.netty.buffer.ByteBuf;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/**
 * Map points for Xaero's Minimap and JourneyMap: when a player starts brushing a block of a dig site, the server tells
 * that player's client where it is and what kind of site it is; the client adds the point if a map mod is installed.
 * Sites close together count as one, so a ruin full of suspicious gravel gets a single point.
 */
public final class SiteMarkers {
    /** Blocks closer than this belong to the same site. */
    public static final int SAME_SITE = 48;
    /** Kind of site for each of this mod's tables (paths under {@code meow_archaeology:}). */
    private static final Map<String, ArtifactSite> KINDS = Map.ofEntries(
        Map.entry("archaeology/desert_pyramid", ArtifactSite.DESERT),
        Map.entry("archaeology/desert_well", ArtifactSite.DESERT),
        Map.entry("archaeology/nova_structures/desert_ruin_ruins", ArtifactSite.DESERT),
        Map.entry("archaeology/nova_structures/desert_ruin_inside_temple", ArtifactSite.DESERT),
        Map.entry("archaeology/ocean_ruin_cold", ArtifactSite.OCEAN),
        Map.entry("archaeology/ocean_ruin_warm", ArtifactSite.OCEAN),
        Map.entry("archaeology/nova_structures/conduit_ruin", ArtifactSite.OCEAN),
        Map.entry("archaeology/nova_structures/conduit_ruin_treasure", ArtifactSite.OCEAN),
        Map.entry("archaeology/trail_ruins_common", ArtifactSite.TRAIL),
        Map.entry("archaeology/trail_ruins_rare", ArtifactSite.TRAIL),
        Map.entry("archaeology/ruins", ArtifactSite.TRAIL),
        Map.entry("archaeology/jungle_ruins", ArtifactSite.TRAIL),
        Map.entry("archaeology/nova_structures/archeology_toxic", ArtifactSite.TRAIL),
        Map.entry("archaeology/nova_structures/cave_chamber", ArtifactSite.TRAIL),
        Map.entry("archaeology/nova_structures/crypt", ArtifactSite.TRAIL),
        Map.entry("archaeology/nova_structures/solitary_tree", ArtifactSite.TRAIL),
        Map.entry("archaeology/nether/gravel", ArtifactSite.NETHER),
        Map.entry("archaeology/nether/soul_sand_valley", ArtifactSite.NETHER),
        Map.entry("archaeology/end/outer_islands", ArtifactSite.END),
        Map.entry("archaeology/mes/end_sand", ArtifactSite.END));
    private static final Map<UUID, Deque<Found>> RECENT = new HashMap<>();

    private SiteMarkers() {
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(Found.TYPE, Found.CODEC);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RECENT.remove(handler.player.getUUID()));
    }

    /**
     * This mod's table for a suspicious block's loot table: the extra-find table of a vanilla or modded site, or the
     * table itself for this mod's Nether and End sites. Null when the block is no dig site (no table in an
     * archaeology folder).
     */
    public static @Nullable ResourceKey<LootTable> siteTable(@Nullable ResourceKey<LootTable> original) {
        if (original == null) return null;
        if (original.identifier().getNamespace().equals(MeowArchaeology.MOD_ID))
            return original.identifier().getPath().startsWith("archaeology/") ? original : null;
        return ArchaeologyLoot.extraTable(original);
    }

    /** The kind of a site, or null for tables of other mods and datapacks that this mod does not know. */
    public static @Nullable ArtifactSite kind(@Nullable ResourceKey<LootTable> siteTable) {
        return siteTable == null ? null : KINDS.get(siteTable.identifier().getPath());
    }

    public static Map<String, ArtifactSite> kinds() {
        return KINDS;
    }

    /** Called when a suspicious block gives up its loot table to a brushing player. */
    public static void found(LivingEntity user, Level level, BlockPos pos, @Nullable ResourceKey<LootTable> original) {
        if (!(user instanceof ServerPlayer player)) return;
        var table = siteTable(original);
        if (table == null || !ServerPlayNetworking.canSend(player, Found.TYPE)) return;
        ArtifactSite kind = kind(table);
        var found = new Found(pos.immutable(), kind == null ? "" : kind.name, level.dimension().identifier().toString());
        Deque<Found> recent = RECENT.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        for (Found earlier : recent) if (earlier.sameSite(found)) return;
        if (recent.size() >= 32) recent.removeFirst();
        recent.addLast(found);
        ServerPlayNetworking.send(player, found);
    }

    /** A dig site found by this player: where, which kind ({@link ArtifactSite#name}, empty if unknown), which dimension. */
    public record Found(BlockPos pos, String site, String dimension) implements CustomPacketPayload {
        public static final Type<Found> TYPE = new Type<>(MeowArchaeology.id("site_found"));
        public static final StreamCodec<ByteBuf, Found> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, Found::pos,
            ByteBufCodecs.STRING_UTF8, Found::site,
            ByteBufCodecs.STRING_UTF8, Found::dimension,
            Found::new);

        public boolean sameSite(Found other) {
            return dimension.equals(other.dimension) && pos.closerThan(other.pos, SAME_SITE);
        }

        @Override
        public Type<Found> type() {
            return TYPE;
        }
    }
}
