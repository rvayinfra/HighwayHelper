package com.startup.HighwayHelper.response;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** My Orders screen: both tabs in one response, newest first. */
@Data
@NoArgsConstructor
@JsonRootName("MyOrdersResponse")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MyOrdersResponse {

	String code;
	String message;
	List<OrderCard> activeOrders;
	List<OrderCard> pastOrders;
	// Paging of pastOrders (activeOrders is always complete)
	Integer pastPage;
	Integer pastPageSize;
	Long pastTotal;
	Boolean hasMorePast;

	public MyOrdersResponse(String code, String message) {
		this.code = code;
		this.message = message;
	}

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public static class OrderCard {
		String orderId;
		// "RV" + last 6 characters of the order id, e.g. RV9C3F2A
		String orderNumber;
		String businessId;
		String businessName;
		// "Chicken Biryani x1, Butter Naan x2"
		String itemsSummary;
		// finalPrice in rupees
		double amount;
		Date createdDateTime;
		String orderStatus;
		// Only for REJECTED orders
		String rejectedReason;
	}
}
