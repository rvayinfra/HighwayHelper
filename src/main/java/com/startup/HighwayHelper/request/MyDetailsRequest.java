package com.startup.HighwayHelper.request;

import java.math.BigInteger;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.utils.CustomerGender;
import com.startup.HighwayHelper.validator.PhoneNumber;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Add / Edit My Details. The same body is used for the first save and for edits. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonRootName("MyDetailsRequest")
public class MyDetailsRequest {

	@NotBlank(message = "Full name should not be empty")
	@Size(max = 100, message = "Full name should be at most 100 characters")
	private String fullName;

	@NotBlank(message = "Email should not be empty")
	@Email(message = "Email is not a valid email address")
	private String email;

	// Optional: FEMALE, MALE, NON_BINARY, PREFER_NOT_TO_SAY
	private CustomerGender gender;

	// Optional. A number different from the current one is kept pending until OTP verification.
	@PhoneNumber(message = "Provided mobile number is invalid")
	private BigInteger mobileNumber;
}
