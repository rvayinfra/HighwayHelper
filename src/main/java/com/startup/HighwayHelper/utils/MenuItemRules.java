package com.startup.HighwayHelper.utils;

import java.util.ArrayList;
import java.util.List;

import org.springframework.util.StringUtils;

import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.request.MenuItemRequest;

/**
 * The fields a menu item needs. Adding an item and second level approval check the same
 * fields, so an item that was accepted never blocks approval later.
 */
public final class MenuItemRules {

	public static final double MIN_PRICE = 1.0;
	public static final double MAX_PRICE = 5000.0;

	private MenuItemRules() {
	}

	/** First problem with a menu item request (same rules as the annotations), or null. */
	public static String requestError(MenuItemRequest r) {
		if (r == null) {
			return "Menu item details are required";
		}
		if (!StringUtils.hasText(r.getName())) {
			return "The name should not be null or empty";
		}
		List<String> missing = missingFields(r.getMenutype(), r.getPrice(), r.getQuantity(), r.getDescription());
		if (!missing.isEmpty()) {
			return r.getName() + ": " + String.join(", ", missing) + (missing.size() == 1 ? " is" : " are")
					+ " required";
		}
		if (r.getPrice() < MIN_PRICE || r.getPrice() > MAX_PRICE) {
			return r.getName() + ": price must be between 1 and 5000";
		}
		return null;
	}

	/** Each item that is not ready for approval, e.g. "Veg Biryani: quantity, description missing". */
	public static List<String> approvalProblems(List<MenuItem> items) {
		List<String> problems = new ArrayList<>();
		if (items == null || items.isEmpty()) {
			problems.add("The menu has no items");
			return problems;
		}
		for (MenuItem item : items) {
			List<String> missing = missingFields(item.getMenutype() == null ? null : item.getMenutype().name(), item.getPrice() == 0.0 ? null : item.getPrice(),
					item.getQuantity(), item.getDescription());
			if (!missing.isEmpty()) {
				problems.add(item.getName() + ": " + String.join(", ", missing) + " missing");
			}
		}
		return problems;
	}

	private static List<String> missingFields(String menutype, Double price, String quantity, String description) {
		List<String> missing = new ArrayList<>();
		if (!StringUtils.hasText(menutype)) {
			missing.add("menutype");
		}
		if (price == null) {
			missing.add("price");
		}
		if (!StringUtils.hasText(quantity)) {
			missing.add("quantity");
		}
		if (!StringUtils.hasText(description)) {
			missing.add("description");
		}
		return missing;
	}
}
