package com.startup.HighwayHelper.response;

import java.util.List;

import com.startup.HighwayHelper.mongo.model.SessionTiming;

import lombok.Data;

@Data
public class MenuItemList {
	List<Category> categories;

	// Whether the restaurant is open at the time used (now, or the customer's currentTime)
	Boolean isOpenNow;

	// Session keys running at the time used (India time), e.g. [LUNCH]
	List<String> activeSessions;

	// The next session to start (skips sessions turned off and weekly off days), null if none
	SessionTiming nextSession;

	// When nextSession starts
	java.util.Date nextSessionStartsAt;

	// Ordering ahead (customer menu with the customer's location): when they arrive,
	// the drive time, whether the restaurant is open then, the sessions running then,
	// and the latest time to order. The items listed are the ones served on arrival.
	java.util.Date estimatedArrivalTime;

	Long travelMinutes;

	Boolean isOpenAtArrival;

	List<String> sessionsAtArrival;

	java.util.Date orderBy;

	// Menu sessions and weekly off days, so the app can show them
	List<SessionTiming> sessionTimings;

	List<java.time.DayOfWeek> weeklyOff;
}
