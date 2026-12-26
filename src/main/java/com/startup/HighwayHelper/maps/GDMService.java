package com.startup.HighwayHelper.maps;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.google.maps.model.LatLng;

import com.startup.HighwayHelper.mongo.model.Location;

@Service
public class GDMService {

    private static final double EARTH_RADIUS = 6371000;

    private static final String ROUTES_API_URL =
            "https://routes.googleapis.com/directions/v2:computeRoutes";

    @Value("${google.maps.api.key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    private final ObjectMapper objectMapper = new ObjectMapper();

    /** A driving route: its points and Google's total duration in seconds. */
    public record RouteInfo(List<LatLng> points, long durationSeconds) {
    }

    /**
     * Get route points using Google Routes API (New)
     */
    public List<LatLng> getRoutePoints(
            Location origin,
            Location destination) throws Exception {
        return computeRoute(origin, destination).points();
    }

    /** Driving time in seconds from one place to another (one Routes API call). */
    public long travelSeconds(Location from, Location to) throws Exception {
        return computeRoute(from, to).durationSeconds();
    }

    /**
     * Places within 2 KM of the route, each with the seconds needed to reach it from the
     * origin (no extra Google calls: the route's duration is shared out by distance).
     */
    public Map<Location, Long> getNearbyLocationsWithTimes(
            List<Location> locations,
            Location origin,
            Location destination) throws Exception {
        RouteInfo route = computeRoute(origin, destination);
        Map<Location, Long> result = new java.util.LinkedHashMap<>();
        for (Location location : locations) {
            Long seconds = RouteTimeUtils.secondsToReach(route.points(), route.durationSeconds(), location);
            if (seconds != null) {
                result.put(location, seconds);
            }
        }
        return result;
    }

    private RouteInfo computeRoute(
            Location origin,
            Location destination) throws Exception {

        List<LatLng> routePoints = new ArrayList<>();

        // Request JSON
        Map<String, Object> requestBody = new HashMap<>();

        Map<String, Object> originMap = new HashMap<>();
        Map<String, Object> originLocation = new HashMap<>();
        Map<String, Object> originLatLng = new HashMap<>();

        originLatLng.put("latitude", origin.getLatitude());
        originLatLng.put("longitude", origin.getLongitude());

        originLocation.put("latLng", originLatLng);
        originMap.put("location", originLocation);

        Map<String, Object> destinationMap = new HashMap<>();
        Map<String, Object> destinationLocation = new HashMap<>();
        Map<String, Object> destinationLatLng = new HashMap<>();

        destinationLatLng.put("latitude", destination.getLatitude());
        destinationLatLng.put("longitude", destination.getLongitude());

        destinationLocation.put("latLng", destinationLatLng);
        destinationMap.put("location", destinationLocation);

        requestBody.put("origin", originMap);
        requestBody.put("destination", destinationMap);
        requestBody.put("travelMode", "DRIVE");
        requestBody.put("polylineEncoding", "ENCODED_POLYLINE");
        requestBody.put("polylineQuality", "OVERVIEW");

        // Headers
        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(MediaType.APPLICATION_JSON);

        headers.set("X-Goog-Api-Key", apiKey);

        headers.set(
                "X-Goog-FieldMask",
                "routes.distanceMeters,routes.duration," +
                "routes.polyline.encodedPolyline"
        );

        HttpEntity<Map<String, Object>> entity =
                new HttpEntity<>(requestBody, headers);

        // Call Google Routes API
        ResponseEntity<String> response =
                restTemplate.exchange(
                        ROUTES_API_URL,
                        HttpMethod.POST,
                        entity,
                        String.class
                );

        JsonNode root =
                objectMapper.readTree(response.getBody());

        JsonNode routes = root.path("routes");

        if (!routes.isArray() || routes.isEmpty()) {
            return new RouteInfo(routePoints, 0);
        }

        JsonNode route = routes.get(0);

        String encodedPolyline =
                route.path("polyline")
                     .path("encodedPolyline")
                     .asText();

        // Decode route polyline
        routePoints.addAll(decodePolyline(encodedPolyline));

        return new RouteInfo(routePoints, RouteTimeUtils.parseDurationSeconds(route.path("duration").asText()));
    }

    /**
     * Find locations within 2 KM of the route
     */
    public List<Location> getNearbyLocations(
            List<Location> locations,
            Location origin,
            Location destination) throws Exception {

        List<LatLng> routePoints =
                getRoutePoints(origin, destination);

        List<Location> nearbyLocations = new ArrayList<>();

        for (Location location : locations) {

            for (LatLng routePoint : routePoints) {

                double distance =
                        calculateDistance(location, routePoint);

                if (distance <= 2000) {

                    nearbyLocations.add(location);

                    break;
                }
            }
        }

        return nearbyLocations;
    }

    /**
     * Calculate distance using Haversine formula
     */
    private double calculateDistance(
            Location loc1,
            LatLng loc2) {

        double lat1 = Math.toRadians(loc1.getLatitude());

        double lat2 = Math.toRadians(loc2.lat);

        double deltaLat = lat2 - lat1;

        double deltaLng = Math.toRadians(
                loc2.lng - loc1.getLongitude()
        );

        double a =
                Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                +
                Math.cos(lat1) * Math.cos(lat2)
                *
                Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return EARTH_RADIUS * c;
    }

    /**
     * Decode Google encoded polyline
     */
    private List<LatLng> decodePolyline(String encoded) {

        List<LatLng> points = new ArrayList<>();

        int index = 0;
        int lat = 0;
        int lng = 0;

        while (index < encoded.length()) {

            int b;
            int shift = 0;
            int result = 0;

            do {
                b = encoded.charAt(index++) - 63;

                result |= (b & 0x1f) << shift;

                shift += 5;

            } while (b >= 0x20);

            int deltaLat =
                    ((result & 1) != 0)
                            ? ~(result >> 1)
                            : (result >> 1);

            lat += deltaLat;

            shift = 0;
            result = 0;

            do {
                b = encoded.charAt(index++) - 63;

                result |= (b & 0x1f) << shift;

                shift += 5;

            } while (b >= 0x20);

            int deltaLng =
                    ((result & 1) != 0)
                            ? ~(result >> 1)
                            : (result >> 1);

            lng += deltaLng;

            points.add(
                    new LatLng(lat / 1E5, lng / 1E5)
            );
        }

        return points;
    }
}
