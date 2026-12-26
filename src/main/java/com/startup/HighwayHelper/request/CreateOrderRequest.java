package com.startup.HighwayHelper.request;

import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.mongo.model.OrderItem;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@JsonRootName(value = "CreateOrderRequest")
public class CreateOrderRequest {

	private String customerId;

	private String customerName;

	@NotBlank(message ="The businessId should not be null or empty")
	@NotNull(message ="The businessId should not be null or empty")
	private String businessId;

	@NotBlank(message ="The businessName should not be null or empty")
	@NotNull(message ="The businessName should not be null or empty")
	private String businessName;

	private List<OrderItem> items;

	private String coupon;

	private double price;

	private double discount;

	private double finalPrice;

	// Optional ISO-8601 date-time with offset from the customer's device. Opening hours
	// and item availability are checked at this time only when it is within
	// CUSTOMER_TIME_TOLERANCE_MINUTES of the server time; otherwise server time is used.
	private OffsetDateTime currentTime;

	// Optional: where the customer is now. The server works out the drive time to the
	// restaurant and checks that it is open and serves the items when they arrive.
	private com.startup.HighwayHelper.mongo.model.Location customerLocation;

}
