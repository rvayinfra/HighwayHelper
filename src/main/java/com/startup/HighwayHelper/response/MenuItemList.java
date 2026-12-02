package com.startup.HighwayHelper.response;

import java.util.List;

import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.SessionTiming;

import lombok.Data;

@Data
public class MenuItemList {
	List<Category> categories;

	// Sessions running right now (India time), e.g. [LUNCH]
	List<MealSession> activeSessions;

	// The next session to start, null if none
	SessionTiming nextSession;

	// Business level session timings, so the app can show them
	List<SessionTiming> sessionTimings;
}
