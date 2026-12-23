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
import com.startup.HighwayHelper.mongo.model.CategorySetting;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
import com.startup.HighwayHelper.mongo.model.TimeSlot;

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

	/** The settings of the item's category (name compared ignoring case), or null. */
	public static CategorySetting categorySetting(BusinessDBObject business, String category) {
		if (category == null || CollectionUtils.isEmpty(business.getCategorySettings())) {
			return null;
		}
		return business.getCategorySettings().stream()
				.filter(s -> s != null && category.equalsIgnoreCase(s.getName())).findFirst().orElse(null);
	}

	/**
	 * The one rule for "can a customer see / order this item at this time", ignoring
	 * whether the restaurant is open (check OperatingHoursUtils.isOpenAt for that):
	 * <ol>
	 * <li>the item is not marked unavailable,</li>
	 * <li>its category is not disabled,</li>
	 * <li>if the category overrides the hours: the time is in one of those slots,
	 * otherwise the item is ALL_DAY or one of its sessions is running.</li>
	 * </ol>
	 */
	public static boolean isItemAvailableAt(BusinessDBObject business, MenuItem item, ZonedDateTime time) {
		if (Boolean.FALSE.equals(item.getIsAvailable())) {
			return false;
		}
		CategorySetting setting = categorySetting(business, item.getCategory());
		if (setting != null && Boolean.FALSE.equals(setting.getEnabled())) {
			return false;
		}
		if (setting != null && !CollectionUtils.isEmpty(setting.getAvailableHours())) {
			int minute = OperatingHoursUtils.minuteOfDay(time);
			return setting.getAvailableHours().stream()
					.anyMatch(slot -> OperatingHoursUtils.isWithin(slot.getOpen(), slot.getClose(), minute));
		}
		return isItemAvailable(item, activeSessions(business, time));
	}

	/** True if the restaurant is open at the time and at least one item can be ordered then. */
	public static boolean canServeAt(BusinessDBObject business, ZonedDateTime time) {
		return OperatingHoursUtils.isOpenAt(business, time) && !CollectionUtils.isEmpty(business.getMenuItems())
				&& business.getMenuItems().stream().anyMatch(item -> isItemAvailableAt(business, item, time));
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

	/**
	 * Returns an error message if any session runs outside the operating hours,
	 * otherwise null. Every minute of a session must fall in an operating slot
	 * (adjacent slots such as 10:00-14:00 and 14:00-18:00 may cover it together).
	 * No operating hours means always open, so nothing to check.
	 */
	public static String validateTimingsWithinOperatingHours(List<SessionTiming> timings, List<TimeSlot> slots) {
		if (CollectionUtils.isEmpty(timings) || CollectionUtils.isEmpty(slots)) {
			return null;
		}
		for (SessionTiming t : timings) {
			if (!isRangeWithin(t.getOpen(), t.getClose(), slots)) {
				return "Session " + t.getSession() + " " + t.getOpen() + "-" + t.getClose()
						+ " should be within the restaurant operating hours " + describe(slots);
			}
		}
		return null;
	}

	/**
	 * Returns an error message if a category's override hours are invalid (overlapping,
	 * open = close) or run outside the operating hours, otherwise null.
	 */
	public static String validateCategoryHours(String category, List<TimeSlot> hours, List<TimeSlot> operatingHours) {
		if (CollectionUtils.isEmpty(hours)) {
			return null;
		}
		String slotError = OperatingHoursUtils.validateSlots(hours);
		if (slotError != null) {
			return "Category " + category + " hours are invalid: " + slotError;
		}
		if (CollectionUtils.isEmpty(operatingHours)) {
			return null;
		}
		for (TimeSlot slot : hours) {
			if (!isRangeWithin(slot.getOpen(), slot.getClose(), operatingHours)) {
				return "Category " + category + " hours " + slot.getOpen() + "-" + slot.getClose()
						+ " should be within the restaurant operating hours " + describe(operatingHours);
			}
		}
		return null;
	}

	/** True if every minute of the daily range [open, close) falls in one of the slots. */
	private static boolean isRangeWithin(String openHHmm, String closeHHmm, List<TimeSlot> slots) {
		int open = OperatingHoursUtils.toMinutes(openHHmm);
		int duration = Math.floorMod(OperatingHoursUtils.toMinutes(closeHHmm) - open, MINUTES_PER_DAY);
		for (int i = 0; i < duration; i++) {
			int minute = (open + i) % MINUTES_PER_DAY;
			if (slots.stream().noneMatch(slot -> OperatingHoursUtils.isWithin(slot.getOpen(), slot.getClose(), minute))) {
				return false;
			}
		}
		return true;
	}

	private static String describe(List<TimeSlot> slots) {
		return slots.stream().map(s -> s.getOpen() + "-" + s.getClose()).toList().toString();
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
		// Sessions must not run at the same time, otherwise two menus are active at once
		for (int i = 0; i < timings.size(); i++) {
			for (int j = i + 1; j < timings.size(); j++) {
				SessionTiming a = timings.get(i);
				SessionTiming b = timings.get(j);
				if (OperatingHoursUtils.overlaps(a.getOpen(), a.getClose(), b.getOpen(), b.getClose())) {
					return "Session timings should not overlap: " + a.getSession() + " " + a.getOpen() + "-"
							+ a.getClose() + " and " + b.getSession() + " " + b.getOpen() + "-" + b.getClose();
				}
			}
		}
		return null;
	}
}
