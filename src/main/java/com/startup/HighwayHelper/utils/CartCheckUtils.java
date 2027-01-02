package com.startup.HighwayHelper.utils;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.OrderItem;

/**
 * Checks cart or order items against the restaurant's menu as it is now, at the time the
 * customer arrives. Used by validateCart (cart screen), confirmOrder (just before payment)
 * and after payment.
 */
public final class CartCheckUtils {

	/** Why an item cannot be ordered as it is in the cart. */
	public enum Reason {
		NOT_FOUND, // deleted from the menu
		UNAVAILABLE, // marked unavailable by the restaurant
		NOT_SERVED_ON_ARRIVAL, // outside its session or category hours when the customer arrives
		HALF_PLATE_NOT_OFFERED, // half plate ordered but no longer offered
		PRICE_CHANGED // the price in the cart is not the current price
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record CartIssue(String menuItemId, String name, boolean isHalfPlate, Reason reason, String message,
			Double currentPrice) {
	}

	private CartCheckUtils() {
	}

	/**
	 * Every cart item that cannot be ordered as it is, judged at the arrival and for
	 * bufferMinutes after it. Empty when all items are fine.
	 */
	public static List<CartIssue> checkItems(BusinessDBObject business, List<OrderItem> items, ZonedDateTime arrival,
			int bufferMinutes) {
		List<CartIssue> issues = new ArrayList<>();
		if (items == null) {
			return issues;
		}
		List<MenuItem> menu = business.getMenuItems() == null ? List.of() : business.getMenuItems();
		for (OrderItem item : items) {
			MenuItem menuItem = menu.stream().filter(m -> m.getId() != null && m.getId().equals(item.getId()))
					.findFirst().orElse(null);
			String name = menuItem != null ? menuItem.getName() : item.getName();
			if (menuItem == null) {
				issues.add(new CartIssue(item.getId(), name, item.isIshalfPlate(), Reason.NOT_FOUND,
						name + " is no longer on the menu.", null));
			} else if (Boolean.FALSE.equals(menuItem.getIsAvailable())) {
				issues.add(new CartIssue(item.getId(), name, item.isIshalfPlate(), Reason.UNAVAILABLE,
						name + " is not available right now.", null));
			} else if (!MenuSessionUtils.isItemServableOnArrival(business, menuItem, arrival, bufferMinutes)) {
				issues.add(new CartIssue(item.getId(), name, item.isIshalfPlate(), Reason.NOT_SERVED_ON_ARRIVAL,
						name + " is not served when you arrive.", null));
			} else if (item.isIshalfPlate() && !Boolean.TRUE.equals(menuItem.getIsHalfPlateEnabled())) {
				issues.add(new CartIssue(item.getId(), name, true, Reason.HALF_PLATE_NOT_OFFERED,
						name + " is no longer offered as a half plate.", null));
			} else {
				double current = item.isIshalfPlate() ? menuItem.getHalfPlatePrice() : menuItem.getPrice();
				if (current != item.getPricePerItem()) {
					issues.add(new CartIssue(item.getId(), name, item.isIshalfPlate(), Reason.PRICE_CHANGED,
							name + " now costs " + current + ".", current));
				}
			}
		}
		return issues;
	}

	/** One line for the customer: the first issue, plus how many more. */
	public static String summary(List<CartIssue> issues) {
		if (issues.isEmpty()) {
			return null;
		}
		return issues.get(0).message() + (issues.size() > 1 ? " (" + (issues.size() - 1) + " more item"
				+ (issues.size() > 2 ? "s" : "") + " changed.)" : "");
	}
}
