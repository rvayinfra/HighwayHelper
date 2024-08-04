package com.startup.HighwayHelper.response;

import java.util.List;

import com.startup.HighwayHelper.mongo.model.OrderItem;

import lombok.Data;

@Data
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

	private double finalPrice;
	
	private int verificationCode;

}
