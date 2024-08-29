package com.startup.HighwayHelper.mongo.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.Data;

@Data
@JsonRootName("GetBusinessListRequest")
public class GetBusinessListRequest{

	private Location origin;
	
	private Location destination;
	
	private List<Location> boundaries;
}
