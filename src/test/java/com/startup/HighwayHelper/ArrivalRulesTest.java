package com.startup.HighwayHelper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.maps.model.LatLng;
import com.mongodb.client.model.geojson.Point;
import com.mongodb.client.model.geojson.Position;
import com.startup.HighwayHelper.dto.BusinessDTO;
import com.startup.HighwayHelper.maps.RouteTimeUtils;
import com.startup.HighwayHelper.mongo.model.Address;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.Location;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.response.MenuItemList;
import com.startup.HighwayHelper.utils.MenuSessionUtils;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;

/** Ordering ahead: everything is judged when the customer reaches the restaurant. */
class ArrivalRulesTest {

	private final BusinessDomainService service = new BusinessDomainService();

	private static ZonedDateTime at(int hour, int minute) {
		return LocalDateTime.of(2026, 12, 26, hour, minute).atZone(OperatingHoursUtils.BUSINESS_ZONE);
	}

	/** Lunch 12-16 and Evening Snacks 16-19 back to back, Dinner 19:00-23:00. */
	private static BusinessDBObject restaurant() {
		BusinessDBObject b = new BusinessDBObject();
		b.setId("b1");
		Address address = new Address();
		address.setPoint(new Point(new Position(Arrays.asList(79.6236, 17.1405))));
		b.setAddress(address);
		b.setSessionTimings(List.of(new SessionTiming(MealSession.BREAKFAST, "06:00", "11:00", false),
				new SessionTiming(MealSession.LUNCH, "12:00", "16:00", true),
				new SessionTiming(MealSession.EVENING_SNACKS, "16:00", "19:00", true),
				new SessionTiming(MealSession.DINNER, "19:00", "23:00", true)));
		b.setMenuItems(new ArrayList<>(List.of(item("b1_1", "LUNCH"), item("b1_2", "DINNER"), item("b1_3", "ALL_DAY"))));
		b.setApprovalStatus("APPROVED");
		b.setSecondLevelApprovalStatus("APPROVED");
		return b;
	}

	private static MenuItem item(String id, String session) {
		MenuItem item = new MenuItem();
		item.setId(id);
		item.setName(id);
		item.setCategory("Main");
		item.setIsAvailable(true);
		item.setSessionAvailability(List.of(session));
		return item;
	}

	// ---- Open on arrival, with 15 minutes to serve ----

	@Test
	void arrivalMustBeAtLeast15MinutesBeforeClosing() {
		BusinessDBObject b = restaurant();
		assertTrue(MenuSessionUtils.isOpenOnArrival(b, at(22, 45), 15));
		assertFalse(MenuSessionUtils.isOpenOnArrival(b, at(22, 46), 15));
		assertFalse(MenuSessionUtils.isOpenOnArrival(b, at(23, 30), 15));
	}

	@Test
	void itemMustBeServedFor15MinutesAfterArrival() {
		BusinessDBObject b = restaurant();
		MenuItem lunchItem = b.getMenuItems().get(0);
		assertTrue(MenuSessionUtils.isItemServableOnArrival(b, lunchItem, at(15, 45), 15));
		// Lunch ends at 16:00 even though the restaurant stays open for Evening Snacks
		assertFalse(MenuSessionUtils.isItemServableOnArrival(b, lunchItem, at(15, 50), 15));
		assertTrue(MenuSessionUtils.isItemServableOnArrival(b, b.getMenuItems().get(2), at(15, 50), 15));
	}

	@Test
	void openUntilFollowsBackToBackSessions() {
		BusinessDBObject b = restaurant();
		assertEquals(at(23, 0).toInstant(), MenuSessionUtils.openUntil(b, at(13, 0)).toInstant());
		assertNull(MenuSessionUtils.openUntil(b, at(23, 30)));
	}

	@Test
	void openUntilPastMidnight() {
		BusinessDBObject b = new BusinessDBObject();
		// Defaults: Dinner 19:00-00:00
		assertEquals(at(0, 0).plusDays(1).toInstant(), MenuSessionUtils.openUntil(b, at(22, 0)).toInstant());
	}

	// ---- The example: Dinner ends 23:00, the customer is 45 minutes away ----

	@Test
	void orderAt2245From45MinutesAwayIsNotOffered() {
		BusinessDTO dto = service.transformForArrival(restaurant(), at(22, 45), 45 * 60L);
		assertTrue(dto.getIsOpenNow());
		assertFalse(dto.getIsOpenAtArrival());
		assertFalse(dto.isServableOnArrival());
		assertEquals(at(23, 30).toInstant(), dto.getEstimatedArrivalTime().toInstant());
		assertEquals(45L, dto.getTravelMinutes());
	}

	@Test
	void orderByLeavesTimeToDriveAndServe() {
		BusinessDTO dto = service.transformForArrival(restaurant(), at(21, 30), 45 * 60L);
		assertTrue(dto.isServableOnArrival());
		// 23:00 close - 15 minutes to serve - 45 minutes drive
		assertEquals(at(22, 0).toInstant(), dto.getOrderBy().toInstant());
	}

	@Test
	void closedNowIsNotOfferedEvenIfOpenOnArrival() {
		// 11:30, Lunch starts 12:00: nobody is there to accept the order yet
		BusinessDTO dto = service.transformForArrival(restaurant(), at(11, 30), 40 * 60L);
		assertFalse(dto.getIsOpenNow());
		assertTrue(dto.getIsOpenAtArrival());
		assertFalse(dto.isServableOnArrival());
	}

	@Test
	void restaurantsMoreThanTwoHoursAwayAreNotOffered() {
		assertTrue(service.transformForArrival(restaurant(), at(13, 0), 120 * 60L).isServableOnArrival());
		assertFalse(service.transformForArrival(restaurant(), at(13, 0), 121 * 60L).isServableOnArrival());
	}

	@Test
	void menuListsItemsServedOnArrival() {
		// 15:30 now, 30 minutes away: arrives 16:00, Evening Snacks; lunch item gone, all-day item stays
		MenuItemList menu = service.buildCustomerMenuForArrival(restaurant(), at(15, 30), 30 * 60L);
		List<String> ids = menu.getCategories().stream().flatMap(c -> c.getItemList().stream()).map(MenuItem::getId)
				.toList();
		assertEquals(List.of("b1_3"), ids);
		assertEquals(List.of("LUNCH"), menu.getActiveSessions());
		assertEquals(List.of("EVENING_SNACKS"), menu.getSessionsAtArrival());
	}

	@Test
	void menuIsEmptyWhenClosedOnArrival() {
		MenuItemList menu = service.buildCustomerMenuForArrival(restaurant(), at(22, 45), 45 * 60L);
		assertTrue(menu.getIsOpenNow());
		assertFalse(menu.getIsOpenAtArrival());
		assertTrue(menu.getCategories().isEmpty());
		assertNull(menu.getOrderBy());
	}

	// ---- Drive time along the route ----

	/** A straight route north from 17.0, 79.0, about 11 km. */
	private static List<LatLng> route() {
		List<LatLng> points = new ArrayList<>();
		for (int i = 0; i <= 10; i++) {
			points.add(new LatLng(17.0 + i * 0.01, 79.0));
		}
		return points;
	}

	@Test
	void driveTimeIsSharedOutByDistance() {
		// Route takes 1000 s; a place on the route half way takes about 500 s
		assertEquals(500L, RouteTimeUtils.secondsToReach(route(), 1000, new Location(17.05, 79.0)));
		assertEquals(0L, RouteTimeUtils.secondsToReach(route(), 1000, new Location(17.0, 79.0)));
	}

	@Test
	void placeOffTheRoadAddsADetour() {
		// About 1 km east of the half-way point: 500 s + about 1 km at 30 km/h (about 120 s)
		long seconds = RouteTimeUtils.secondsToReach(route(), 1000, new Location(17.05, 79.0095));
		assertTrue(seconds > 600 && seconds < 640, "got " + seconds);
		// More than 2 km away: not on the way
		assertNull(RouteTimeUtils.secondsToReach(route(), 1000, new Location(17.05, 79.03)));
	}

	@Test
	void googleDurationIsParsed() {
		assertEquals(3725L, RouteTimeUtils.parseDurationSeconds("3725s"));
		assertEquals(0L, RouteTimeUtils.parseDurationSeconds(null));
		assertEquals(0L, RouteTimeUtils.parseDurationSeconds("abc"));
	}
}
