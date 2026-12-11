package com.itq.itqinsidencias.util;

import android.location.Location;

public class CampusGeoUtils {

    // Coordenadas exactas del Tecnológico Nacional de México Campus Querétaro (ITQ Centro)
    public static final double ITQ_CAMPUS_LAT = 20.594;
    public static final double ITQ_CAMPUS_LNG = -100.405;
    
    // Radio en metros para delimitar el perímetro del campus TecNM / ITQ (200 metros)
    public static final double DEFAULT_RADIUS_METERS = 200.0;

    /**
     * Calcula la distancia en metros entre dos puntos geográficos.
     */
    public static float getDistanceInMeters(double lat1, double lng1, double lat2, double lng2) {
        float[] results = new float[1];
        Location.distanceBetween(lat1, lng1, lat2, lng2, results);
        return results[0];
    }

    /**
     * Valida si unas coordenadas están dentro del perímetro especificado del campus ITQ.
     */
    public static boolean isWithinCampus(double lat, double lng, double campusLat, double campusLng, double radiusMeters) {
        float distance = getDistanceInMeters(lat, lng, campusLat, campusLng);
        return distance <= radiusMeters;
    }

    /**
     * Valida si unas coordenadas están dentro del campus ITQ utilizando la ubicación y radio por defecto (200m).
     */
    public static boolean isWithinCampus(double lat, double lng) {
        return isWithinCampus(lat, lng, ITQ_CAMPUS_LAT, ITQ_CAMPUS_LNG, DEFAULT_RADIUS_METERS);
    }

    /**
     * Valida si un objeto Location está dentro del campus ITQ.
     */
    public static boolean isWithinCampus(Location location) {
        if (location == null) return false;
        return isWithinCampus(location.getLatitude(), location.getLongitude());
    }
}
