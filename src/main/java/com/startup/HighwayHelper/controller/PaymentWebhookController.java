package com.startup.HighwayHelper.controller;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.startup.HighwayHelper.dto.OrderDTO;
import com.startup.HighwayHelper.mongo.model.OrderDBObject;
import com.startup.HighwayHelper.mongo.service.OrderDomainService;
import com.startup.HighwayHelper.payment.OrderPaymentService;
import com.startup.HighwayHelper.payment.RazorPayService;

import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;

/**
 * Razorpay calls this (no login; every call is checked with the webhook secret). It keeps
 * orders right when the app closes mid-payment, and moves refunds from INITIATED to
 * PROCESSED or FAILED. Events: payment.captured, refund.processed, refund.failed.
 */
@RestController
@Slf4j
public class PaymentWebhookController {

	@Autowired
	RazorPayService razorPayService;

	@Autowired
	OrderDomainService orderDomainService;

	@Autowired
	OrderPaymentService orderPaymentService;

	@Operation(summary = "Razorpay webhook (payment.captured, refund.processed, refund.failed). Called by Razorpay only; refused without a valid X-Razorpay-Signature.")
	@PostMapping(path = "/payments/razorpayWebhook")
	public ResponseEntity<String> razorpayWebhook(@RequestBody String body,
			@RequestHeader(name = "X-Razorpay-Signature", required = false) String signature) {
		if (!razorPayService.isWebhookConfigured()) {
			log.error("Razorpay webhook called but razorpay.webhookSecret is not set");
			return ResponseEntity.status(503).body("Webhook not configured");
		}
		if (!razorPayService.isWebhookGenuine(body, signature)) {
			log.warn("Razorpay webhook with an invalid signature refused");
			return ResponseEntity.badRequest().body("Invalid signature");
		}
		try {
			JSONObject event = new JSONObject(body);
			String type = event.optString("event");
			JSONObject payload = event.optJSONObject("payload");
			switch (type) {
			case "payment.captured" -> paymentCaptured(payload.getJSONObject("payment").getJSONObject("entity"));
			case "refund.processed", "refund.failed" -> refundUpdated(payload.getJSONObject("refund").getJSONObject("entity"));
			default -> log.debug("Razorpay webhook event " + type + " ignored");
			}
			return ResponseEntity.ok("ok");
		} catch (Exception e) {
			// Razorpay retries on errors, so a failure here is reported as one
			log.error("Razorpay webhook failed: " + e.getMessage());
			return ResponseEntity.internalServerError().body("Failed");
		}
	}

	/** The app may have closed before reporting the payment: mark the order paid here. */
	private void paymentCaptured(JSONObject payment) throws Exception {
		OrderDTO order = orderDomainService.findbyPaymentId(payment.optString("order_id"));
		if (order == null
				|| !OrderDBObject.PaymentStatus.PENDING.toString().equalsIgnoreCase(order.getPaymentStatus())) {
			return; // unknown, or already handled by /orders/updatePaymentStatus
		}
		String reason = orderPaymentService.onPaymentConfirmed(order, payment.getString("id"));
		log.info("Order " + order.getOrderId() + " marked paid from the Razorpay webhook"
				+ (reason != null ? "; refunded: " + reason : ""));
	}

	private void refundUpdated(JSONObject refund) throws Exception {
		OrderDTO order = orderDomainService.findByRefundReference(refund.optString("id"));
		if (order == null) {
			log.warn("Razorpay refund " + refund.optString("id") + " matches no order");
			return;
		}
		OrderPaymentService.applyRazorpayRefundStatus(order, refund.optString("status"),
				refund.optString("error_description", null));
		orderDomainService.save(order);
		log.info("Refund " + order.getRefundReference() + " of order " + order.getOrderId() + " is now "
				+ order.getRefundStatus());
	}
}
