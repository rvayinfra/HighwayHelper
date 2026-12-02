package com.startup.HighwayHelper.mongo.model;

import java.util.List;

import lombok.Data;

@Data
public class MenuItem {
	
	private String id;
	private String name;
    private String description;
    private String ingredients;
    private MenuType menutype;  // veg or non-veg
    private String category;
	private String quantity;
	private Boolean isHalfPlateEnabled;
	private String halfPlateQuantity;
	private String halfPlateDescription;
	private double halfPlatePrice;
    private double price;
    private Boolean isAvailable;  // to make unavailable when item completed or not available
    private List<MealSession> sessionAvailability;  // sessions in which the item is served, ALL_DAY for always
    private List<Document> Images;


public enum MenuType {
    VEG,
    NON_VEG
}
}