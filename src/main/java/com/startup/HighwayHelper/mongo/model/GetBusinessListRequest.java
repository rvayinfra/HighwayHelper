package com.startup.HighwayHelper.mongo.model;

import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.Data;

@Data
@JsonRootName("GetBusinessListRequest")
public class GetBusinessListRequest{

	private Location origin;
	
	private Location destination;
	
	private List<Location> boundaries;

	// Optional ISO-8601 date-time with offset, e.g. "2026-12-23T19:30:00+05:30".
	// Operating hours, temporary close and menu availability are checked at this time;
	// when missing, the server's current time is used.
	private OffsetDateTime currentTime;
}
