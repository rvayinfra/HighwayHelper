package com.startup.HighwayHelper.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.UserSignUpException;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.mongo.service.UserDomainService;
import com.startup.HighwayHelper.request.ForgotPasswordRequest;
import com.startup.HighwayHelper.request.PasswordChangeRequest;
import com.startup.HighwayHelper.request.ResetPasswordRequest;
import com.startup.HighwayHelper.security.PasswordResetService;
import com.startup.HighwayHelper.response.Response;
import com.startup.HighwayHelper.security.config.UserDetailsAuthenticationProvider;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

/***
 * This controller will expose apis which are not specific to role
 *
 */
@RestController
@Slf4j
public class GenericController {


	@Autowired
	UserDomainService userDomainService;

	@Autowired
	UserDetailsAuthenticationProvider authProvider;
	
	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	PasswordResetService passwordResetService;

	@GetMapping(path = "/isUserNameAvailable", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response isUserNameAvailable(@RequestParam(name = "userName") String userName) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request for get UserName available " + userName);


		if(userDomainService.isUserNameTaken(userName)) {

			return new Response(HighwayHelperConstants.USERNAME_ALREADY_EXISTS_CODE, HighwayHelperConstants.USERNAME_ALREADY_EXISTS_MESSAGE);
		}
		else {

			return new Response(HighwayHelperConstants.USERNAME_NOT_FOUND_CODE, HighwayHelperConstants.USERNAME_NOT_FOUND_MESSAGE);
		}
	}


	@PostMapping(path = "/updatePassword", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response changePassword(@RequestBody @Valid PasswordChangeRequest passwordChangeRequest) throws HHDomainException {

		log.debug("Received a password change request for the username " + passwordChangeRequest.getUsername());


		try {

			UserDBObject user = authProvider.getUserWithUserNamePassword(passwordChangeRequest.getUsername(), passwordChangeRequest.getCurrentPassword());

			//Update the password
			user.setPassword(passwordEncoder.encode(passwordChangeRequest.getNewPassword()));
			
			userDomainService.updateUser(user);
			
			
			return new Response(HighwayHelperConstants.HH_PASSWORD_CHANGE_SUCCESSFUL_CODE, HighwayHelperConstants.HH_PASSWORD_CHANGE_SUCCESSFUL_MESSAGE);
			
		} catch (HHDomainException e) {
			
			return new Response(e.getCode(),e.getMessage());
		}

	}




	@Operation(summary = "Forgot password of a restaurant owner, manager, admin or super user: emails a 6 digit code, valid 10 minutes, to the user name. The answer is code 80 whether or not the account exists. Code 83 when email is not available")
	@PostMapping(path = "/forgotPassword", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response forgotPassword(@RequestBody @Valid ForgotPasswordRequest request) {
		log.debug("Received a forgot password request");
		return passwordResetService.requestReset(request.getUsername());
	}

	@Operation(summary = "Sets a new password with the code from /forgotPassword. Code 81 on success; 82 when the code is wrong, expired or used 5 times wrongly (request a new one)")
	@PostMapping(path = "/resetPassword", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response resetPassword(@RequestBody @Valid ResetPasswordRequest request) {
		log.debug("Received a reset password request");
		return passwordResetService.resetPassword(request.getUsername(), request.getCode().trim(), request.getNewPassword());
	}

}
