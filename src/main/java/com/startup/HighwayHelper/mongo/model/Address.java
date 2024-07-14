package com.startup.HighwayHelper.mongo.model;

import org.springframework.data.annotation.Transient;

import com.mongodb.client.model.geojson.Point;

import lombok.Data;

@Data
public class Address {

	private String line1;
	
	private String line2;
	
	private String landmark;
	
	private Point point;
	
	@Transient
	private Location location;
	
	private String pincode;
	
	private String district;
	
	private String state;
	
	private String country;
	
}
