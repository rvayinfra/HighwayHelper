package com.startup.HighwayHelper.twilio;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.twilio.Twilio;
import com.twilio.rest.verify.v2.service.Verification;
import com.twilio.rest.verify.v2.service.VerificationCheck;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

//@Service
@Slf4j
public class TwilioService {

	@Value("${TWILIO_ACCOUNT_SID}")
	String twiloAccountSID;

	@Value("${TWILIO_AUTH_TOKEN}")
	String twiloAuthToken;

	@PostConstruct
	public void init() {

		Twilio.init(twiloAccountSID, twiloAuthToken);
	}

	public String sendOtp(String phoneNumber) {

		try {

			Verification verification = Verification.creator("VAXXXXXXXXXX", // this is your verification sid
					phoneNumber, // this is your Twilio verified recipient phone number
					"sms") // this is your channel type
					.create();
			System.out.println(verification.getStatus());
			log.info("OTP has been successfully generated, and awaits your verification {}", LocalDateTime.now());
			return "Successfully Sent";

		} catch (Exception e) {
			log.error("Exception occcured while sending request to twilio");
			return "Failed";
		}

	}

	public String verifyUserOTP(String phoneNumber, String code) throws Exception {

		try {

			VerificationCheck verificationCheck = VerificationCheck.creator("VAXXXXXXXXXX").setTo(phoneNumber)
					.setCode(code).create();

			System.out.println(verificationCheck.getStatus());

		} catch (Exception e) {
			return "Verification failed";
		}
		return "This user's verification has been completed successfully";
	}

}
