package com.startup.HighwayHelper.maps;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.google.maps.DirectionsApi;
import com.google.maps.GeoApiContext;
import com.google.maps.errors.ApiException;
import com.google.maps.model.DirectionsResult;
import com.google.maps.model.DirectionsRoute;
import com.google.maps.model.EncodedPolyline;
import com.google.maps.model.LatLng;
import com.google.maps.model.TravelMode;
import com.startup.HighwayHelper.mongo.model.Location;


@Service
public class GDMService {

	private static final double EARTH_RADIUS = 6371e3; // in meters
	@Autowired
	GeoApiContext geoAPIContext;
	
	

	public List<LatLng> getRoutePoints(Location origin, Location destination) throws ApiException, InterruptedException, IOException {
		LatLng originLatLng=new LatLng(origin.getLatitude(), origin.getLongitude());
		LatLng destLatLng=new LatLng(destination.getLatitude(), destination.getLongitude());
		DirectionsResult result = DirectionsApi.newRequest(geoAPIContext)
	            .origin(originLatLng)
	            .destination(destLatLng)
	            .mode(TravelMode.DRIVING)
	            .await();

	        // Process the result
	        System.out.println("Distance: " + result.routes[0].legs[0].distance);
	        System.out.println("Duration: " + result.routes[0].legs[0].duration);
	        System.out.println("Overview Polyline: " + result.routes[0].overviewPolyline.getEncodedPath());

	        List<LatLng> routePoints = new ArrayList<>();
	        for (DirectionsRoute route : result.routes) {
	            for (int i = 0; i < route.legs.length; i++) {
	                for (int j = 0; j < route.legs[i].steps.length; j++) {
	                    EncodedPolyline polyline = route.legs[i].steps[j].polyline;
	                    if (polyline != null) {
	                        routePoints.addAll(polyline.decodePath());
	                    }
	                }
	            }
	        }
	        return routePoints;
    }

	public List<Location> getNearbyLocations(List<Location> locations, Location origin, Location destination) throws ApiException, InterruptedException, IOException {
		
		List<LatLng> routePoints = getRoutePoints(origin, destination);
        List<Location> nearbyLocations = new ArrayList<>();

        for (Location location : locations) {
            for (LatLng routePoint : routePoints) {
                double distance = calculateDistance(location, routePoint);
                if (distance <= 2000) { // 100 meters
                    nearbyLocations.add(location);
                    break; // Found a near point, no need to check further
                }
            }
        }
        return nearbyLocations;
    }
	
	private double calculateDistance(Location loc1, LatLng loc2) {
        double lat1 = Math.toRadians(loc1.getLatitude());
        double lat2 = Math.toRadians(loc2.lat);
        double deltaLat = lat2 - lat1;
        double deltaLng = Math.toRadians(loc2.lng - loc1.getLongitude());

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2) +
                   Math.cos(lat1) * Math.cos(lat2) *
                   Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS * c; // Distance in meters
    }
}
