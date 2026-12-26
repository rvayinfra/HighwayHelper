package com.startup.HighwayHelper.maps;

import java.util.List;

import com.google.maps.model.LatLng;
import com.startup.HighwayHelper.mongo.model.Location;

/**
 * Travel time to places along a route, without extra Google calls: the route's total
 * duration is shared out by distance along its polyline, and a place off the road adds
 * a detour at town speed.
 */
public final class RouteTimeUtils {

	private static final double EARTH_RADIUS = 6371000;

	/** Places farther than this from the route are not on the way. */
	public static final double MAX_OFF_ROUTE_METERS = 2000;

	/** Speed used for the detour from the route to a place off it (30 km/h). */
	public static final double DETOUR_METERS_PER_SECOND = 30_000 / 3600.0;

	private RouteTimeUtils() {
	}

	/**
	 * Seconds from the start of the route to the place, or null when the place is more
	 * than MAX_OFF_ROUTE_METERS from the route (or the route is empty).
	 */
	public static Long secondsToReach(List<LatLng> route, long routeSeconds, Location place) {
		if (route == null || route.isEmpty() || place == null) {
			return null;
		}
		double[] along = new double[route.size()];
		for (int i = 1; i < route.size(); i++) {
			along[i] = along[i - 1] + distanceMeters(route.get(i - 1).lat, route.get(i - 1).lng, route.get(i).lat,
					route.get(i).lng);
		}
		int nearest = 0;
		double nearestDistance = Double.MAX_VALUE;
		for (int i = 0; i < route.size(); i++) {
			double d = distanceMeters(place.getLatitude(), place.getLongitude(), route.get(i).lat, route.get(i).lng);
			if (d < nearestDistance) {
				nearestDistance = d;
				nearest = i;
			}
		}
		if (nearestDistance > MAX_OFF_ROUTE_METERS) {
			return null;
		}
		double total = along[route.size() - 1];
		double onRoute = total <= 0 ? 0 : routeSeconds * along[nearest] / total;
		return Math.round(onRoute + nearestDistance / DETOUR_METERS_PER_SECOND);
	}

	/** Haversine distance in meters. */
	public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
		double dLat = Math.toRadians(lat2 - lat1);
		double dLng = Math.toRadians(lng2 - lng1);
		double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1))
				* Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
		return EARTH_RADIUS * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
	}

	/** Google's "1234s" duration as seconds; 0 when missing. */
	public static long parseDurationSeconds(String duration) {
		if (duration == null || duration.isBlank()) {
			return 0;
		}
		String s = duration.trim();
		if (s.endsWith("s")) {
			s = s.substring(0, s.length() - 1);
		}
		try {
			return Math.round(Double.parseDouble(s));
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
