package com.startup.HighwayHelper.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.startup.HighwayHelper.dto.BusinessDTO;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.UserSignUpException;
import com.startup.HighwayHelper.mongo.model.Polygon;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.mongo.service.UserDomainService;
import com.startup.HighwayHelper.request.UserSignUpRequest;
import com.startup.HighwayHelper.response.BusinessListResponse;
import com.startup.HighwayHelper.response.UserSignUpResponse;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/user")
@Slf4j
public class UserController {

	@Autowired
	UserDomainService userDomainService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@PostMapping(path = "/signup", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public UserSignUpResponse addUser(@RequestBody @Valid UserSignUpRequest userSignUpRequest)
			throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request for User Signup with name: " + userSignUpRequest.getUserName());

		try {

			// Update the password to encrypted the password
			userSignUpRequest.setPassword(passwordEncoder.encode(userSignUpRequest.getPassword()));
			userSignUpRequest.setRoles(Arrays.asList("CUSTOMER"));

			userDomainService.saveUser(userSignUpRequest);

			log.debug("User saved successfully, User :" + userSignUpRequest);

		} catch (HHDomainException e) {

			if (e.getCode().equals(HighwayHelperConstants.USERNAME_ALREADY_EXISTS_CODE)) {
				throw new UserSignUpException(e.getCode(), e.getMessage());
			} else {
				throw new HHDomainException(e.getCode(), e.getMessage());
			}

		}
		return new UserSignUpResponse(HighwayHelperConstants.HH_USER_SIGNUP_SUCCESSFUL_CODE,
				HighwayHelperConstants.HH_USER_SIGNUP_SUCCESSFUL_MESSAGE);

	}

	@Autowired
	BusinessDomainService businessDomainService;

	@GetMapping(path = "/getBusinessList")
	public BusinessListResponse getBusinessListByLocation(@RequestParam(name = "latitude") double latitude,
			@RequestParam(name = "longitude") double longitude) throws HHDomainException {
		List<BusinessDTO> businessDTOList = new ArrayList<>();
		try {
			businessDTOList = businessDomainService.findNearByBusinessesByLocation(longitude, latitude);

			return new BusinessListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, businessDTOList);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting businessList for latitude :  " + latitude + " longitude : "
					+ longitude + "with message " + e.getMessage());
			return new BusinessListResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, businessDTOList);
		}

	}
	
	@GetMapping(path = "/getBusinessListWithinShape")
	public BusinessListResponse getBusinessListWithInShape(@RequestBody Polygon locations) throws HHDomainException {
		List<BusinessDTO> businessDTOList = new ArrayList<>();
		
		try {
			businessDTOList = businessDomainService.findBusinessesWithinShape(locations.getLocations());

			return new BusinessListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, businessDTOList);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting businessList for locations :  " + locations + "with message " + e.getMessage());
			return new BusinessListResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, businessDTOList);
		}

	}

}
