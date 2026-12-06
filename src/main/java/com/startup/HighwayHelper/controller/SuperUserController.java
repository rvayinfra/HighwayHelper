package com.startup.HighwayHelper.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.UserSignUpException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.CustomerDBObject;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.mongo.service.CustomerDomainService;
import com.startup.HighwayHelper.mongo.service.UserDomainService;
import com.startup.HighwayHelper.request.UserSignUpRequest;
import com.startup.HighwayHelper.response.BusinessUserListResponse;
import com.startup.HighwayHelper.response.RelinkBusinessUsersResponse;
import com.startup.HighwayHelper.response.UserSignUpResponse;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.Roles;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

/***
 * 
 *Responsible to add admins to the system
 */
@RestController
@RequestMapping("/superUser")
@Slf4j
@PreAuthorize("hasAuthority('SCOPE_SUPERUSER')")
public class SuperUserController {
	
	@Autowired
	UserDomainService userDomainService;

	@Autowired
	BusinessDomainService businessDomainService;

	@Autowired
	private PasswordEncoder passwordEncoder;
	
	@PostMapping(path = "/addAdmin", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public UserSignUpResponse addUser(@RequestBody @Valid UserSignUpRequest userSignUpRequest) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request for admin Signup with name: " + userSignUpRequest.getUserName());
		
		try {
			
			//Update the password to encrypted the password
			userSignUpRequest.setPassword(passwordEncoder.encode(userSignUpRequest.getPassword()));
			userSignUpRequest.setRoles(Arrays.asList(Roles.ADMIN.name()));
			
			userDomainService.saveUser(userSignUpRequest);
			
			log.debug("Admin saved successfully, User :" + userSignUpRequest);
			
		} catch (HHDomainException e) {

			if(e.getCode().equals(HighwayHelperConstants.USERNAME_ALREADY_EXISTS_CODE)) {
				throw new UserSignUpException(e.getCode(), e.getMessage());
			}
			else {
				throw new HHDomainException(e.getCode(), e.getMessage());
			}
			
		}
		return new UserSignUpResponse(HighwayHelperConstants.HH_USER_SIGNUP_SUCCESSFUL_CODE, HighwayHelperConstants.HH_USER_SIGNUP_SUCCESSFUL_MESSAGE);

	}
	
	/***
	 * Repair: adds every restaurant owner/manager to the businessUsers list of the
	 * business in their businessId. Safe to run more than once.
	 */
	@PostMapping(path = "/relinkBusinessUsers", produces = MediaType.APPLICATION_JSON_VALUE)
	public RelinkBusinessUsersResponse relinkBusinessUsers() throws HHDomainException {

		List<UserDBObject> users = userDomainService
				.findUserByRoles(Arrays.asList(Roles.RESTAURANT_OWNER.name(), Roles.RESTAURANT_MANAGER.name()));
		List<RelinkBusinessUsersResponse.Result> results = new ArrayList<>();
		int linked = 0, alreadyLinked = 0, failed = 0;

		for (UserDBObject user : users) {
			String businessId = user.getBusinessId();
			String status;
			if (businessId == null || businessId.isBlank()) {
				status = "NO_BUSINESS_ID";
				failed++;
			} else {
				BusinessDBObject business = businessDomainService.findBusinessbyId(businessId);
				if (business == null) {
					status = "BUSINESS_NOT_FOUND";
					failed++;
				} else if (business.getBusinessUsers() != null && business.getBusinessUsers().contains(user.getId())) {
					status = "ALREADY_LINKED";
					alreadyLinked++;
				} else {
					businessDomainService.addBusinessUser(businessId, user.getId());
					status = "LINKED";
					linked++;
				}
			}
			log.info("relinkBusinessUsers user " + user.getId() + " business " + businessId + ": " + status);
			results.add(new RelinkBusinessUsersResponse.Result(user.getId(), businessId, status));
		}
		return new RelinkBusinessUsersResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, linked, alreadyLinked,
				failed, results);
	}

	@GetMapping(path = "/getAdminList")
	public BusinessUserListResponse getAdminList() throws HHDomainException {
		List<UserDBObject> businessUsersList = new ArrayList<>();
		try {
			List<String> roles = Arrays.asList(Roles.ADMIN.name());
			businessUsersList = userDomainService.findUserByRoles(roles);
			businessUsersList.forEach(user -> user.setPassword(null));
			return new BusinessUserListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, businessUsersList);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting businessUserList with message " + e.getMessage());
			return new BusinessUserListResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, businessUsersList);
		}

	}
	
	
	@Autowired
	CustomerDomainService customerDomainService;
	
	@GetMapping(path = "/getCustomersList")
	public List<CustomerDBObject> getCustomersList() throws HHDomainException {
		List<CustomerDBObject> customersList = new ArrayList<>();
		try {
			
			customersList = customerDomainService.findAll();
			

		} catch (HHDomainException e) {
			log.error("Exception occured while getting customer list with message " + e.getMessage());
			return new ArrayList<>();
		}
		return customersList;

	}
	
}
