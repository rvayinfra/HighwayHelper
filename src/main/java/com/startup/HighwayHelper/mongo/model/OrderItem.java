package com.startup.HighwayHelper.mongo.model;

import lombok.Data;

@Data
public class OrderItem {

	//Corresponds to menuItem id in the restraunt collection 
	private String id;
	
	private String name;
	
	private int quantity;

	private double pricePerItem;
	
	private double price;
	
	private boolean ishalfPlate;
}
