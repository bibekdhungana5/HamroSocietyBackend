
package com.hamrosociety.util;

import com.hamrosociety.dto.MapPoint;

public final class GeoUtil {

    // Earth's approximate radius in metres
    private static final double EARTH_RADIUS_M = 6371000;

    // Prevent object creation
    private GeoUtil() {}

    public static double haversine(
            double lat1, double lng1,
            double lat2, double lng2) {

        // Step 1: Find coordinate differences
        // Step 2: Convert differences from degrees to radians
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);

        // Step 3: Calculate intermediate value 'a'
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);

        // Step 4: Calculate central angle 'c' in radians
        double c = 2 * Math.asin(Math.sqrt(a));

        // Step 5: Calculate distance in metres
        return EARTH_RADIUS_M * c;
    }

    public static double haversine(MapPoint a, MapPoint b) {
        return haversine(a.lat(), a.lng(), b.lat(), b.lng());
    }

    /** The point on the line a-b that is closest to p. It never goes past a or b. */
    public static MapPoint closestPoint(MapPoint p, MapPoint a, MapPoint b) {

        // On a small area the map is flat: x = lng * cos(lat), y = lat, measured from a
        double cos = Math.cos(Math.toRadians(p.lat()));
        double lineX = (b.lng() - a.lng()) * cos;
        double lineY = b.lat() - a.lat();
        double pointX = (p.lng() - a.lng()) * cos;
        double pointY = p.lat() - a.lat();

        double lengthSquared = lineX * lineX + lineY * lineY;
        if (lengthSquared == 0) {
            return a;
        }

        // 0 = at a, 1 = at b
        double part = (pointX * lineX + pointY * lineY) / lengthSquared;
        if (part <= 0) {
            return a;
        }
        if (part >= 1) {
            return b;
        }
        return new MapPoint(
                roundCoordinate(a.lat() + part * (b.lat() - a.lat())),
                roundCoordinate(a.lng() + part * (b.lng() - a.lng()))
        );
    }

    /** 6 decimals (about 10 cm), the same as the latitude and longitude columns. */
    public static double roundCoordinate(double degrees) {
        return Math.round(degrees * 1_000_000) / 1_000_000.0;
    }
}
