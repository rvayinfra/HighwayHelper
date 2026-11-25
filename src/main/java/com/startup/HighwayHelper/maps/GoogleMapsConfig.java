package com.startup.HighwayHelper.maps;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.google.api.gax.core.NoCredentialsProvider;
import com.google.api.gax.rpc.FixedHeaderProvider;
import com.google.maps.GeoApiContext;
import com.google.maps.routing.v2.RoutesClient;
import com.google.maps.routing.v2.RoutesSettings;

import jakarta.annotation.PostConstruct;

@Configuration
public class GoogleMapsConfig {

	@Value("${google.maps.api.key}")
	private String apiKey;
	
	
//	@Bean
//	public GeoApiContext geoAPIContext() {
//		
//		return new GeoApiContext.Builder().apiKey(apiKey).build();
//	}
	
	private RoutesClient routesClient;

	@PostConstruct
	public void init() throws Exception {

	    Map<String, String> headers = new HashMap<>();

	    // Google Maps API key
	    headers.put("X-Goog-Api-Key", apiKey);

	    // Required response fields
	    headers.put(
	        "X-Goog-FieldMask",
	        "routes.distanceMeters," +
	        "routes.duration," +
	        "routes.polyline.encodedPolyline"
	    );

	    RoutesSettings settings = RoutesSettings.newBuilder()
	            .setHeaderProvider(
	                FixedHeaderProvider.create(headers)
	            )
	            .setCredentialsProvider(
	                NoCredentialsProvider.create()
	            )
	            .build();

	    routesClient = RoutesClient.create(settings);
	}
}
