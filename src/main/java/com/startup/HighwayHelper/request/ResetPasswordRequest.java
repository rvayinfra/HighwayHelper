package com.startup.HighwayHelper.request;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ToString(exclude = { "code", "newPassword" })
@JsonRootName(value = "ResetPasswordRequest")
public class ResetPasswordRequest {

	@Schema(description = "The email address the user logs in with", example = "owner@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
	@NotBlank(message = "The username should not be null or empty")
	@Email(message = "The username supplied is not valid email address")
	String username;

	@Schema(description = "The 6 digit code from the email", example = "482913", requiredMode = Schema.RequiredMode.REQUIRED)
	@NotBlank(message = "The reset code is required")
	@Pattern(regexp = "^\\s*\\d{6}\\s*$", message = "The reset code is the 6 digits from the email")
	String code;

	@Schema(description = "At least 8 characters with a digit, a lower case and an upper case letter and one of @#$%^&+=", requiredMode = Schema.RequiredMode.REQUIRED)
	@NotBlank(message = "The new password should not be null or empty")
	@Size(min = 8, max = 50, message = "The size of new password should be more than 8")
	@Pattern(regexp = HighwayHelperConstants.HH_PASSWORD_REGEX_PATTERN, message = "Password supplied is not in specified format")
	String newPassword;
}
