package com.startup.HighwayHelper.mongo.model;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Restaurant level settings of a menu category, applied to every item whose category
 * matches the name (case ignored). Only affects what customers see and can order;
 * the restaurant app always gets the full menu.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategorySetting {

	private String name;

	// false hides every item of the category from customers; null or true = enabled
	private Boolean enabled;

	// When set, replaces the items' own session availability: the items are served only
	// in these daily HH:mm slots (which must be inside the operating hours)
	private List<TimeSlot> availableHours;
}
