package com.startup.HighwayHelper.request;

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

}
