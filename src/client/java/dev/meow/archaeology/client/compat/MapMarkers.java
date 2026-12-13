package dev.meow.archaeology.client.compat;

import dev.meow.archaeology.ArchaeologyConfig;
import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.site.SiteMarkers;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Puts found dig sites on the map of Xaero's Minimap (also shown by Xaero's World Map) and of JourneyMap, as ordinary
 * points the player can rename, hide or delete. Without those mods nothing happens.
 */
public final class MapMarkers {
    private static final boolean XAERO = FabricLoader.getInstance().isModLoaded("xaerominimap")
        || FabricLoader.getInstance().isModLoaded("xaerominimapfair");
    private static final boolean JOURNEYMAP = FabricLoader.getInstance().isModLoaded("journeymap");

    private MapMarkers() {
    }

    public static void initialize() {
        ClientPlayNetworking.registerGlobalReceiver(SiteMarkers.Found.TYPE, (found, context) -> add(found));
    }

    /** RGB colour of a kind of site on the map. */
    public static int color(String site) {
        return switch (site) {
            case "desert" -> 0xFFD966;
            case "ocean" -> 0x55FFFF;
            case "trail" -> 0xFFAA00;
            case "nether" -> 0xFF5555;
            case "end" -> 0xAA00AA;
            default -> 0xAAAAAA;
        };
    }

    public static String name(String site) {
        return Component.translatable(site.isEmpty() ? "meow_archaeology.map.site" : "meow_archaeology.map.site." + site).getString();
    }

    /** Adds the point to every installed map; returns how many maps took it (for the tests). */
    public static int add(SiteMarkers.Found found) {
        if (!ArchaeologyConfig.local().client.mapMarkers || Minecraft.getInstance().level == null) return 0;
        int added = 0;
        String name = name(found.site());
        if (XAERO) {
            try {
                if (XaeroWaypoints.add(found, name)) added++;
            } catch (Throwable e) {
                MeowArchaeology.LOGGER.warn("Could not add a dig site to Xaero's Minimap", e);
            }
        }
        if (JOURNEYMAP) {
            try {
                if (JourneyMapWaypoints.add(found, name)) added++;
            } catch (Throwable e) {
                MeowArchaeology.LOGGER.warn("Could not add a dig site to JourneyMap", e);
            }
        }
        return added;
    }

    /** For the client test: points of this mod in JourneyMap (-1 without it). */
    public static int journeyMapCount() {
        return JOURNEYMAP ? JourneyMapWaypoints.count() : -1;
    }

    /** For the client test: points with this name in Xaero's current set (-1 without it). */
    public static int xaeroCount(String name) {
        return XAERO ? XaeroWaypoints.count(name) : -1;
    }
}
