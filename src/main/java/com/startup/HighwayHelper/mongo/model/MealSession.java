package com.startup.HighwayHelper.mongo.model;

/**
 * The fixed meal sessions every restaurant has (each can be turned off), with their
 * display names. Restaurants can add their own custom sessions too; those are stored
 * only as SessionTiming entries with their own key. ALL_DAY is used only on menu items
 * ("24 Hours") and means the item is served whenever the restaurant is open.
 */
public enum MealSession {
	BREAKFAST("Breakfast"),
	LUNCH("Lunch"),
	EVENING_SNACKS("Evening Snacks"),
	DINNER("Dinner"),
	LATE_NIGHT("Late Night"),
	ALL_DAY("24 Hours");

	private final String displayName;

	MealSession(String displayName) {
		this.displayName = displayName;
	}

	public String getDisplayName() {
		return displayName;
	}

	/** True for the five fixed sessions (not ALL_DAY, not a custom key). */
	public static boolean isFixedSession(String key) {
		return fixed(key) != null;
	}

	/** The fixed session with this key, or null (ALL_DAY and custom keys give null). */
	public static MealSession fixed(String key) {
		for (MealSession s : values()) {
			if (s != ALL_DAY && s.name().equals(key)) {
				return s;
			}
		}
		return null;
	}
}
