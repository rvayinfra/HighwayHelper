package com.startup.HighwayHelper.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.List;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.startup.HighwayHelper.dto.OrderDTO;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.OrderDBObject;
import com.startup.HighwayHelper.mongo.model.OrderItem;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.mongo.service.OrderDomainService;
import com.startup.HighwayHelper.utils.CartCheckUtils;
import com.startup.HighwayHelper.utils.CartCheckUtils.CartIssue;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.MenuSessionUtils;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;

import lombok.extern.slf4j.Slf4j;

/**
 * What happens around payment: whether an order can still be served, rejecting it, and
 * refunding a paid order through Razorpay. Shared by the order APIs and the Razorpay webhook.
 */
@Service
@Slf4j
public class OrderPaymentService {

	public static final String REJECTED_BY_RESTAURANT = "RESTAURANT";
	public static final String REJECTED_BY_SYSTEM = "SYSTEM";

	@Autowired
	BusinessDomainService businessDomainService;

	@Autowired
	OrderDomainService orderDomainService;

	@Autowired
	RazorPayService razorPayService;

	/** For unit tests: a stand-in for Razorpay. */
	public void razorPayServiceForTest(RazorPayService service) {
		this.razorPayService = service;
	}

	/** Result of checking whether an order can be served; code null = it can. */
	public record OrderCheck(String code, String message, List<CartIssue> issues) {
		public boolean ok() {
			return code == null;
		}

		static OrderCheck fine() {
			return new OrderCheck(null, null, List.of());
		}
	}

	/**
	 * Open now (someone must accept the order), within the ordering-ahead limit, open on
	 * arrival and every item served then, at its current price.
	 */
	public OrderCheck checkOrderable(BusinessDBObject business, List<OrderItem> items, ZonedDateTime now,
			ZonedDateTime arrival, Long travelSeconds) {
		int buffer = HighwayHelperConstants.ARRIVAL_SERVE_BUFFER_MINUTES;
		if (business == null) {
			return new OrderCheck(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE,
					HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE, List.of());
		}
		if (!MenuSessionUtils.isOpenAt(business, now)) {
			return new OrderCheck(HighwayHelperConstants.HH_RESTAURANT_CLOSED_CODE,
					HighwayHelperConstants.HH_RESTAURANT_CLOSED_MESSAGE, List.of());
		}
		if (travelSeconds != null && travelSeconds > HighwayHelperConstants.MAX_ARRIVAL_AHEAD_MINUTES * 60L) {
			return new OrderCheck(HighwayHelperConstants.HH_ARRIVAL_TOO_FAR_CODE,
					"You are about " + (travelSeconds + 59) / 60 + " minutes away. Orders can be placed up to "
							+ HighwayHelperConstants.MAX_ARRIVAL_AHEAD_MINUTES
							+ " minutes before you reach the restaurant.",
					List.of());
		}
		if (!MenuSessionUtils.isOpenOnArrival(business, arrival, buffer)) {
			return new OrderCheck(HighwayHelperConstants.HH_CLOSED_ON_ARRIVAL_CODE,
					"The restaurant will be closed when you arrive at about " + hhmm(arrival)
							+ ". Orders must reach the restaurant at least " + buffer + " minutes before it closes.",
					List.of());
		}
		List<CartIssue> issues = CartCheckUtils.checkItems(business, items, arrival, buffer);
		if (!issues.isEmpty()) {
			return new OrderCheck(HighwayHelperConstants.HH_MENU_ITEM_NOT_AVAILABLE_CODE,
					CartCheckUtils.summary(issues), issues);
		}
		return OrderCheck.fine();
	}

	/** An existing order checked again: arrival = the saved arrival, or now if that has passed. */
	public OrderCheck recheckOrder(OrderDTO order, ZonedDateTime now) throws HHDomainException {
		BusinessDBObject business = businessDomainService.findBusinessbyId(order.getBusinessId());
		ZonedDateTime arrival = now;
		if (order.getExpectedArrivalTime() != null) {
			ZonedDateTime saved = order.getExpectedArrivalTime().toInstant().atZone(OperatingHoursUtils.BUSINESS_ZONE);
			if (saved.isAfter(now)) {
				arrival = saved;
			}
		}
		return checkOrderable(business, order.getItems(), now, arrival, null);
	}

	/**
	 * A payment Razorpay confirmed (verified signature or webhook). Marks the order paid; if
	 * it can no longer be served (rejected before payment, restaurant closed, an item gone)
	 * it is rejected and refunded at once, so the restaurant never gets it. Returns the
	 * reason it was refunded, or null when the order goes to the restaurant.
	 */
	public String onPaymentConfirmed(OrderDTO order, String razorpayPaymentId) throws HHDomainException {
		order.setRazorpayPaymentId(razorpayPaymentId);
		order.setPaymentStatus(OrderDBObject.PaymentStatus.SUCCCESSFULL.toString());
		String reason = null;
		if (!OrderDBObject.OrderStatus.CREATED.toString().equalsIgnoreCase(order.getOrderStatus())) {
			reason = order.getRejectedReason() != null ? order.getRejectedReason() : "The order was closed before payment";
		} else {
			OrderCheck check = recheckOrder(order, ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE));
			if (!check.ok()) {
				reason = check.message();
			}
		}
		if (reason == null) {
			orderDomainService.save(order);
			return null;
		}
		if (OrderDBObject.OrderStatus.CREATED.toString().equalsIgnoreCase(order.getOrderStatus())) {
			markRejected(order, REJECTED_BY_SYSTEM, reason);
		}
		initiateRefund(order);
		orderDomainService.save(order);
		log.warn("Order " + order.getOrderId() + " was paid but cannot be served (" + reason + "); refund "
				+ order.getRefundStatus());
		return reason;
	}

	/** Rejects the order and, when it was paid, refunds it. Saves it. */
	public OrderDTO rejectAndRefund(OrderDTO order, String rejectedBy, String reason) throws HHDomainException {
		markRejected(order, rejectedBy, reason);
		if (OrderDBObject.PaymentStatus.SUCCCESSFULL.toString().equalsIgnoreCase(order.getPaymentStatus())) {
			initiateRefund(order);
		}
		return orderDomainService.save(order);
	}

	private void markRejected(OrderDTO order, String rejectedBy, String reason) {
		order.setOrderStatus(OrderDBObject.OrderStatus.REJECTED.toString());
		order.setRejectedDateTime(new Date());
		order.setRejectedReason(reason);
		order.setRejectedBy(rejectedBy);
	}

	/**
	 * Asks Razorpay to refund the full amount paid (finalPrice, GST included). Sets the refund
	 * fields; a failure is recorded as FAILED for an admin to retry. Does not save.
	 */
	public void initiateRefund(OrderDTO order) {
		double amount = order.getFinalPrice();
		order.setRefundAmount(amount);
		order.setRefundInitiatedAt(new Date());
		order.setRefundCompletedAt(null);
		order.setRefundFailureReason(null);
		if (order.getRazorpayPaymentId() == null) {
			// Paid before payments were verified: no Razorpay payment id to refund against
			order.setRefundStatus(OrderDBObject.RefundStatus.FAILED.toString());
			order.setRefundFailureReason("No verified Razorpay payment id on this order; refund it from the Razorpay dashboard");
			return;
		}
		try {
			long paise = BigDecimal.valueOf(amount).movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
			JSONObject refund = razorPayService.refund(order.getRazorpayPaymentId(), paise, order.getOrderId(),
					order.getRejectedReason());
			order.setRefundReference(refund.optString("id", null));
			applyRazorpayRefundStatus(order, refund.optString("status", "pending"), null);
		} catch (Exception e) {
			log.error("Refund of order " + order.getOrderId() + " failed: " + e.getMessage());
			order.setRefundStatus(OrderDBObject.RefundStatus.FAILED.toString());
			order.setRefundFailureReason(e.getMessage());
		}
	}

	/** Razorpay refund status (pending, processed, failed) onto the order. */
	public static void applyRazorpayRefundStatus(OrderDTO order, String razorpayStatus, String failureReason) {
		switch (razorpayStatus == null ? "" : razorpayStatus.toLowerCase()) {
		case "processed" -> {
			order.setRefundStatus(OrderDBObject.RefundStatus.PROCESSED.toString());
			order.setRefundCompletedAt(new Date());
			order.setRefundFailureReason(null);
		}
		case "failed" -> {
			order.setRefundStatus(OrderDBObject.RefundStatus.FAILED.toString());
			order.setRefundFailureReason(failureReason != null ? failureReason : "Razorpay could not process the refund");
		}
		default -> order.setRefundStatus(OrderDBObject.RefundStatus.INITIATED.toString());
		}
	}

	/** "Refund of ₹210.00 initiated." for messages; empty when no refund. */
	public static String refundNote(OrderDTO order) {
		if (order.getRefundStatus() == null) {
			return "";
		}
		String amount = String.format("%.2f", order.getRefundAmount() == null ? 0 : order.getRefundAmount());
		return OrderDBObject.RefundStatus.FAILED.toString().equals(order.getRefundStatus())
				? " Refund of \u20B9" + amount + " could not be started; our team will refund it."
				: " Refund of \u20B9" + amount + " initiated.";
	}

	static String hhmm(ZonedDateTime time) {
		return time.withZoneSameInstant(OperatingHoursUtils.BUSINESS_ZONE)
				.format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a"));
	}
}
