package com.startup.HighwayHelper.mongo.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Distance {

	private Location start;
	private Location end;
	private long distance;
	private long time; 
	
}
