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
	
}
