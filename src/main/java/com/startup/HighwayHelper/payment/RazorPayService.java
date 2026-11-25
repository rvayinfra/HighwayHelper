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
