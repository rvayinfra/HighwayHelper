package com.startup.HighwayHelper.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.razorpay.RazorpayClient;
import lombok.extern.slf4j.Slf4j;

@Configuration
@Slf4j
public class RazorPayConfig {

	
	@Value("${razorpay.keyid}")
	String keyId;
	
	@Value("${razorpay.secret}")
	String secret;
	
	@Bean(name = "razorpayClient")
	public RazorpayClient razorpayClientBean() {

		try {
			log.debug("Initializing Razorpay Client");
			return new RazorpayClient(keyId, secret);

		} catch (Exception e) {
			throw new RuntimeException("Exception occured in AWS S3 Bucket Client intializing class " + e);
		}
	}
	
}
