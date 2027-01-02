package com.startup.HighwayHelper.mongo.model;

import java.util.Date;
import java.util.List;
import org.springframework.data.annotation.Id;
import lombok.Data;

@Data
@org.springframework.data.mongodb.core.mapping.Document(collection = "Orders")
public class OrderDBObject {

	
	@Id
	private String orderId;
	
	//Corresponds to the id created from the 3rd party payment system
	private String paymentId;
	
	private String customerId;
	
	private String customerName;
	
	private String businessId;
	
	private String businessName;
	
	private Integer verificationCode;
	
	private List<OrderItem> items;
	
	private PaymentStatus paymentStatus;
	
	private OrderStatus orderStatus;
	
	private String coupon;
	
	private double price;
	
	private double gstPrice;
	
	private double discount;
	
	private double finalPrice;
	
	private Date createdDateTime;
	
	private Date acceptedDateTime;
	
	private Date rejectedDateTime;
	
	private Date preparedDateTime;
	
	private Date verifiedDateTime;
	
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
	
	public enum OrderStatus {
	    CREATED, //Corresponds to created by the user/customer
	    ACCEPTED,//Corresponds to acceptance by restraunt
	    REJECTED,//Corresponds to rejectance by restraunt
	    PREPARED,//Corresponds to prepared status from restraunt
	    VERIFIED,//Corresponds to order being verified i.e Restraunt has authenticated the customer for his order
	    COMPLETED //Corresponds to completion of order i.e food is served to the customer
	}
	
	public enum RefundStatus {
		INITIATED, // asked Razorpay to refund; money on its way
		PROCESSED, // Razorpay refunded the money
		FAILED // Razorpay could not refund; an admin retries with /orders/retryRefund
	}

	public enum PaymentStatus{
		PENDING, // Corresponds to id generation and payment not yet started
		SUCCCESSFULL, // Payment successfully completed
		FAILED	// Payment failed for some reason
	}
	
	public static class OrderDBObjectPaths{
		
		public static final String PAYMENTID = "paymentId";
		public static final String CUSTOMERID = "customerId";
		public static final String BUSINESSID = "businessId";
		public static final String CREATEDDATETIME = "createdDateTime";
		public static final String ORDERSTATUS = "orderStatus";
		public static final String GSTPRICE= "gstPrice";
		public static final String FINALPRICE= "finalPrice";
		public static final String PAYMENTSTATUS = "paymentStatus";
		public static final String REFUNDREFERENCE = "refundReference";
		
	}

}
