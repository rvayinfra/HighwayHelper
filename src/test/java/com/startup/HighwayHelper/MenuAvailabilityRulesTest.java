package com.startup.HighwayHelper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.mongodb.client.model.geojson.Point;
import com.mongodb.client.model.geojson.Position;
import com.startup.HighwayHelper.mongo.model.Address;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.MenuSessionUtils;
import com.startup.HighwayHelper.utils.MenuSessionUtils.TimingsCheck;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;

/** Plain unit tests (no Spring context or database) for the menu session rules. */
class MenuAvailabilityRulesTest {

	private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

	/** 26 Dec 2026 is a Saturday, 27 Dec a Sunday. */
	private static ZonedDateTime at(int day, int hour, int minute) {
		return LocalDateTime.of(2026, 12, day, hour, minute).atZone(OperatingHoursUtils.BUSINESS_ZONE);
	}

	private static SessionTiming timing(String key, String name, String open, String close, Boolean enabled) {
		return new SessionTiming(key, name, open, close, enabled, null);
	}

	private static List<SessionTiming> defaults() {
		return HighwayHelperConstants.DEFAULT_SESSION_TIMINGS;
	}

	// ---- Defaults: four sessions on, Late Night off; open only inside sessions ----

	@Test
	void defaultsAreOpenFromSixInTheMorningToMidnight() {
		BusinessDBObject b = business();
		assertEquals(5, MenuSessionUtils.effectiveTimings(b).size());
		assertFalse(MenuSessionUtils.isOpenAt(b, at(26, 5, 59)));
		assertTrue(MenuSessionUtils.isOpenAt(b, at(26, 6, 0)));
		assertEquals(List.of("EVENING_SNACKS"), MenuSessionUtils.activeSessions(b, at(26, 17, 0)));
		assertEquals(List.of("DINNER"), MenuSessionUtils.activeSessions(b, at(26, 23, 59)));
		// Late Night is off by default
		assertFalse(MenuSessionUtils.isOpenAt(b, at(27, 1, 0)));
	}

	@Test
	void turningLateNightOnOpensAfterMidnight() {
		BusinessDBObject b = business();
		TimingsCheck check = MenuSessionUtils.checkTimings(
				List.of(timing("LATE_NIGHT", null, "00:00", "04:00", true)), defaults());
		assertNull(check.error());
		b.setSessionTimings(check.timings());
		assertTrue(MenuSessionUtils.isOpenAt(b, at(27, 1, 0)));
		assertFalse(MenuSessionUtils.isOpenAt(b, at(27, 4, 30)));
	}

	@Test
	void temporarilyClosedWinsOverSessions() {
		BusinessDBObject b = business();
		b.setTemporarilyClosed(true);
		assertFalse(MenuSessionUtils.isOpenAt(b, at(26, 13, 0)));
	}

	@Test
	void oldRestaurantGetsNewFixedSessionsTurnedOff() {
		// Saved before Evening Snacks and Late Night existed, with dinner from 18:30
		BusinessDBObject b = business();
		b.setSessionTimings(List.of(new SessionTiming("BREAKFAST", null, "06:00", "11:00", null, null),
				new SessionTiming("LUNCH", null, "11:30", "16:00", null, null),
				new SessionTiming("DINNER", null, "18:30", "23:30", null, null)));
		List<SessionTiming> timings = MenuSessionUtils.effectiveTimings(b);
		assertEquals(5, timings.size());
		SessionTiming snacks = timings.stream().filter(t -> t.getSession().equals("EVENING_SNACKS")).findFirst()
				.orElseThrow();
		assertFalse(snacks.isOn());
		assertEquals("Lunch", timings.get(1).getName());
		assertFalse(MenuSessionUtils.isOpenAt(b, at(26, 17, 0)));
		assertTrue(MenuSessionUtils.isOpenAt(b, at(26, 19, 0)));
	}

	@Test
	void masterDataHasTheDefaultSessions() {
		List<java.util.Map<String, Object>> d = com.startup.HighwayHelper.utils.MasterDataConstants.getDefaultSessionTimings();
		assertEquals(5, d.size());
		assertEquals(java.util.Map.of("session", "BREAKFAST", "name", "Breakfast", "open", "06:00", "close", "11:00",
				"enabled", true, "custom", false), d.get(0));
		assertEquals(false, d.get(4).get("enabled"));
		assertEquals(List.of("session", "name", "open", "close", "enabled", "custom"), List.copyOf(d.get(0).keySet()));
	}

	// ---- Saving Menu Timings ----

	@Test
	void overlappingTurnedOnSessionsAreRejected() {
		assertNotNull(MenuSessionUtils.checkTimings(
				List.of(timing("LUNCH", null, "11:00", "17:00", true)), defaults()).error());
	}

	@Test
	void overnightOverlapIsRejected() {
		assertNotNull(MenuSessionUtils.checkTimings(List.of(timing("DINNER", null, "19:00", "02:00", true),
				timing("LATE_NIGHT", null, "01:00", "04:00", true)), defaults()).error());
	}

	@Test
	void turnedOffSessionMayOverlap() {
		assertNull(MenuSessionUtils.checkTimings(
				List.of(timing("EVENING_SNACKS", null, "15:00", "20:00", false)), defaults()).error());
	}

	@Test
	void fixedSessionsNotSentKeepTheirValues() {
		TimingsCheck check = MenuSessionUtils.checkTimings(
				List.of(timing("breakfast", null, "07:00", "11:00", true)), defaults());
		assertNull(check.error());
		assertEquals(5, check.timings().size());
		assertEquals("07:00", check.timings().get(0).getOpen());
		assertEquals("Breakfast", check.timings().get(0).getName());
		assertEquals("19:00", check.timings().get(3).getOpen());
	}

	@Test
	void customSessionGetsAKeyFromItsName() {
		TimingsCheck check = MenuSessionUtils.checkTimings(List.of(timing("DINNER", null, "19:00", "22:00", true),
				timing(null, "Midnight Biryani", "22:00", "00:00", true)), defaults());
		assertNull(check.error());
		SessionTiming custom = check.timings().stream().filter(t -> Boolean.TRUE.equals(t.getCustom())).findFirst()
				.orElseThrow();
		assertEquals("MIDNIGHT_BIRYANI", custom.getSession());
		assertEquals("Midnight Biryani", custom.getName());
	}

	@Test
	void customSessionNeedsAName() {
		assertNotNull(MenuSessionUtils.checkTimings(
				List.of(timing("SUNDAY_SPECIAL", null, "05:00", "06:00", true)), defaults()).error());
	}

	@Test
	void duplicateNamesAndAllDayAreRejected() {
		assertNotNull(MenuSessionUtils.checkTimings(
				List.of(timing(null, "Lunch", "04:00", "05:00", false)), defaults()).error());
		assertNotNull(MenuSessionUtils.checkTimings(
				List.of(timing("ALL_DAY", "All", "00:00", "23:00", true)), defaults()).error());
		assertNotNull(MenuSessionUtils.checkTimings(
				List.of(timing("LUNCH", null, "11:00", "11:00", true)), defaults()).error());
	}

	@Test
	void atLeastOneSessionMustBeOn() {
		List<SessionTiming> allOff = new ArrayList<>();
		for (SessionTiming t : defaults()) {
			allOff.add(timing(t.getSession(), null, t.getOpen(), t.getClose(), false));
		}
		assertNotNull(MenuSessionUtils.checkTimings(allOff, defaults()).error());
	}

	@Test
	void atMostTenSessions() {
		List<SessionTiming> many = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			many.add(timing(null, "Extra " + i, "04:0" + i, "04:5" + i, false));
		}
		assertNotNull(MenuSessionUtils.checkTimings(many, defaults()).error());
	}

	@Test
	void customSessionUsedByAnItemCannotBeDeleted() {
		MenuItem item = item(true, "MIDNIGHT_BIRYANI");
		assertNotNull(MenuSessionUtils.validateRemovedSessions(defaults(), List.of(item)));
		assertNull(MenuSessionUtils.validateRemovedSessions(defaults(), List.of(item(true, "LUNCH"))));
	}

	// ---- Weekly off ----

	@Test
	void weeklyOffDayIsClosed() {
		BusinessDBObject b = business();
		b.setWeeklyOff(List.of(DayOfWeek.SUNDAY));
		assertTrue(MenuSessionUtils.isOpenAt(b, at(26, 13, 0)));
		assertFalse(MenuSessionUtils.isOpenAt(b, at(27, 13, 0)));
	}

	@Test
	void lateNightAfterMidnightBelongsToThePreviousDay() {
		BusinessDBObject b = business();
		b.setSessionTimings(MenuSessionUtils
				.checkTimings(List.of(timing("LATE_NIGHT", null, "00:00", "04:00", true)), defaults()).timings());
		// Saturday off: Saturday night's Late Night (Sunday 01:00) is off too, Sunday lunch is open
		b.setWeeklyOff(List.of(DayOfWeek.SATURDAY));
		assertFalse(MenuSessionUtils.isOpenAt(b, at(27, 1, 0)));
		assertTrue(MenuSessionUtils.isOpenAt(b, at(27, 13, 0)));
		// Sunday off: Saturday night's Late Night still runs on Sunday morning
		b.setWeeklyOff(List.of(DayOfWeek.SUNDAY));
		assertTrue(MenuSessionUtils.isOpenAt(b, at(27, 1, 0)));
		assertFalse(MenuSessionUtils.isOpenAt(b, at(27, 13, 0)));
	}

	@Test
	void nextSessionSkipsWeeklyOff() {
		BusinessDBObject b = business();
		b.setWeeklyOff(List.of(DayOfWeek.SUNDAY));
		// Saturday 23:30, dinner running; Sunday is off, so Monday breakfast is next
		assertEquals("BREAKFAST", MenuSessionUtils.nextSession(b, at(26, 23, 30)).getSession());
		assertEquals(at(28, 6, 0).toInstant(), MenuSessionUtils.nextSessionStart(b, at(26, 23, 30)).toInstant());
		// Saturday 10:00, breakfast running: lunch at 11:00
		assertEquals(at(26, 11, 0).toInstant(), MenuSessionUtils.nextSessionStart(b, at(26, 10, 0)).toInstant());
	}

	@Test
	void weeklyOffValidation() {
		assertNull(MenuSessionUtils.validateWeeklyOff(List.of(DayOfWeek.MONDAY)));
		assertNull(MenuSessionUtils.validateWeeklyOff(List.of()));
		assertNotNull(MenuSessionUtils.validateWeeklyOff(List.of(DayOfWeek.MONDAY, DayOfWeek.MONDAY)));
		assertNotNull(MenuSessionUtils.validateWeeklyOff(Arrays.asList(DayOfWeek.values())));
	}

	// ---- Menu item sessions ----

	@Test
	void itemSessionsAreNormalised() {
		assertEquals(List.of("LUNCH", "DINNER"),
				MenuSessionUtils.normaliseAvailability(List.of(" lunch", "DINNER", "Lunch")));
		assertEquals(List.of("ALL_DAY"), MenuSessionUtils.normaliseAvailability(List.of("LUNCH", "all_day")));
		assertNull(MenuSessionUtils.normaliseAvailability(List.of(" ")));
	}

	@Test
	void itemSessionMustExistAndBeOn() {
		BusinessDBObject b = business();
		assertNull(MenuSessionUtils.validateItemSessions(b, List.of("LUNCH", "EVENING_SNACKS"), null));
		assertNull(MenuSessionUtils.validateItemSessions(b, List.of("ALL_DAY"), null));
		assertNotNull(MenuSessionUtils.validateItemSessions(b, List.of("BRUNCH"), null));
		// Late Night is off by default: refused for a new item, kept on an item that already had it
		assertNotNull(MenuSessionUtils.validateItemSessions(b, List.of("LATE_NIGHT"), null));
		assertNull(MenuSessionUtils.validateItemSessions(b, List.of("LATE_NIGHT"), List.of("LATE_NIGHT")));
	}

	@Test
	void itemInCustomSessionIsServedDuringIt() {
		BusinessDBObject b = business();
		b.setSessionTimings(MenuSessionUtils.checkTimings(List.of(timing("DINNER", null, "19:00", "22:00", true),
				timing(null, "Midnight Biryani", "22:00", "00:00", true)), defaults()).timings());
		MenuItem biryani = item(true, "MIDNIGHT_BIRYANI");
		assertNull(MenuSessionUtils.validateItemSessions(b, List.of("MIDNIGHT_BIRYANI"), null));
		assertTrue(MenuSessionUtils.isItemAvailableAt(b, biryani, at(26, 23, 0)));
		assertFalse(MenuSessionUtils.isItemAvailableAt(b, biryani, at(26, 20, 0)));
	}

	// ---- Customer list needs at least one orderable item ----

	@Test
	void businessWithoutMenuItemsIsNotServable() {
		assertFalse(dto(business()).isHasAvailableMenuItems());
	}

	@Test
	void businessWithOnlyUnavailableItemsIsNotServable() {
		BusinessDBObject b = business();
		b.setMenuItems(List.of(item(false, "ALL_DAY")));
		assertFalse(dto(b).isHasAvailableMenuItems());
	}

	@Test
	void businessWithAllDayItemIsServable() {
		BusinessDBObject b = business();
		b.setMenuItems(List.of(item(false, "ALL_DAY"), item(true, "ALL_DAY")));
		assertTrue(dto(b).isHasAvailableMenuItems());
	}

	@Test
	void sessionItemCountsOnlyDuringItsSession() {
		LocalTime now = ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE).toLocalTime();

		BusinessDBObject running = business();
		running.setSessionTimings(List.of(new SessionTiming(MealSession.LUNCH,
				now.minusHours(1).format(HH_MM), now.plusHours(1).format(HH_MM), true)));
		running.setMenuItems(List.of(item(true, "LUNCH")));
		assertTrue(dto(running).isHasAvailableMenuItems());

		BusinessDBObject notRunning = business();
		notRunning.setSessionTimings(List.of(new SessionTiming(MealSession.LUNCH,
				now.plusHours(2).format(HH_MM), now.plusHours(3).format(HH_MM), true)));
		notRunning.setMenuItems(List.of(item(true, "LUNCH")));
		assertFalse(dto(notRunning).isHasAvailableMenuItems());
	}

	private static com.startup.HighwayHelper.dto.BusinessDTO dto(BusinessDBObject b) {
		return new BusinessDomainService().transformToBusinessDTO(b);
	}

	private static BusinessDBObject business() {
		BusinessDBObject b = new BusinessDBObject();
		b.setId("b1");
		Address address = new Address();
		address.setPoint(new Point(new Position(Arrays.asList(78.0, 17.0))));
		b.setAddress(address);
		return b;
	}

	private static MenuItem item(boolean available, String session) {
		MenuItem item = new MenuItem();
		item.setId("b1_1");
		item.setName("Item");
		item.setCategory("Main");
		item.setIsAvailable(available);
		item.setSessionAvailability(List.of(session));
		return item;
	}
}
