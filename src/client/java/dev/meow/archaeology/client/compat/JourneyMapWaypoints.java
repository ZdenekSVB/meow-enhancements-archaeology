package dev.meow.archaeology.client.compat;

import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.site.SiteMarkers;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.common.JourneyMapPlugin;
import journeymap.api.v2.common.waypoint.Waypoint;
import journeymap.api.v2.common.waypoint.WaypointFactory;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/** JourneyMap (entry point "journeymap"): found dig sites become saved waypoints of this mod. */
@JourneyMapPlugin(apiVersion = "2.0.0")
public final class JourneyMapWaypoints implements IClientPlugin {
    private static IClientAPI api;

    @Override
    public void initialize(IClientAPI clientApi) {
        api = clientApi;
    }

    @Override
    public String getModId() {
        return MeowArchaeology.MOD_ID;
    }

    static boolean add(SiteMarkers.Found found, String name) {
        if (api == null) return false;
        var pos = found.pos();
        for (Waypoint earlier : api.getWaypoints(MeowArchaeology.MOD_ID)) {
            double dx = earlier.getX() - pos.getX(), dz = earlier.getZ() - pos.getZ();
            if (earlier.getName().equals(name) && found.dimension().equals(earlier.getPrimaryDimension())
                && dx * dx + dz * dz < SiteMarkers.SAME_SITE * SiteMarkers.SAME_SITE) return false;
        }
        var dimension = ResourceKey.create(Registries.DIMENSION, Identifier.parse(found.dimension()));
        Waypoint waypoint = WaypointFactory.createWaypoint(MeowArchaeology.MOD_ID, pos.above(), name, dimension, true);
        int rgb = MapMarkers.color(found.site());
        waypoint.setRed(rgb >> 16 & 0xFF);
        waypoint.setGreen(rgb >> 8 & 0xFF);
        waypoint.setBlue(rgb & 0xFF);
        api.addWaypoint(MeowArchaeology.MOD_ID, waypoint);
        return true;
    }

    /** For the client test: how many points of this mod JourneyMap holds. */
    public static int count() {
        return api == null ? -1 : api.getWaypoints(MeowArchaeology.MOD_ID).size();
    }
}
