package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.startup.HighwayHelper.mongo.model.OrderItem;

import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateOrderResponse {
	
	private String code;
	
	private String message;

	private String orderId;
	
	private String paymentId;
	
	private String customerId;

	private String customerName;

	private String businessId;

	private String businessName;

	private List<OrderItem> items;

	private String coupon;

	private double price;

	private double discount;

	// Rupees: price, discount, gstPrice and finalPrice (finalPrice = price - discount + gstPrice)
	private double gstPrice;

	private double finalPrice;

	// The same payable amount in paise, as sent to Razorpay (for the checkout SDK only)
	private Long amountInPaise;

	private int verificationCode;

	// When the customer is expected at the restaurant (order time + drive time)
	private java.util.Date expectedArrivalTime;

	// Drive time used, in minutes (also saved as the order's eta)
	private Long travelMinutes;

}
