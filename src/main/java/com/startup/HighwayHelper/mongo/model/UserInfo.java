package com.startup.HighwayHelper.mongo.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UserInfo {
	
	@NotBlank(message ="The name should not be null or empty")
	@NotNull(message ="The mobileNo should not be null or empty")
	private String name;
	
	@NotBlank(message ="The mobileNo should not be null or empty")
	@NotNull(message ="The mobileNo should not be null or empty")
	@Pattern(regexp = "^[6-9]\\d{9}$" , message = "phoneNo supplied is not valid")
	private String mobileNo;
	
	@NotBlank(message = "Email is mandatory")
    @Email(message = "Email should be valid")
	private String emailId;
	
}
