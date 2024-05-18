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
import com.startup.HighwayHelper.request.PasswordChangeRequest;
import com.startup.HighwayHelper.response.Response;
import com.startup.HighwayHelper.security.config.UserDetailsAuthenticationProvider;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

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




}
