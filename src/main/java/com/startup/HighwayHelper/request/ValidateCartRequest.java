package com.startup.HighwayHelper.request;

import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.mongo.model.Location;
import com.startup.HighwayHelper.mongo.model.OrderItem;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

/** The customer's cart, checked against the menu as it is now (same items as createOrder). */
@Data
@JsonRootName("ValidateCartRequest")
public class ValidateCartRequest {

	@NotBlank(message = "The businessId should not be null or empty")
	private String businessId;

	@NotEmpty(message = "The cart should have at least one item")
	private List<OrderItem> items;

	// Optional: where the customer is now, to check items at arrival (as in createOrder)
	private Location customerLocation;

	// Optional: the customer's time, used only within 15 minutes of server time
	private OffsetDateTime currentTime;
}
