package com.startup.HighwayHelper.mongo.model;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class Location {
	private double latitude;
	private double longitude;
}
