package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.TimeSlot;

import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Category {
	private String name;
	private List<MenuItem> itemList;

	// Restaurant menu only: false when the category is hidden from customers
	private Boolean enabled;

	// Set when the category overrides its items' availability hours
	private List<TimeSlot> availableHours;
}
