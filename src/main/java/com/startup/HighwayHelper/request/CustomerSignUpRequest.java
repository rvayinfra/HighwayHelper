package com.startup.HighwayHelper.request;

import java.math.BigInteger;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.validator.PastDateString;
import com.startup.HighwayHelper.validator.PhoneNumber;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ToString
@JsonRootName(value = "CustomerSignUpRequest")
public class CustomerSignUpRequest {
    
	@Email(message = "The username supplied is not valid email address")
	private String email;
	
	@NotBlank(message ="The Firstname should not be null or empty")
	@NotNull(message ="The Firstname should not be null or empty")
	private String firstName;
	
	private String lastName;

	@PhoneNumber(message = "Provided mobile number is invalid")
	private BigInteger mobileNumber;
	
	@NotBlank(message ="The DOB should not be null or empty")
	@NotNull(message ="The DOB should not be null or empty")
	@PastDateString(message="The DOB provided is future date or not in specified format" , pattern = "YYYY-DD-MM")
	private String dateOfBirth;
	
	@JsonIgnore
	private List<String> roles;
	
	@JsonIgnore
	private String deviceId;
	
}
