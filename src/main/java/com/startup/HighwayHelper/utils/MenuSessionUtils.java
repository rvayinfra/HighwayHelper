package com.startup.HighwayHelper.utils;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.util.CollectionUtils;

import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.SessionTiming;

/**
 * Session (Breakfast/Lunch/Dinner) logic. Timings live on the business, each menu
 * item lists the sessions it is served in (sessionAvailability).
 */
public final class MenuSessionUtils {

	private static final int MINUTES_PER_DAY = 24 * 60;

	private MenuSessionUtils() {
	}

	/** Business timings, or the defaults when the business has not set any. */
	public static List<SessionTiming> effectiveTimings(BusinessDBObject business) {
		return CollectionUtils.isEmpty(business.getSessionTimings()) ? HighwayHelperConstants.DEFAULT_SESSION_TIMINGS
				: business.getSessionTimings();
	}

	/** Sessions whose timing contains the given time (sessions may overlap). */
	public static List<MealSession> activeSessions(BusinessDBObject business, ZonedDateTime now) {
		int minute = OperatingHoursUtils.minuteOfDay(now);
		return effectiveTimings(business).stream()
				.filter(t -> OperatingHoursUtils.isWithin(t.getOpen(), t.getClose(), minute))
				.map(SessionTiming::getSession).toList();
	}

	/** The next session to start after the given time that is not already running. */
	public static SessionTiming nextSession(BusinessDBObject business, ZonedDateTime now) {
		int minute = OperatingHoursUtils.minuteOfDay(now);
		List<MealSession> active = activeSessions(business, now);
		Optional<SessionTiming> next = effectiveTimings(business).stream()
				.filter(t -> !active.contains(t.getSession()))
				.min(Comparator.comparingInt(t -> Math.floorMod(OperatingHoursUtils.toMinutes(t.getOpen()) - minute,
						MINUTES_PER_DAY)));
		return next.orElse(null);
	}

	/**
	 * True if a customer can see / order the item now: not marked unavailable and
	 * ALL_DAY, without sessions (old items), or in one of the active sessions.
	 */
	public static boolean isItemAvailable(MenuItem item, List<MealSession> activeSessions) {
		if (Boolean.FALSE.equals(item.getIsAvailable())) {
			return false;
		}
		List<MealSession> sessions = item.getSessionAvailability();
		if (CollectionUtils.isEmpty(sessions) || sessions.contains(MealSession.ALL_DAY)) {
			return true;
		}
		return sessions.stream().anyMatch(activeSessions::contains);
	}

	/**
	 * Normalises a menu item's sessions: removes duplicates/nulls and, if ALL_DAY is
	 * present, keeps only ALL_DAY. Returns null when nothing usable was supplied.
	 */
	public static List<MealSession> normaliseAvailability(List<MealSession> sessions) {
		if (CollectionUtils.isEmpty(sessions)) {
			return null;
		}
		Set<MealSession> unique = new LinkedHashSet<>();
		sessions.stream().filter(s -> s != null).forEach(unique::add);
		if (unique.isEmpty()) {
			return null;
		}
		if (unique.contains(MealSession.ALL_DAY)) {
			return new ArrayList<>(List.of(MealSession.ALL_DAY));
		}
		return new ArrayList<>(unique);
	}

	/** Returns an error message if the business session timings are invalid, otherwise null. */
	public static String validateTimings(List<SessionTiming> timings) {
		if (CollectionUtils.isEmpty(timings)) {
			return "At least one session timing is required";
		}
		Set<MealSession> seen = EnumSet.noneOf(MealSession.class);
		for (SessionTiming t : timings) {
			if (t == null || t.getSession() == null || t.getOpen() == null || t.getClose() == null) {
				return "session, open and close time are required for every session timing";
			}
			if (t.getSession() == MealSession.ALL_DAY) {
				return "ALL_DAY does not need a timing, use it only on menu items";
			}
			if (!seen.add(t.getSession())) {
				return "Session " + t.getSession() + " is given more than once";
			}
			if (t.getOpen().equals(t.getClose())) {
				return "open and close time should not be same for " + t.getSession();
			}
		}
		return null;
	}
}
