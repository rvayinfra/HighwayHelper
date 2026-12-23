package com.startup.HighwayHelper.response;

import java.math.BigInteger;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonRootName("MyDetailsResponse")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MyDetailsResponse {

	String code;
	String message;
	// false -> show the "No Details Added" screen
	Boolean detailsAdded;
	// true -> an OTP was sent to details.pendingMobileNumber; call verifyMobile
	Boolean mobileVerificationRequired;
	MyDetails details;

	public MyDetailsResponse(String code, String message) {
		this.code = code;
		this.message = message;
	}

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public static class MyDetails {
		String fullName;
		String firstName;
		String lastName;
		BigInteger mobileNumber;
		boolean mobileNumberVerified;
		String email;
		String gender;
		BigInteger pendingMobileNumber;
	}
}
