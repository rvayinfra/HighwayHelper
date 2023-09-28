package com.startup.HighwayHelper.mongo.model;

import lombok.Data;

@Data
public class Address {

	private String line1;
	
	private String line2;
	
	private String landmark;
	
	private Location location;
	
	private String pincode;
	
	private String district;
	
	private String state;
	
	private String country;
	
}
