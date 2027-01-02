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

import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import com.mongodb.client.model.geojson.Point;
import com.mongodb.client.model.geojson.Position;
import com.startup.HighwayHelper.dto.OrderDTO;
import com.startup.HighwayHelper.dto.RestaurantInfo;
import com.startup.HighwayHelper.mongo.model.Address;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.OrderItem;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
import com.startup.HighwayHelper.payment.OrderPaymentService;
import com.startup.HighwayHelper.payment.RazorPayService;
import com.startup.HighwayHelper.request.MenuItemRequest;
import com.startup.HighwayHelper.utils.CartCheckUtils;
import com.startup.HighwayHelper.utils.CartCheckUtils.Reason;
import com.startup.HighwayHelper.utils.CustomerOrderUtils;
import com.startup.HighwayHelper.utils.MenuItemRules;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;

/** QA round two: cart checks, refunds, half/full plates, restaurant details, item fields. */
class QaRoundTwoRulesTest {

	private static ZonedDateTime at(int hour, int minute) {
		return LocalDateTime.of(2027, 1, 1, hour, minute).atZone(OperatingHoursUtils.BUSINESS_ZONE);
	}

	private static MenuItem menuItem(String id, String name, double price, String session) {
		MenuItem m = new MenuItem();
		m.setId(id);
		m.setName(name);
		m.setCategory("Main");
		m.setPrice(price);
		m.setIsAvailable(true);
		m.setSessionAvailability(List.of(session));
		return m;
	}

	private static BusinessDBObject restaurant() {
		BusinessDBObject b = new BusinessDBObject();
		b.setId("b1");
		b.setName("QA Dhaba");
		b.setPhoneNo("9999999999");
		Address a = new Address();
		a.setLine1("NH65");
		a.setDistrict("Suryapet");
		a.setPoint(new Point(new Position(Arrays.asList(79.6236, 17.1405))));
		b.setAddress(a);
		b.setSessionTimings(List.of(new SessionTiming(MealSession.LUNCH, "12:00", "16:00", true),
				new SessionTiming(MealSession.DINNER, "19:00", "23:00", true)));
		MenuItem gobi = menuItem("m1", "Gobi 65", 120, "ALL_DAY");
		gobi.setIsHalfPlateEnabled(true);
		gobi.setHalfPlatePrice(70);
		b.setMenuItems(new ArrayList<>(List.of(gobi, menuItem("m2", "Lunch Thali", 150, "LUNCH"))));
		return b;
	}

	private static OrderItem orderItem(String id, String name, double pricePerItem, boolean half, int qty) {
		OrderItem i = new OrderItem();
		i.setId(id);
		i.setName(name);
		i.setPricePerItem(pricePerItem);
		i.setQuantity(qty);
		i.setPrice(pricePerItem * qty);
		i.setIshalfPlate(half);
		return i;
	}

	// ---- Cart checks (validateCart, confirmOrder, after payment) ----

	@Test
	void cartWithCurrentItemsAndPricesIsFine() {
		assertTrue(CartCheckUtils.checkItems(restaurant(),
				List.of(orderItem("m1", "Gobi 65", 120, false, 1), orderItem("m1", "Gobi 65", 70, true, 1)), at(13, 0),
				15).isEmpty());
	}

	@Test
	void unavailableItemIsReported() {
		BusinessDBObject b = restaurant();
		b.getMenuItems().get(0).setIsAvailable(false);
		var issues = CartCheckUtils.checkItems(b, List.of(orderItem("m1", "Gobi 65", 120, false, 1)), at(13, 0), 15);
		assertEquals(1, issues.size());
		assertEquals(Reason.UNAVAILABLE, issues.get(0).reason());
		assertEquals("Gobi 65 is not available right now.", CartCheckUtils.summary(issues));
	}

	@Test
	void deletedItemPriceChangeAndSessionAreReported() {
		BusinessDBObject b = restaurant();
		var issues = CartCheckUtils.checkItems(b, List.of(orderItem("gone", "Old Dish", 50, false, 1),
				orderItem("m1", "Gobi 65", 110, false, 1), orderItem("m2", "Lunch Thali", 150, false, 1)), at(15, 50), 15);
		assertEquals(List.of(Reason.NOT_FOUND, Reason.PRICE_CHANGED, Reason.NOT_SERVED_ON_ARRIVAL),
				issues.stream().map(CartCheckUtils.CartIssue::reason).toList());
		assertEquals(120.0, issues.get(1).currentPrice());
		assertEquals("Old Dish is no longer on the menu. (2 more items changed.)", CartCheckUtils.summary(issues));
	}

	@Test
	void halfPlateNoLongerOfferedIsReported() {
		BusinessDBObject b = restaurant();
		b.getMenuItems().get(0).setIsHalfPlateEnabled(false);
		assertEquals(Reason.HALF_PLATE_NOT_OFFERED, CartCheckUtils
				.checkItems(b, List.of(orderItem("m1", "Gobi 65", 70, true, 1)), at(13, 0), 15).get(0).reason());
	}

	@Test
	void orderCheckRefusesClosedNowClosedOnArrivalAndItems() {
		OrderPaymentService service = new OrderPaymentService();
		BusinessDBObject b = restaurant();
		List<OrderItem> items = List.of(orderItem("m1", "Gobi 65", 120, false, 1));
		assertTrue(service.checkOrderable(b, items, at(13, 0), at(13, 30), 1800L).ok());
		assertEquals("41", service.checkOrderable(b, items, at(17, 0), at(19, 30), 9000L).code());
		assertEquals("72", service.checkOrderable(b, items, at(13, 0), at(15, 30), 9000L).code());
		assertEquals("71", service.checkOrderable(b, items, at(15, 30), at(15, 50), 1200L).code());
		b.getMenuItems().get(0).setIsAvailable(false);
		var check = service.checkOrderable(b, items, at(13, 0), at(13, 30), 1800L);
		assertEquals("44", check.code());
		assertEquals(1, check.issues().size());
	}

	// ---- Refunds ----

	private static OrderDTO paidOrder() {
		OrderDTO o = new OrderDTO();
		o.setOrderId("o1");
		o.setFinalPrice(210.0);
		o.setOrderStatus("CREATED");
		o.setPaymentStatus("SUCCCESSFULL");
		o.setRazorpayPaymentId("pay_test123");
		return o;
	}

	/** Razorpay stand-in: records the refund asked for and answers with the given status. */
	private static OrderPaymentService serviceRefunding(String status, long[] askedPaise) {
		OrderPaymentService service = new OrderPaymentService();
		service.razorPayServiceForTest(new RazorPayService() {
			@Override
			public JSONObject refund(String razorpayPaymentId, long amountInPaise, String orderId, String reason) {
				askedPaise[0] = amountInPaise;
				return new JSONObject().put("id", "rfnd_test1").put("status", status);
			}
		});
		return service;
	}

	@Test
	void refundIsTheFullAmountPaid() {
		long[] asked = new long[1];
		OrderDTO order = paidOrder();
		serviceRefunding("pending", asked).initiateRefund(order);
		assertEquals(21000L, asked[0]);
		assertEquals("INITIATED", order.getRefundStatus());
		assertEquals(210.0, order.getRefundAmount());
		assertEquals("rfnd_test1", order.getRefundReference());
		assertTrue(order.getRefundInitiatedAt() != null);
		assertEquals(" Refund of \u20B9210.00 initiated.", OrderPaymentService.refundNote(order));
	}

	@Test
	void refundWithoutVerifiedPaymentIdFails() {
		OrderDTO order = paidOrder();
		order.setRazorpayPaymentId(null);
		new OrderPaymentService().initiateRefund(order);
		assertEquals("FAILED", order.getRefundStatus());
		assertTrue(order.getRefundFailureReason().contains("Razorpay dashboard"));
	}

	@Test
	void razorpayRefundErrorIsRecordedAsFailed() {
		OrderPaymentService service = new OrderPaymentService();
		service.razorPayServiceForTest(new RazorPayService() {
			@Override
			public JSONObject refund(String razorpayPaymentId, long amountInPaise, String orderId, String reason)
					throws com.razorpay.RazorpayException {
				throw new com.razorpay.RazorpayException("BAD_REQUEST_ERROR: The payment has been fully refunded already");
			}
		});
		OrderDTO order = paidOrder();
		service.initiateRefund(order);
		assertEquals("FAILED", order.getRefundStatus());
		assertTrue(order.getRefundFailureReason().contains("fully refunded"));
	}

	@Test
	void webhookStatusesMoveTheRefundOn() {
		OrderDTO order = paidOrder();
		OrderPaymentService.applyRazorpayRefundStatus(order, "processed", null);
		assertEquals("PROCESSED", order.getRefundStatus());
		assertTrue(order.getRefundCompletedAt() != null);
		OrderPaymentService.applyRazorpayRefundStatus(order, "failed", "Bank rejected");
		assertEquals("FAILED", order.getRefundStatus());
		assertEquals("Bank rejected", order.getRefundFailureReason());
	}

	@Test
	void noRefundNoteWhenNotRefunded() {
		assertEquals("", OrderPaymentService.refundNote(paidOrder()));
	}

	// ---- Half and full plates in My Orders ----

	@Test
	void itemsSummaryShowsHalfAndFull() {
		assertEquals("Gobi 65 (Full) x1, Gobi 65 (Half) x2, Tea x1",
				CustomerOrderUtils.itemsSummary(List.of(orderItem("m1", "Gobi 65", 120, false, 1),
						orderItem("m1", "Gobi 65", 70, true, 2), orderItem("t", "Tea", 20, false, 1))));
		assertEquals("Biryani x1", CustomerOrderUtils.itemsSummary(List.of(orderItem("b", "Biryani", 180, false, 1))));
	}

	// ---- Restaurant details on the customer's orders ----

	@Test
	void restaurantInfoHasAddressLocationAndPhone() {
		RestaurantInfo info = RestaurantInfo.of(restaurant());
		assertEquals("QA Dhaba", info.getName());
		assertEquals("9999999999", info.getPhoneNo());
		assertEquals("NH65", info.getLine1());
		assertEquals(17.1405, info.getLatitude());
		assertEquals(79.6236, info.getLongitude());
		assertNull(RestaurantInfo.of(null));
	}

	// ---- Menu item fields ----

	private static MenuItemRequest request() {
		MenuItemRequest r = new MenuItemRequest();
		r.setName("Veg Biryani");
		r.setMenutype("VEG");
		r.setCategory("Rice");
		r.setPrice(180.0);
		r.setQuantity("500 g");
		r.setDescription("Dum biryani");
		return r;
	}

	@Test
	void completeItemRequestIsAccepted() {
		assertNull(MenuItemRules.requestError(request()));
	}

	@Test
	void missingPriceQuantityAndDescriptionAreNamed() {
		MenuItemRequest r = request();
		r.setPrice(null);
		r.setQuantity(" ");
		r.setDescription(null);
		assertEquals("Veg Biryani: price, quantity, description are required", MenuItemRules.requestError(r));
		r = request();
		r.setPrice(0.5);
		assertEquals("Veg Biryani: price must be between 1 and 5000", MenuItemRules.requestError(r));
	}

	@Test
	void approvalNamesEachIncompleteItem() {
		MenuItem ok = menuItem("a", "Tea", 20, "ALL_DAY");
		ok.setMenutype(MenuItem.MenuType.values()[0]);
		ok.setQuantity("1 cup");
		ok.setDescription("Masala tea");
		MenuItem bad = menuItem("b", "Veg Biryani", 180, "ALL_DAY");
		bad.setMenutype(MenuItem.MenuType.values()[0]);
		assertEquals(List.of("Veg Biryani: quantity, description missing"),
				MenuItemRules.approvalProblems(List.of(ok, bad)));
		assertEquals(List.of("The menu has no items"), MenuItemRules.approvalProblems(List.of()));
		assertFalse(MenuItemRules.approvalProblems(List.of(bad)).isEmpty());
	}
}
