package com.startup.HighwayHelper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.startup.HighwayHelper.dto.OrderDTO;
import com.startup.HighwayHelper.mongo.model.OrderItem;
import com.startup.HighwayHelper.response.MyOrdersResponse.OrderCard;
import com.startup.HighwayHelper.utils.CustomerOrderUtils;
import com.startup.HighwayHelper.utils.CustomerOrderUtils.Visit;

class CustomerOrderRulesTest {

	private static final String PAID = "SUCCCESSFULL";

	private static OrderDTO order(String id, String business, String payment, String status, long day) {
		OrderDTO o = new OrderDTO();
		o.setOrderId(id);
		o.setBusinessId(business);
		o.setBusinessName("Name " + business);
		o.setPaymentStatus(payment);
		o.setOrderStatus(status);
		o.setFinalPrice(100 + day);
		o.setCreatedDateTime(new Date(day * 86_400_000L));
		return o;
	}

	private static OrderItem item(String name, int qty) {
		OrderItem i = new OrderItem();
		i.setName(name);
		i.setQuantity(qty);
		return i;
	}

	@Test
	void orderNumberIsRvPlusLastSixOfId() {
		assertEquals("RV9C3F2A", CustomerOrderUtils.orderNumber("6b2be8d83dab6b349d9c3f2a"));
		assertEquals("RVAB", CustomerOrderUtils.orderNumber("ab"));
		assertNull(CustomerOrderUtils.orderNumber(null));
	}

	@Test
	void itemsSummaryMatchesCardFormat() {
		assertEquals("Chicken Biryani x1, Butter Naan x2", CustomerOrderUtils
				.itemsSummary(Arrays.asList(item("Chicken Biryani", 1), item("Skip", 0), item("Butter Naan", 2))));
		assertEquals("", CustomerOrderUtils.itemsSummary(null));
	}

	@Test
	void tabsSplitPaidOrdersNewestFirst() {
		List<OrderDTO> orders = Arrays.asList(
				order("a1", "b1", PAID, "CREATED", 5),
				order("a2", "b1", PAID, "PREPARED", 7),
				order("p1", "b2", PAID, "COMPLETED", 3),
				order("p2", "b3", PAID, "REJECTED", 6),
				order("u1", "b4", "PENDING", "CREATED", 9),
				order("f1", "b4", "FAILED", "CREATED", 8));

		List<String> active = CustomerOrderUtils.activeCards(orders).stream().map(OrderCard::getOrderId)
				.collect(Collectors.toList());
		List<String> past = CustomerOrderUtils.pastCards(orders).stream().map(OrderCard::getOrderId)
				.collect(Collectors.toList());

		assertEquals(Arrays.asList("a2", "a1"), active, "unpaid and failed orders never show");
		assertEquals(Arrays.asList("p2", "p1"), past, "rejected orders show in Past");
	}

	@Test
	void rejectedCardCarriesReason() {
		OrderDTO rejected = order("p2", "b3", PAID, "REJECTED", 6);
		rejected.setRejectedReason("Out of stock");
		OrderDTO completed = order("p1", "b2", PAID, "COMPLETED", 3);
		completed.setRejectedReason("ignored");
		assertEquals("Out of stock", CustomerOrderUtils.toCard(rejected).getRejectedReason());
		assertNull(CustomerOrderUtils.toCard(completed).getRejectedReason());
		assertEquals(103, CustomerOrderUtils.toCard(completed).getAmount());
	}

	@Test
	void visitsAreOnePerRestaurantMostRecentFirst() {
		List<OrderDTO> orders = Arrays.asList(
				order("1", "b1", PAID, "COMPLETED", 1),
				order("2", "b1", PAID, "COMPLETED", 4),
				order("3", "b1", PAID, "CREATED", 10),
				order("4", "b2", PAID, "COMPLETED", 6),
				order("5", "b3", PAID, "REJECTED", 12),
				order("6", "b4", "PENDING", "CREATED", 13));

		List<Visit> visits = CustomerOrderUtils.visits(orders);

		assertEquals(2, visits.size(), "rejected and unpaid orders are not visits; b1 appears once");
		assertEquals("b1", visits.get(0).businessId);
		assertEquals(3, visits.get(0).orderCount);
		assertEquals(new Date(10 * 86_400_000L), visits.get(0).lastOrderDateTime);
		assertEquals("b2", visits.get(1).businessId);
		assertEquals(1, visits.get(1).orderCount);
	}

	@Test
	void hasMoreOnlyWhileOrdersRemain() {
		assertTrue(CustomerOrderUtils.hasMore(0, 10, 11));
		assertFalse(CustomerOrderUtils.hasMore(0, 10, 10));
		assertFalse(CustomerOrderUtils.hasMore(1, 10, 15));
		assertFalse(CustomerOrderUtils.hasMore(0, 10, 0));
		assertTrue(CustomerOrderUtils.hasMore(2, 1, 4));
	}

	@Test
	void activeOrderBlocksAccountDeletion() {
		assertTrue(CustomerOrderUtils.hasActiveOrder(Arrays.asList(order("1", "b1", PAID, "VERIFIED", 1))));
		assertFalse(CustomerOrderUtils.hasActiveOrder(Arrays.asList(order("1", "b1", PAID, "COMPLETED", 1),
				order("2", "b1", PAID, "REJECTED", 2), order("3", "b1", "PENDING", "CREATED", 3))));
	}
}
