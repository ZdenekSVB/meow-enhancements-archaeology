package dev.meow.archaeology.client.compat;

import dev.meow.archaeology.site.SiteMarkers;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.WaypointPurpose;

/** Xaero's Minimap has no public API for points; this uses its own classes, the way its death points are made. */
final class XaeroWaypoints {
    private XaeroWaypoints() {
    }

    static boolean add(SiteMarkers.Found found, String name) throws java.io.IOException {
        var session = BuiltInHudModules.MINIMAP.getCurrentSession();
        if (session == null) return false;
        var world = session.getWorldManager().getCurrentWorld();
        if (world == null) return false;
        var set = world.getCurrentWaypointSet();
        if (set == null) return false;
        var pos = found.pos();
        for (Waypoint earlier : set.getWaypoints()) {
            double dx = earlier.getX() - pos.getX(), dz = earlier.getZ() - pos.getZ();
            if (earlier.getName().equals(name) && dx * dx + dz * dz < SiteMarkers.SAME_SITE * SiteMarkers.SAME_SITE) return false;
        }
        set.add(new Waypoint(pos.getX(), pos.getY() + 1, pos.getZ(), name, initials(name), color(found.site()), WaypointPurpose.NORMAL));
        session.getWorldManagerIO().saveWorld(world);
        return true;
    }

    static int count(String name) {
        var session = BuiltInHudModules.MINIMAP.getCurrentSession();
        var world = session == null ? null : session.getWorldManager().getCurrentWorld();
        var set = world == null ? null : world.getCurrentWaypointSet();
        if (set == null) return 0;
        int count = 0;
        for (Waypoint waypoint : set.getWaypoints()) if (waypoint.getName().equals(name)) count++;
        return count;
    }

    /** Xaero shows one or two letters in the point. */
    private static String initials(String name) {
        return name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
    }

    private static WaypointColor color(String site) {
        return switch (site) {
            case "desert" -> WaypointColor.YELLOW;
            case "ocean" -> WaypointColor.AQUA;
            case "trail" -> WaypointColor.BROWN;
            case "nether" -> WaypointColor.RED;
            case "end" -> WaypointColor.DARK_PURPLE;
            default -> WaypointColor.GRAY;
        };
    }
}
