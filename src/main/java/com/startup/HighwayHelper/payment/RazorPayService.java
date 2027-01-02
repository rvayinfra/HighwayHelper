package com.startup.HighwayHelper.payment;

import java.math.BigDecimal;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;

@Service
public class RazorPayService {
	
	
	@Autowired
	RazorpayClient razorpayClient;
	
	@org.springframework.beans.factory.annotation.Value("${razorpay.secret}")
	String secret;

	// Set in the Razorpay dashboard when adding the webhook; webhooks are refused while it is empty
	@org.springframework.beans.factory.annotation.Value("${razorpay.webhookSecret:}")
	String webhookSecret;

	/** True when the three values Razorpay checkout returns really come from Razorpay. */
	public boolean isPaymentGenuine(String razorpayOrderId, String razorpayPaymentId, String signature) {
		if (razorpayOrderId == null || razorpayPaymentId == null || signature == null) {
			return false;
		}
		try {
			JSONObject attributes = new JSONObject();
			attributes.put("razorpay_order_id", razorpayOrderId);
			attributes.put("razorpay_payment_id", razorpayPaymentId);
			attributes.put("razorpay_signature", signature);
			return com.razorpay.Utils.verifyPaymentSignature(attributes, secret);
		} catch (RazorpayException e) {
			return false;
		}
	}

	public boolean isWebhookConfigured() {
		return webhookSecret != null && !webhookSecret.isBlank();
	}

	/** True when the webhook body really comes from Razorpay (X-Razorpay-Signature header). */
	public boolean isWebhookGenuine(String body, String signature) {
		if (!isWebhookConfigured() || body == null || signature == null) {
			return false;
		}
		try {
			return com.razorpay.Utils.verifyWebhookSignature(body, signature, webhookSecret);
		} catch (RazorpayException e) {
			return false;
		}
	}

	/** Refunds the amount (paise) of a captured payment; returns Razorpay's refund (id, status). */
	public JSONObject refund(String razorpayPaymentId, long amountInPaise, String orderId, String reason)
			throws RazorpayException {
		JSONObject request = new JSONObject();
		request.put("amount", amountInPaise);
		request.put("speed", "normal");
		request.put("receipt", orderId);
		JSONObject notes = new JSONObject();
		notes.put("orderId", orderId);
		notes.put("reason", reason == null ? "" : reason.length() > 250 ? reason.substring(0, 250) : reason);
		request.put("notes", notes);
		return razorpayClient.payments.refund(razorpayPaymentId, request).toJson();
	}

	public String createRazorPayTrasaction(BigDecimal amount,String receiptId) throws RazorpayException {
		
		JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amount);
        //Defaulted to INR
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", receiptId);
        
        Order order = razorpayClient.orders.create(orderRequest);

        //return order id
        return order.get("id");
		
    }

}
