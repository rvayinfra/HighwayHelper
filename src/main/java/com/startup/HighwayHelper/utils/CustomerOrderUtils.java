package com.startup.HighwayHelper.utils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.startup.HighwayHelper.dto.OrderDTO;
import com.startup.HighwayHelper.mongo.model.OrderDBObject.OrderStatus;
import com.startup.HighwayHelper.mongo.model.OrderDBObject.PaymentStatus;
import com.startup.HighwayHelper.mongo.model.OrderItem;
import com.startup.HighwayHelper.response.MyOrdersResponse.OrderCard;

/**
 * Rules for the customer's My Orders and Restaurants Visited screens. Only paid orders count:
 * unpaid or failed payments never reached the restaurant.
 */
public final class CustomerOrderUtils {

	private static final Comparator<OrderDTO> NEWEST_FIRST = Comparator.comparing(OrderDTO::getCreatedDateTime,
			Comparator.nullsLast(Comparator.reverseOrder()));

	private CustomerOrderUtils() {
	}

	public static boolean isPaid(OrderDTO o) {
		return PaymentStatus.SUCCCESSFULL.name().equals(o.getPaymentStatus());
	}

	/** Paid and not yet completed or rejected (any day). */
	public static boolean isActive(OrderDTO o) {
		return isPaid(o) && !OrderStatus.COMPLETED.name().equals(o.getOrderStatus())
				&& !OrderStatus.REJECTED.name().equals(o.getOrderStatus());
	}

	/** Paid and completed or rejected. */
	public static boolean isPast(OrderDTO o) {
		return isPaid(o) && (OrderStatus.COMPLETED.name().equals(o.getOrderStatus())
				|| OrderStatus.REJECTED.name().equals(o.getOrderStatus()));
	}

	/** A visit = a paid order the restaurant did not reject. */
	public static boolean isVisit(OrderDTO o) {
		return isPaid(o) && !OrderStatus.REJECTED.name().equals(o.getOrderStatus());
	}

	public static String orderNumber(String orderId) {
		if (orderId == null) {
			return null;
		}
		return "RV" + orderId.substring(Math.max(0, orderId.length() - 6)).toUpperCase();
	}

	public static String itemsSummary(List<OrderItem> items) {
		if (items == null) {
			return "";
		}
		// Half plates say (Half); the full plate says (Full) only when the same dish is also ordered as half
		java.util.Set<String> hasHalf = items.stream().filter(OrderItem::isIshalfPlate).map(OrderItem::getName)
				.collect(Collectors.toSet());
		return items.stream().filter(i -> i.getQuantity() > 0)
				.map(i -> i.getName() + (i.isIshalfPlate() ? " (Half)" : hasHalf.contains(i.getName()) ? " (Full)" : "")
						+ " x" + i.getQuantity())
				.collect(Collectors.joining(", "));
	}

	public static OrderCard toCard(OrderDTO o) {
		return new OrderCard(o.getOrderId(), orderNumber(o.getOrderId()), o.getBusinessId(), o.getBusinessName(),
				itemsSummary(o.getItems()), o.getFinalPrice(), o.getCreatedDateTime(), o.getOrderStatus(),
				OrderStatus.REJECTED.name().equals(o.getOrderStatus()) ? o.getRejectedReason() : null);
	}

	public static List<OrderCard> activeCards(List<OrderDTO> orders) {
		return orders.stream().filter(CustomerOrderUtils::isActive).sorted(NEWEST_FIRST)
				.map(CustomerOrderUtils::toCard).collect(Collectors.toList());
	}

	public static List<OrderCard> pastCards(List<OrderDTO> orders) {
		return orders.stream().filter(CustomerOrderUtils::isPast).sorted(NEWEST_FIRST)
				.map(CustomerOrderUtils::toCard).collect(Collectors.toList());
	}

	/** One entry per restaurant, most recent visit first. */
	public static List<Visit> visits(List<OrderDTO> orders) {
		Map<String, Visit> byBusiness = new LinkedHashMap<>();
		orders.stream().filter(CustomerOrderUtils::isVisit).filter(o -> o.getBusinessId() != null).sorted(NEWEST_FIRST)
				.forEach(o -> byBusiness.computeIfAbsent(o.getBusinessId(),
						id -> new Visit(id, o.getBusinessName(), 0, o.getCreatedDateTime())).orderCount++);
		List<Visit> visits = new ArrayList<>(byBusiness.values());
		visits.sort(Comparator.comparing((Visit v) -> v.lastOrderDateTime, Comparator.nullsLast(Comparator.reverseOrder())));
		return visits;
	}

	/** True when pages after this one still hold orders. */
	public static boolean hasMore(int page, int size, long total) {
		return (long) (page + 1) * size < total;
	}

	public static boolean hasActiveOrder(List<OrderDTO> orders) {
		return orders.stream().filter(Objects::nonNull).anyMatch(CustomerOrderUtils::isActive);
	}

	public static final class Visit {
		public final String businessId;
		public final String businessName;
		public int orderCount;
		public final Date lastOrderDateTime;

		Visit(String businessId, String businessName, int orderCount, Date lastOrderDateTime) {
			this.businessId = businessId;
			this.businessName = businessName;
			this.orderCount = orderCount;
			this.lastOrderDateTime = lastOrderDateTime;
		}
	}
}
