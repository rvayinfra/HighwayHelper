package com.startup.HighwayHelper.utils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.CategorySetting;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
import com.startup.HighwayHelper.mongo.model.TimeSlot;

/**
 * Menu session logic. A restaurant has the five fixed sessions (each can be turned off)
 * and any custom sessions it adds. It is open only while an enabled session runs, on a
 * day that is not a weekly off day, and not temporarily closed. Each menu item lists the
 * sessions it is served in, or ALL_DAY ("24 Hours") for whenever the restaurant is open.
 */
public final class MenuSessionUtils {

	private static final int MINUTES_PER_DAY = 24 * 60;

	/**
	 * A session that starts after midnight and before this minute (05:00) belongs to the
	 * previous day: Saturday's Late Night 00:00-04:00 runs on Sunday morning, and is off
	 * only when Saturday is a weekly off day.
	 */
	public static final int DAY_START_MINUTE = 5 * 60;

	public static final int MAX_SESSIONS = 10;

	private MenuSessionUtils() {
	}

	// ---------------------------------------------------------------- timings in use

	/**
	 * The restaurant's sessions as the apps should see them: the defaults when none are
	 * saved; otherwise the saved ones (enabled null = on, missing names filled in) plus
	 * any fixed session not saved yet, added turned off so it cannot clash with saved
	 * times (restaurants set up before Evening Snacks and Late Night existed). Sorted by
	 * start time, with the day starting at 05:00.
	 */
	public static List<SessionTiming> effectiveTimings(BusinessDBObject business) {
		if (CollectionUtils.isEmpty(business.getSessionTimings())) {
			return HighwayHelperConstants.DEFAULT_SESSION_TIMINGS;
		}
		Map<String, SessionTiming> byKey = new LinkedHashMap<>();
		for (SessionTiming saved : business.getSessionTimings()) {
			if (saved == null || saved.getSession() == null || saved.getOpen() == null || saved.getClose() == null) {
				continue;
			}
			MealSession fixed = MealSession.fixed(saved.getSession());
			String name = StringUtils.hasText(saved.getName()) ? saved.getName()
					: fixed != null ? fixed.getDisplayName() : saved.getSession();
			byKey.putIfAbsent(saved.getSession(), new SessionTiming(saved.getSession(), name, saved.getOpen(),
					saved.getClose(), saved.isOn(), fixed == null));
		}
		for (SessionTiming def : HighwayHelperConstants.DEFAULT_SESSION_TIMINGS) {
			byKey.computeIfAbsent(def.getSession(), k -> new SessionTiming(def.getSession(), def.getName(),
					def.getOpen(), def.getClose(), Boolean.FALSE, Boolean.FALSE));
		}
		return sortByStart(new ArrayList<>(byKey.values()));
	}

	public static List<SessionTiming> enabledTimings(BusinessDBObject business) {
		return effectiveTimings(business).stream().filter(SessionTiming::isOn).toList();
	}

	private static List<SessionTiming> sortByStart(List<SessionTiming> timings) {
		timings.sort(Comparator.comparingInt(
				t -> Math.floorMod(OperatingHoursUtils.toMinutes(t.getOpen()) - DAY_START_MINUTE, MINUTES_PER_DAY)));
		return timings;
	}

	public static List<DayOfWeek> weeklyOff(BusinessDBObject business) {
		return business.getWeeklyOff() == null ? List.of() : business.getWeeklyOff();
	}

	// ---------------------------------------------------------------- open / active

	/**
	 * The day the session counts for if it is running at the time, otherwise null. An
	 * overnight session (close before open) that is past midnight started yesterday; a
	 * session starting before 05:00 belongs to the day before its start.
	 */
	static LocalDate runningSessionDay(SessionTiming timing, ZonedDateTime time) {
		ZonedDateTime local = time.withZoneSameInstant(OperatingHoursUtils.BUSINESS_ZONE);
		int minute = local.getHour() * 60 + local.getMinute();
		if (!OperatingHoursUtils.isWithin(timing.getOpen(), timing.getClose(), minute)) {
			return null;
		}
		int open = OperatingHoursUtils.toMinutes(timing.getOpen());
		LocalDate startDay = minute >= open ? local.toLocalDate() : local.toLocalDate().minusDays(1);
		return open < DAY_START_MINUTE ? startDay.minusDays(1) : startDay;
	}

	/** Keys of the enabled sessions running at the time on a day that is not a weekly off. */
	public static List<String> activeSessions(BusinessDBObject business, ZonedDateTime time) {
		List<DayOfWeek> off = weeklyOff(business);
		List<String> active = new ArrayList<>();
		for (SessionTiming t : enabledTimings(business)) {
			LocalDate day = runningSessionDay(t, time);
			if (day != null && !off.contains(day.getDayOfWeek())) {
				active.add(t.getSession());
			}
		}
		return active;
	}

	/** Open = not temporarily closed and an enabled session is running (not on a weekly off day). */
	public static boolean isOpenAt(BusinessDBObject business, ZonedDateTime time) {
		if (OperatingHoursUtils.isTemporarilyClosedAt(business.getTemporarilyClosed(), business.getReopenAt(), time)) {
			return false;
		}
		return !activeSessions(business, time).isEmpty();
	}

	/** Start of the next enabled session that is not running now, skipping weekly off days; null if none. */
	public static ZonedDateTime nextSessionStart(BusinessDBObject business, ZonedDateTime time) {
		SessionStart next = findNextSession(business, time);
		return next == null ? null : next.start;
	}

	public static SessionTiming nextSession(BusinessDBObject business, ZonedDateTime time) {
		SessionStart next = findNextSession(business, time);
		return next == null ? null : next.timing;
	}

	private record SessionStart(SessionTiming timing, ZonedDateTime start) {
	}

	private static SessionStart findNextSession(BusinessDBObject business, ZonedDateTime time) {
		ZonedDateTime local = time.withZoneSameInstant(OperatingHoursUtils.BUSINESS_ZONE);
		List<DayOfWeek> off = weeklyOff(business);
		List<String> active = activeSessions(business, time);
		SessionStart best = null;
		for (SessionTiming t : enabledTimings(business)) {
			if (active.contains(t.getSession())) {
				continue;
			}
			int open = OperatingHoursUtils.toMinutes(t.getOpen());
			for (int d = 0; d <= 8; d++) {
				LocalDate date = local.toLocalDate().plusDays(d);
				ZonedDateTime start = date.atStartOfDay(OperatingHoursUtils.BUSINESS_ZONE).plusMinutes(open);
				LocalDate sessionDay = open < DAY_START_MINUTE ? date.minusDays(1) : date;
				if (start.isAfter(local) && !off.contains(sessionDay.getDayOfWeek())) {
					if (best == null || start.isBefore(best.start)) {
						best = new SessionStart(t, start);
					}
					break;
				}
			}
		}
		return best;
	}

	// ---------------------------------------------------------------- item availability

	/**
	 * True if a customer can see / order the item given the running sessions: not marked
	 * unavailable and ALL_DAY, without sessions (old items), or in a running session.
	 */
	public static boolean isItemAvailable(MenuItem item, List<String> activeSessions) {
		if (Boolean.FALSE.equals(item.getIsAvailable())) {
			return false;
		}
		List<String> sessions = item.getSessionAvailability();
		if (CollectionUtils.isEmpty(sessions) || sessions.contains(MealSession.ALL_DAY.name())) {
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
	 * whether the restaurant is open (check isOpenAt for that):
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
		return isOpenAt(business, time) && !CollectionUtils.isEmpty(business.getMenuItems())
				&& business.getMenuItems().stream().anyMatch(item -> isItemAvailableAt(business, item, time));
	}

	// ---------------------------------------------------------------- ordering ahead

	/**
	 * Customers order before they reach the restaurant, so items must still be served
	 * when they arrive and for bufferMinutes after (the kitchen needs time to serve).
	 * Returns the last minute of that window, or the arrival itself for no buffer.
	 */
	private static ZonedDateTime serveWindowEnd(ZonedDateTime arrival, int bufferMinutes) {
		return bufferMinutes <= 0 ? arrival : arrival.plusMinutes(bufferMinutes - 1L);
	}

	/** Open at the arrival and still open bufferMinutes later (e.g. arrive by 22:45 for a 23:00 close). */
	public static boolean isOpenOnArrival(BusinessDBObject business, ZonedDateTime arrival, int bufferMinutes) {
		return isOpenAt(business, arrival) && isOpenAt(business, serveWindowEnd(arrival, bufferMinutes));
	}

	/** The item can be ordered at the arrival and is still served bufferMinutes later. */
	public static boolean isItemServableOnArrival(BusinessDBObject business, MenuItem item, ZonedDateTime arrival,
			int bufferMinutes) {
		return isItemAvailableAt(business, item, arrival)
				&& isItemAvailableAt(business, item, serveWindowEnd(arrival, bufferMinutes));
	}

	/** Open on arrival (with the buffer) and at least one item can be served then. */
	public static boolean canServeOnArrival(BusinessDBObject business, ZonedDateTime arrival, int bufferMinutes) {
		return isOpenOnArrival(business, arrival, bufferMinutes) && !CollectionUtils.isEmpty(business.getMenuItems())
				&& business.getMenuItems().stream()
						.anyMatch(item -> isItemServableOnArrival(business, item, arrival, bufferMinutes));
	}

	/**
	 * When the restaurant closes, if it is open at the time: the end of the running
	 * sessions, followed through sessions that start right as one ends (Lunch 11-16 then
	 * Evening Snacks 16-19 is open until 19:00). Null when closed at the time.
	 */
	public static ZonedDateTime openUntil(BusinessDBObject business, ZonedDateTime time) {
		if (!isOpenAt(business, time)) {
			return null;
		}
		ZonedDateTime t = time.withZoneSameInstant(OperatingHoursUtils.BUSINESS_ZONE);
		ZonedDateTime end = t;
		for (int guard = 0; guard < 2 * MAX_SESSIONS && isOpenAt(business, end); guard++) {
			ZonedDateTime current = end;
			ZonedDateTime next = null;
			for (SessionTiming s : enabledTimings(business)) {
				if (runningSessionDay(s, current) == null) {
					continue;
				}
				int minute = current.getHour() * 60 + current.getMinute();
				int close = OperatingHoursUtils.toMinutes(s.getClose());
				// Closes later today, or (overnight session, or close at 00:00) tomorrow
				ZonedDateTime sessionEnd = current.toLocalDate().atStartOfDay(OperatingHoursUtils.BUSINESS_ZONE)
						.plusMinutes(close);
				if (close <= minute) {
					sessionEnd = sessionEnd.plusDays(1);
				}
				if (next == null || sessionEnd.isAfter(next)) {
					next = sessionEnd;
				}
			}
			if (next == null || !next.isAfter(current)) {
				break;
			}
			end = next;
		}
		return end;
	}

	/**
	 * Normalises a menu item's session keys: trims, upper-cases, removes duplicates and
	 * blanks and, if ALL_DAY is present, keeps only ALL_DAY. Null when nothing usable.
	 */
	public static List<String> normaliseAvailability(List<String> sessions) {
		if (CollectionUtils.isEmpty(sessions)) {
			return null;
		}
		Set<String> unique = new LinkedHashSet<>();
		sessions.stream().filter(StringUtils::hasText).map(s -> s.trim().toUpperCase(Locale.ROOT))
				.forEach(unique::add);
		if (unique.isEmpty()) {
			return null;
		}
		if (unique.contains(MealSession.ALL_DAY.name())) {
			return new ArrayList<>(List.of(MealSession.ALL_DAY.name()));
		}
		return new ArrayList<>(unique);
	}

	/**
	 * Returns an error message if a menu item's sessions (already normalised) are not
	 * usable, otherwise null: every session must exist, and must be turned on unless the
	 * item already had it (so editing an item does not fail because a session was
	 * turned off later).
	 */
	public static String validateItemSessions(BusinessDBObject business, List<String> sessions,
			List<String> currentSessions) {
		if (CollectionUtils.isEmpty(sessions) || sessions.contains(MealSession.ALL_DAY.name())) {
			return null;
		}
		List<SessionTiming> timings = effectiveTimings(business);
		for (String key : sessions) {
			SessionTiming timing = timings.stream().filter(t -> t.getSession().equals(key)).findFirst().orElse(null);
			if (timing == null) {
				return "Session " + key + " does not exist. Use ALL_DAY or one of "
						+ timings.stream().map(SessionTiming::getSession).toList();
			}
			if (!timing.isOn() && (currentSessions == null || !currentSessions.contains(key))) {
				return "Session " + timing.getName() + " is turned off. Turn it on in Menu Timings first.";
			}
		}
		return null;
	}

	// ---------------------------------------------------------------- saving timings

	/** Result of checking a Menu Timings save: the timings to store, or an error. */
	public record TimingsCheck(List<SessionTiming> timings, String error) {
		static TimingsCheck error(String message) {
			return new TimingsCheck(null, message);
		}
	}

	/**
	 * Checks the sessions sent from Menu Timings against the current ones and returns
	 * what to save. Fixed sessions not sent keep their current values; custom sessions
	 * not sent are removed. A new custom session needs only a name: its key is made from
	 * it. Rules: open and close differ, names and keys unique, at most 10 sessions, at
	 * least one turned on, and the turned-on sessions do not overlap.
	 */
	public static TimingsCheck checkTimings(List<SessionTiming> requested, List<SessionTiming> current) {
		if (CollectionUtils.isEmpty(requested)) {
			return TimingsCheck.error("At least one session timing is required");
		}
		Map<String, SessionTiming> result = new LinkedHashMap<>();
		Set<String> names = new HashSet<>();
		for (SessionTiming t : requested) {
			if (t == null || t.getOpen() == null || t.getClose() == null) {
				return TimingsCheck.error("open and close time are required for every session");
			}
			boolean isNew = !StringUtils.hasText(t.getSession());
			String key = isNew ? customKey(t.getName()) : t.getSession().trim().toUpperCase(Locale.ROOT);
			if (key == null) {
				return TimingsCheck.error("Send session (for an existing session) or name (for a new custom session)");
			}
			// A new custom session must not take over an existing one, e.g. one named "Lunch"
			if (isNew && (MealSession.isFixedSession(key) || find(current, key) != null)) {
				return TimingsCheck.error("A session named " + t.getName().trim()
						+ " already exists. Send its session key to change it, or pick another name.");
			}
			if (MealSession.ALL_DAY.name().equals(key)) {
				return TimingsCheck.error("ALL_DAY does not need a timing, use it only on menu items");
			}
			MealSession fixed = MealSession.fixed(key);
			String name = StringUtils.hasText(t.getName()) ? t.getName().trim() : null;
			if (name == null) {
				SessionTiming existing = find(current, key);
				name = fixed != null ? fixed.getDisplayName() : existing != null ? existing.getName() : null;
			}
			if (name == null) {
				return TimingsCheck.error("name is required for the new custom session " + key);
			}
			if (result.containsKey(key)) {
				return TimingsCheck.error("Session " + name + " is given more than once");
			}
			if (!names.add(name.toLowerCase(Locale.ROOT))) {
				return TimingsCheck.error("Two sessions are named " + name + "; session names should be unique");
			}
			if (t.getOpen().equals(t.getClose())) {
				return TimingsCheck.error("open and close time should not be same for " + name);
			}
			result.put(key, new SessionTiming(key, name, t.getOpen(), t.getClose(), t.isOn(), fixed == null));
		}
		// Fixed sessions not sent keep their current values
		for (SessionTiming c : current) {
			if (MealSession.isFixedSession(c.getSession()) && !result.containsKey(c.getSession())) {
				if (!names.add(c.getName().toLowerCase(Locale.ROOT))) {
					return TimingsCheck.error("The name " + c.getName() + " is already used by a fixed session");
				}
				result.put(c.getSession(), c);
			}
		}
		List<SessionTiming> timings = sortByStart(new ArrayList<>(result.values()));
		if (timings.size() > MAX_SESSIONS) {
			return TimingsCheck.error("A restaurant can have at most " + MAX_SESSIONS + " sessions");
		}
		List<SessionTiming> on = timings.stream().filter(SessionTiming::isOn).toList();
		if (on.isEmpty()) {
			return TimingsCheck.error("At least one session should be turned on");
		}
		// Turned-on sessions must not run at the same time, otherwise two menus are active at once
		for (int i = 0; i < on.size(); i++) {
			for (int j = i + 1; j < on.size(); j++) {
				SessionTiming a = on.get(i);
				SessionTiming b = on.get(j);
				if (OperatingHoursUtils.overlaps(a.getOpen(), a.getClose(), b.getOpen(), b.getClose())) {
					return TimingsCheck.error("Session timings should not overlap: " + a.getName() + " "
							+ a.getOpen() + "-" + a.getClose() + " and " + b.getName() + " " + b.getOpen() + "-"
							+ b.getClose());
				}
			}
		}
		return new TimingsCheck(timings, null);
	}

	/** Key for a new custom session from its name, e.g. "Midnight Biryani" -> MIDNIGHT_BIRYANI. */
	static String customKey(String name) {
		if (!StringUtils.hasText(name)) {
			return null;
		}
		String key = name.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
		return key.isEmpty() ? null : key;
	}

	private static SessionTiming find(List<SessionTiming> timings, String key) {
		return timings == null ? null
				: timings.stream().filter(t -> key.equals(t.getSession())).findFirst().orElse(null);
	}

	/** Returns an error if the weekly off days are invalid (repeated, or all seven), otherwise null. */
	public static String validateWeeklyOff(List<DayOfWeek> days) {
		if (days == null) {
			return null;
		}
		if (days.stream().anyMatch(java.util.Objects::isNull)) {
			return "weeklyOff should contain day names such as MONDAY";
		}
		Set<DayOfWeek> unique = days.isEmpty() ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(days);
		if (unique.size() != days.size()) {
			return "A weekly off day is given more than once";
		}
		if (unique.size() == 7) {
			return "A restaurant cannot be off on all seven days";
		}
		return null;
	}

	/**
	 * Returns an error if removing sessions leaves menu items without them, otherwise
	 * null. A custom session in use cannot be deleted; turn it off instead.
	 */
	public static String validateRemovedSessions(List<SessionTiming> newTimings, List<MenuItem> items) {
		if (CollectionUtils.isEmpty(items)) {
			return null;
		}
		Set<String> keys = new HashSet<>();
		newTimings.forEach(t -> keys.add(t.getSession()));
		for (MenuItem item : items) {
			if (item.getSessionAvailability() == null) {
				continue;
			}
			for (String key : item.getSessionAvailability()) {
				if (!MealSession.ALL_DAY.name().equals(key) && !keys.contains(key)) {
					return "Session " + key + " is used by menu item " + item.getName()
							+ ". Turn the session off instead, or remove it from its items first.";
				}
			}
		}
		return null;
	}

	// ---------------------------------------------------------------- category hours

	/** The turned-on sessions as daily slots, for checks such as category hours. */
	public static List<TimeSlot> openSlots(List<SessionTiming> timings) {
		return timings.stream().filter(SessionTiming::isOn).map(t -> new TimeSlot(t.getOpen(), t.getClose()))
				.toList();
	}

	/**
	 * Returns an error message if a category's override hours are invalid (overlapping,
	 * open = close) or run outside the restaurant's turned-on sessions, otherwise null.
	 */
	public static String validateCategoryHours(String category, List<TimeSlot> hours, List<SessionTiming> timings) {
		if (CollectionUtils.isEmpty(hours)) {
			return null;
		}
		String slotError = OperatingHoursUtils.validateSlots(hours);
		if (slotError != null) {
			return "Category " + category + " hours are invalid: " + slotError;
		}
		List<TimeSlot> open = openSlots(timings);
		for (TimeSlot slot : hours) {
			if (!isRangeWithin(slot.getOpen(), slot.getClose(), open)) {
				return "Category " + category + " hours " + slot.getOpen() + "-" + slot.getClose()
						+ " should be within the restaurant's menu sessions " + describe(open);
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
}
