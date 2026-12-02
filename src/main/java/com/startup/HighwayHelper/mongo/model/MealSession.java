package com.startup.HighwayHelper.mongo.model;

/**
 * Meal sessions of a business. Timings of BREAKFAST, LUNCH and DINNER are defined
 * at business level (sessionTimings). ALL_DAY is only used on menu items and means
 * the item is served whenever the business is open.
 */
public enum MealSession {
	BREAKFAST,
	LUNCH,
	DINNER,
	ALL_DAY
}
