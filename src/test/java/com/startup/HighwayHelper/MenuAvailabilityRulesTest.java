package com.startup.HighwayHelper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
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
import com.startup.HighwayHelper.mongo.model.TimeSlot;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.MenuSessionUtils;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;

/** Plain unit tests (no Spring context or database) for the menu/session rules. */
class MenuAvailabilityRulesTest {

	private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

	// ---- Sessions must not overlap ----

	@Test
	void overlappingSessionsAreRejected() {
		assertNotNull(MenuSessionUtils.validateTimings(List.of(
				new SessionTiming(MealSession.LUNCH, "17:00", "23:45"),
				new SessionTiming(MealSession.DINNER, "18:00", "23:59"))));
	}

	@Test
	void overnightSessionOverlapIsRejected() {
		assertNotNull(MenuSessionUtils.validateTimings(List.of(
				new SessionTiming(MealSession.DINNER, "20:00", "02:00"),
				new SessionTiming(MealSession.BREAKFAST, "01:00", "06:00"))));
	}

	@Test
	void backToBackSessionsAreAccepted() {
		assertNull(MenuSessionUtils.validateTimings(List.of(
				new SessionTiming(MealSession.BREAKFAST, "06:00", "11:00"),
				new SessionTiming(MealSession.LUNCH, "11:00", "16:00"),
				new SessionTiming(MealSession.DINNER, "18:30", "23:30"))));
	}

	// ---- Sessions must be inside operating hours ----

	@Test
	void sessionInsideOperatingHoursIsAccepted() {
		assertNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				List.of(new SessionTiming(MealSession.LUNCH, "12:00", "15:00")),
				List.of(new TimeSlot("10:00", "22:00"))));
	}

	@Test
	void sessionEndingAfterClosingIsRejected() {
		assertNotNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				List.of(new SessionTiming(MealSession.DINNER, "19:00", "23:30")),
				List.of(new TimeSlot("10:00", "22:00"))));
	}

	@Test
	void sessionStartingBeforeOpeningIsRejected() {
		assertNotNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				List.of(new SessionTiming(MealSession.BREAKFAST, "06:00", "11:00")),
				List.of(new TimeSlot("08:00", "22:00"))));
	}

	@Test
	void sessionInBreakBetweenSlotsIsRejected() {
		assertNotNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				List.of(new SessionTiming(MealSession.LUNCH, "13:00", "16:00")),
				List.of(new TimeSlot("08:00", "14:00"), new TimeSlot("17:00", "23:00"))));
	}

	@Test
	void sessionCoveredByAdjacentSlotsIsAccepted() {
		assertNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				List.of(new SessionTiming(MealSession.LUNCH, "12:00", "16:00")),
				List.of(new TimeSlot("08:00", "14:00"), new TimeSlot("14:00", "23:00"))));
	}

	@Test
	void overnightSessionInsideOvernightHoursIsAccepted() {
		assertNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				List.of(new SessionTiming(MealSession.DINNER, "20:00", "01:00")),
				List.of(new TimeSlot("17:00", "02:00"))));
	}

	@Test
	void overnightSessionPastClosingIsRejected() {
		assertNotNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				List.of(new SessionTiming(MealSession.DINNER, "20:00", "03:00")),
				List.of(new TimeSlot("17:00", "02:00"))));
	}

	@Test
	void defaultSessionsFitFullDayHours() {
		assertNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				HighwayHelperConstants.DEFAULT_SESSION_TIMINGS, List.of(new TimeSlot("06:00", "23:30"))));
	}

	@Test
	void defaultSessionsOutsideShorterHoursAreRejected() {
		// Default breakfast starts 06:00 and dinner ends 23:30
		assertNotNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				HighwayHelperConstants.DEFAULT_SESSION_TIMINGS, List.of(new TimeSlot("08:00", "22:00"))));
	}

	@Test
	void noOperatingHoursMeansAlwaysOpen() {
		assertNull(MenuSessionUtils.validateTimingsWithinOperatingHours(
				List.of(new SessionTiming(MealSession.DINNER, "20:00", "03:00")), List.of()));
	}

	// ---- Customer list needs at least one orderable item ----

	@Test
	void businessWithoutMenuItemsIsNotServable() {
		assertFalse(dto(business()).isHasAvailableMenuItems());
	}

	@Test
	void businessWithOnlyUnavailableItemsIsNotServable() {
		BusinessDBObject b = business();
		b.setMenuItems(List.of(item(false, MealSession.ALL_DAY)));
		assertFalse(dto(b).isHasAvailableMenuItems());
	}

	@Test
	void businessWithAllDayItemIsServable() {
		BusinessDBObject b = business();
		b.setMenuItems(List.of(item(false, MealSession.ALL_DAY), item(true, MealSession.ALL_DAY)));
		assertTrue(dto(b).isHasAvailableMenuItems());
	}

	@Test
	void sessionItemCountsOnlyDuringItsSession() {
		LocalTime now = ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE).toLocalTime();

		BusinessDBObject running = business();
		running.setSessionTimings(List.of(new SessionTiming(MealSession.LUNCH,
				now.minusHours(1).format(HH_MM), now.plusHours(1).format(HH_MM))));
		running.setMenuItems(List.of(item(true, MealSession.LUNCH)));
		assertTrue(dto(running).isHasAvailableMenuItems());

		BusinessDBObject notRunning = business();
		notRunning.setSessionTimings(List.of(new SessionTiming(MealSession.LUNCH,
				now.plusHours(2).format(HH_MM), now.plusHours(3).format(HH_MM))));
		notRunning.setMenuItems(List.of(item(true, MealSession.LUNCH)));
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

	private static MenuItem item(boolean available, MealSession session) {
		MenuItem item = new MenuItem();
		item.setId("b1_1");
		item.setName("Item");
		item.setCategory("Main");
		item.setIsAvailable(available);
		item.setSessionAvailability(List.of(session));
		return item;
	}
}
