package com.startup.HighwayHelper.dto;

import java.util.Date;
import java.util.List;
import com.startup.HighwayHelper.mongo.model.OrderItem;
import lombok.Data;

@Data
public class OrderDTO {

	private String orderId;
	
	private String paymentId;
	
	private String customerId;
	
	private String customerName;
	
	private String businessId;
	
	private String businessName;
	
	private Integer verificationCode;
	
	private List<OrderItem> items;
	
	private String paymentStatus;
	
	private String orderStatus;
	
	private String coupon;
	
	private double price;
	
	private double gstPrice;
	
	private double discount;
	
	private double finalPrice;
	
	private Date createdDateTime;
	
	private Date acceptedDateTime;
	
	private Date preparedDateTime;
	
	private Date verifiedDateTime;
	
	private Date rejectedDateTime;
	
	private String rejectedReason;
	
	private Date completedDateTime;
	
	private double eta;
	
	private Date etaUpdatedTime;

	// When the customer is expected at the restaurant (worked out by the server at createOrder)
	private Date expectedArrivalTime;

	// Razorpay payment id (pay_...) of the verified payment; paymentId holds the Razorpay order id
	private String razorpayPaymentId;

	// Who rejected the order: RESTAURANT, or SYSTEM when the order could not be served
	private String rejectedBy;

	// Refund of a paid order that was rejected (null when no refund applies)
	private String refundStatus;

	private Double refundAmount;

	private Date refundInitiatedAt;

	private Date refundCompletedAt;

	// Razorpay refund id (rfnd_...)
	private String refundReference;

	private String refundFailureReason;

	// Restaurant contact and location, filled for the customer's own orders (not stored)
	@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
	private RestaurantInfo restaurant;
	
}
