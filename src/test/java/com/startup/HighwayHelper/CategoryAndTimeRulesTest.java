package com.startup.HighwayHelper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.client.model.geojson.Point;
import com.mongodb.client.model.geojson.Position;
import com.startup.HighwayHelper.mongo.model.Address;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.CategorySetting;
import com.startup.HighwayHelper.mongo.model.GetBusinessListRequest;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
import com.startup.HighwayHelper.mongo.model.TimeSlot;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.response.Category;
import com.startup.HighwayHelper.response.MenuItemList;
import com.startup.HighwayHelper.utils.MenuSessionUtils;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;

/** Plain unit tests (no Spring context or database) with fixed times. */
class CategoryAndTimeRulesTest {

	private final BusinessDomainService service = new BusinessDomainService();

	/** A restaurant open 08:00-23:00 through its sessions: lunch 12:00-15:00 and dinner 19:00-23:00. */
	private static BusinessDBObject restaurant() {
		BusinessDBObject b = new BusinessDBObject();
		b.setId("b1");
		Address address = new Address();
		address.setPoint(new Point(new Position(Arrays.asList(78.0, 17.0))));
		b.setAddress(address);
		b.setSessionTimings(List.of(new SessionTiming(MealSession.BREAKFAST, "08:00", "12:00", true),
				new SessionTiming(MealSession.LUNCH, "12:00", "15:00", true),
				new SessionTiming(MealSession.EVENING_SNACKS, "15:00", "19:00", true),
				new SessionTiming(MealSession.DINNER, "19:00", "23:00", true)));
		b.setMenuItems(new ArrayList<>(List.of(
				item("b1_1", "Biryani", MealSession.LUNCH),
				item("b1_2", "Biryani", MealSession.DINNER),
				item("b1_3", "Drinks", MealSession.ALL_DAY))));
		return b;
	}

	private static MenuItem item(String id, String category, MealSession session) {
		MenuItem item = new MenuItem();
		item.setId(id);
		item.setName(id);
		item.setCategory(category);
		item.setIsAvailable(true);
		item.setSessionAvailability(List.of(session.name()));
		return item;
	}

	private static ZonedDateTime at(int hour, int minute) {
		return LocalDateTime.of(2026, 12, 23, hour, minute).atZone(OperatingHoursUtils.BUSINESS_ZONE);
	}

	private static List<String> customerItemIds(MenuItemList menu) {
		return menu.getCategories().stream().flatMap(c -> c.getItemList().stream()).map(MenuItem::getId).toList();
	}

	// ---- Item sessions without category settings ----

	@Test
	void itemSessionsDecideWithoutCategorySettings() {
		BusinessDBObject b = restaurant();
		assertEquals(List.of("b1_1", "b1_3"), customerItemIds(service.buildCustomerMenu(b, at(13, 0))));
		assertEquals(List.of("b1_3"), customerItemIds(service.buildCustomerMenu(b, at(16, 0))));
		assertEquals(List.of("b1_2", "b1_3"), customerItemIds(service.buildCustomerMenu(b, at(20, 0))));
	}

	// ---- Disabled category ----

	@Test
	void disabledCategoryIsHiddenFromCustomers() {
		BusinessDBObject b = restaurant();
		b.setCategorySettings(List.of(new CategorySetting("biryani", false, null)));
		assertEquals(List.of("b1_3"), customerItemIds(service.buildCustomerMenu(b, at(13, 0))));
		assertFalse(MenuSessionUtils.isItemAvailableAt(b, b.getMenuItems().get(0), at(13, 0)));
	}

	@Test
	void restaurantMenuStillShowsDisabledCategory() {
		BusinessDBObject b = restaurant();
		b.setCategorySettings(List.of(new CategorySetting("Biryani", false, null)));
		MenuItemList menu = service.buildRestaurantMenu(b, at(13, 0));
		Category biryani = menu.getCategories().stream().filter(c -> c.getName().equals("Biryani")).findFirst()
				.orElseThrow();
		assertEquals(2, biryani.getItemList().size());
		assertEquals(Boolean.FALSE, biryani.getEnabled());
	}

	@Test
	void restaurantWithOnlyDisabledCategoriesIsNotServed() {
		BusinessDBObject b = restaurant();
		b.setCategorySettings(List.of(new CategorySetting("Biryani", false, null),
				new CategorySetting("Drinks", false, null)));
		assertFalse(MenuSessionUtils.canServeAt(b, at(13, 0)));
		assertFalse(service.transformToBusinessDTO(b, at(13, 0)).isHasAvailableMenuItems());
	}

	// ---- Category hours override ----

	@Test
	void categoryHoursOverrideItemSessions() {
		BusinessDBObject b = restaurant();
		// Biryani only 17:00-18:00, whatever the items' own sessions say
		b.setCategorySettings(List.of(new CategorySetting("Biryani", true, List.of(new TimeSlot("17:00", "18:00")))));
		assertEquals(List.of("b1_3"), customerItemIds(service.buildCustomerMenu(b, at(13, 0))));
		assertEquals(List.of("b1_1", "b1_2", "b1_3"), customerItemIds(service.buildCustomerMenu(b, at(17, 30))));
	}

	@Test
	void categoryHoursAlsoLimitAllDayItems() {
		BusinessDBObject b = restaurant();
		b.setCategorySettings(List.of(new CategorySetting("Drinks", true, List.of(new TimeSlot("10:00", "11:00")))));
		assertFalse(MenuSessionUtils.isItemAvailableAt(b, b.getMenuItems().get(2), at(13, 0)));
		assertTrue(MenuSessionUtils.isItemAvailableAt(b, b.getMenuItems().get(2), at(10, 30)));
	}

	@Test
	void itemMarkedUnavailableStaysHiddenInsideCategoryHours() {
		BusinessDBObject b = restaurant();
		b.getMenuItems().get(2).setIsAvailable(false);
		b.setCategorySettings(List.of(new CategorySetting("Drinks", true, List.of(new TimeSlot("10:00", "11:00")))));
		assertFalse(MenuSessionUtils.isItemAvailableAt(b, b.getMenuItems().get(2), at(10, 30)));
	}

	@Test
	void closedRestaurantShowsNoItemsEvenInsideCategoryHours() {
		BusinessDBObject b = restaurant();
		b.setTemporarilyClosed(true);
		MenuItemList menu = service.buildCustomerMenu(b, at(13, 0));
		assertFalse(menu.getIsOpenNow());
		assertTrue(menu.getCategories().isEmpty());
	}

	@Test
	void categoryHoursValidation() {
		List<SessionTiming> hours = restaurant().getSessionTimings();
		assertNull(MenuSessionUtils.validateCategoryHours("Biryani", List.of(new TimeSlot("12:00", "15:00")), hours));
		assertNull(MenuSessionUtils.validateCategoryHours("Biryani", null, hours));
		// Outside the sessions (open 08:00-23:00)
		assertNotNull(MenuSessionUtils.validateCategoryHours("Biryani", List.of(new TimeSlot("22:00", "23:30")), hours));
		// Overlapping slots
		assertNotNull(MenuSessionUtils.validateCategoryHours("Biryani",
				List.of(new TimeSlot("12:00", "15:00"), new TimeSlot("14:00", "16:00")), hours));
	}

	// ---- currentTime ----

	@Test
	void listIsWorkedOutAtTheGivenTime() {
		BusinessDBObject b = restaurant();
		// 07:00: before opening; 13:00: open with lunch items; 23:30: closed
		assertFalse(service.transformToBusinessDTO(b, at(7, 0)).getIsOpenNow());
		assertTrue(service.transformToBusinessDTO(b, at(13, 0)).getIsOpenNow());
		assertTrue(service.transformToBusinessDTO(b, at(13, 0)).isHasAvailableMenuItems());
		assertFalse(service.transformToBusinessDTO(b, at(23, 30)).getIsOpenNow());
	}

	// ---- Order time: customer time only within 15 minutes of server time ----

	@Test
	void orderUsesCustomerTimeWithin15Minutes() {
		ZonedDateTime server = at(22, 55);
		ZonedDateTime customer = at(22, 45);
		assertEquals(customer.toInstant(), OperatingHoursUtils
				.trustedCustomerTime(customer.toOffsetDateTime(), server, 15).toInstant());
		// Exactly 15 minutes is still accepted
		assertEquals(at(22, 40).toInstant(), OperatingHoursUtils
				.trustedCustomerTime(at(22, 40).toOffsetDateTime(), server, 15).toInstant());
	}

	@Test
	void orderFallsBackToServerTimeBeyond15Minutes() {
		ZonedDateTime server = at(23, 30);
		// A customer claiming 22:00 cannot order from a restaurant that closed at 23:00
		assertEquals(server, OperatingHoursUtils.trustedCustomerTime(at(22, 0).toOffsetDateTime(), server, 15));
		assertEquals(server, OperatingHoursUtils.trustedCustomerTime(at(23, 46).toOffsetDateTime(), server, 15));
		assertEquals(server, OperatingHoursUtils.trustedCustomerTime(null, server, 15));
	}

	@Test
	void customerTimeInAnotherOffsetIsComparedByInstant() {
		ZonedDateTime server = at(13, 0);
		// 07:35 UTC is 13:05 in India
		java.time.OffsetDateTime utc = java.time.OffsetDateTime.parse("2026-12-23T07:35:00Z");
		ZonedDateTime used = OperatingHoursUtils.trustedCustomerTime(utc, server, 15);
		assertEquals(at(13, 5).toInstant(), used.toInstant());
		assertEquals(OperatingHoursUtils.BUSINESS_ZONE, used.getZone());
	}

	@Test
	void currentTimeIsReadFromTheWrappedRequest() throws Exception {
		// Same settings as the app: wrapped root values and java.time support
		ObjectMapper mapper = new ObjectMapper().findAndRegisterModules()
				.enable(DeserializationFeature.UNWRAP_ROOT_VALUE);
		GetBusinessListRequest request = mapper.readValue(
				"{\"GetBusinessListRequest\":{\"boundaries\":[],\"currentTime\":\"2026-12-23T19:30:00+05:30\"}}",
				GetBusinessListRequest.class);
		assertEquals(at(19, 30).toInstant(), request.getCurrentTime().toInstant());
	}
}
