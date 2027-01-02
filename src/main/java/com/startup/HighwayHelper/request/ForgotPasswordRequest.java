package com.startup.HighwayHelper.request;

import com.fasterxml.jackson.annotation.JsonRootName;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonRootName(value = "ForgotPasswordRequest")
public class ForgotPasswordRequest {

	@Schema(description = "The email address the user logs in with", example = "owner@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
	@NotBlank(message = "The username should not be null or empty")
	@Email(message = "The username supplied is not valid email address")
	String username;
}
