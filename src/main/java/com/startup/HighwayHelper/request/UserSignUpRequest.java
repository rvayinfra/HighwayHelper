package com.startup.HighwayHelper.request;

import java.math.BigInteger;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.validator.PastDateString;
import com.startup.HighwayHelper.validator.PhoneNumber;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ToString
@JsonRootName(value = "UserSignUpRequest")
public class UserSignUpRequest {
    
	@NotBlank(message ="The username should not be null or empty")
	@NotNull(message ="The username should not be null or empty")
	@Email(message = "The username supplied is not valid email address")
	private String userName;
	
	@NotBlank(message ="The password should not be null or empty")
	@NotNull(message ="The password should not be null or empty")
	@Size(min=8, max=50 , message= "The size of password should be more than 8")
 	@Pattern(regexp = HighwayHelperConstants.HH_PASSWORD_REGEX_PATTERN , message = "Password supplied is not in specified format")
	private String password;
	
	@NotBlank(message ="The Firstname should not be null or empty")
	@NotNull(message ="The Firstname should not be null or empty")
	private String firstName;
	
	private String lastName;

	@NotNull(message ="Mobile number should not be null or empty")
	@PhoneNumber(message = "Provided mobile number is invalid")
	private BigInteger mobileNumber;
	
	private String address;
	
	@NotBlank(message ="The gender should not be null or empty")
	@NotNull(message ="The Gender should not be null or empty")
	private String gender;
	
	@NotBlank(message ="The DOB should not be null or empty")
	@NotNull(message ="The DOB should not be null or empty")
	@PastDateString(message="The DOB provided is future date or not in specified format" , pattern = "YYYY-DD-MM")
	private String dateOfBirth;
	
	private List<String> roles;
	
	private String businessType;
	
	private String region;
	
	private String businessId;
	
}
