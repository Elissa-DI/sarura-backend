package com.sarura.activities_service.utils;

import java.util.List;

public class GeoUtils {

    private static final double EARTH_RADIUS_METERS = 6371000.0;

    private GeoUtils() {
    }

    /**
     * Approximates polygon area in hectares from lat/lng boundary points, via an
     * equirectangular projection centered on the polygon's average latitude and the
     * shoelace formula. Accurate enough for farm-plot-sized areas - not meant for
     * anything continent-scale, and not a substitute for a real geometry column if
     * this ever needs to do spatial queries (nearest field, overlap checks, ...).
     */
    public static double calculateAreaHectares(List<GeoPoint> points) {
        if (points == null || points.size() < 3) {
            return 0.0;
        }

        double avgLatRad = Math.toRadians(
                points.stream().mapToDouble(GeoPoint::lat).average().orElse(0.0)
        );

        int n = points.size();
        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int i = 0; i < n; i++) {
            GeoPoint p = points.get(i);
            xs[i] = EARTH_RADIUS_METERS * Math.toRadians(p.lng()) * Math.cos(avgLatRad);
            ys[i] = EARTH_RADIUS_METERS * Math.toRadians(p.lat());
        }

        double areaM2 = 0.0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            areaM2 += xs[i] * ys[j] - xs[j] * ys[i];
        }
        areaM2 = Math.abs(areaM2) / 2.0;

        return areaM2 / 10000.0;
    }
}
