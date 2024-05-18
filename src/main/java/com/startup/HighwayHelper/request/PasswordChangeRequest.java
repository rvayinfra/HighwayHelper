package com.startup.HighwayHelper.request;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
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
@JsonRootName(value = "PasswordChangeRequest")
public class PasswordChangeRequest {
	
	
	@NotBlank(message ="The username should not be null or empty")
	@NotNull(message ="The username should not be null or empty")
	@Email(message = "The username supplied is not valid email address")
	String username;
	
	@NotBlank(message ="The current password should not be null or empty")
	@NotNull(message ="The current password should not be null or empty")
	@Size(min=8, max=50 , message= "The size of password should be more than 8")
	@Pattern(regexp = HighwayHelperConstants.HH_PASSWORD_REGEX_PATTERN , message = "Password supplied is not in specified format")
	String currentPassword;
	
	
	@NotBlank(message ="The new password should not be null or empty")
	@NotNull(message ="The new password should not be null or empty")
	@Size(min=8, max=50 , message= "The size of new password should be more than 8")
	@Pattern(regexp = HighwayHelperConstants.HH_PASSWORD_REGEX_PATTERN , message = "Password supplied is not in specified format")
	String newPassword;
}
