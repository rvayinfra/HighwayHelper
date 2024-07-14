package com.startup.HighwayHelper.mongo.model;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.Data;

@Data
@JsonRootName("Polygon")
public class Polygon {

	private List<Location> locations;
}
