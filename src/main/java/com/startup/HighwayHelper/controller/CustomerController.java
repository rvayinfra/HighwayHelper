package com.startup.HighwayHelper.controller;

import java.io.IOException;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.google.maps.errors.ApiException;
import com.startup.HighwayHelper.dto.BusinessDTO;
import com.startup.HighwayHelper.dto.OrderDTO;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.UserSignUpException;
import com.startup.HighwayHelper.maps.GDMService;
//import com.startup.HighwayHelper.maps.GMServices;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.CustomerDBObject;
import com.startup.HighwayHelper.mongo.model.GetBusinessListRequest;
import com.startup.HighwayHelper.mongo.model.Location;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.mongo.service.CustomerDomainService;
import com.startup.HighwayHelper.mongo.service.OrderDomainService;
import com.startup.HighwayHelper.request.CustomerSignUpRequest;
import com.startup.HighwayHelper.response.BusinessListResponse;
import com.startup.HighwayHelper.response.CustomerSignInResponse;
import com.startup.HighwayHelper.response.CustomerSignUpResponse;
import com.startup.HighwayHelper.service.CustomerAuthService;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.JWTUtils;
import com.startup.HighwayHelper.utils.Roles;
import com.startup.HighwayHelper.validator.PhoneNumber;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/customer")
@Slf4j
public class CustomerController {

	@Autowired
	CustomerDomainService customerDomainService;

	@Autowired
	CustomerAuthService customerAuthService;

	@Autowired
	BusinessDomainService businessDomainService;
	
	@Autowired
	OrderDomainService orderDomainService;

//	@Autowired
//	GMServices gmServices;
	
	@Autowired
	GDMService gdmServices;
	
	@Autowired
	JWTUtils jwtUtils;

	@Operation(summary = "Should be called to create a customer. This api would trigger an otp which has to be validated in consequtive call  to validate otp api")
	@PostMapping(path = "/signup", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public CustomerSignUpResponse addUser(@RequestBody @Valid CustomerSignUpRequest customerSignUpRequest)
			throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request for cusstomer signup with mobile number: "
				+ customerSignUpRequest.getMobileNumber());

		CustomerDBObject cd = null;
		// Create a random device id for the device
		String deviceId = UUID.randomUUID().toString();

		try {

			// Adding the role as customer in the database
			customerSignUpRequest.setRoles(Arrays.asList(Roles.CUSTOMER.toString()));
			customerSignUpRequest.setDeviceId(deviceId);
			cd = customerDomainService.saveCustomer(customerSignUpRequest);

			log.debug("Customer saved successfully, Customer :" + customerSignUpRequest);

			// ?? Twilio call to send OTP.May be the id returned from twilio should be
			// stored in a seperate collection with user id and device id

		} catch (HHDomainException e) {

			if (e.getCode().equals(HighwayHelperConstants.MOBILE_NUMBER_ALREADY_EXISTS_CODE)) {
				throw new UserSignUpException(e.getCode(), e.getMessage());
			} else {
				throw new HHDomainException(e.getCode(), e.getMessage());
			}

		}
		CustomerSignUpResponse response = new CustomerSignUpResponse(HighwayHelperConstants.OTP_SEND_SUCCESSFULLY_CODE,
				HighwayHelperConstants.OTP_SEND_SUCCESSFULLY_CODE_MESSAGE);
		response.setUserId(cd.getId());
		response.setDeviceId(deviceId);
		return response;
	}

	@GetMapping(path = "/login", produces = MediaType.APPLICATION_JSON_VALUE)
	public CustomerSignInResponse login(@RequestParam @PhoneNumber BigInteger mobileNumber)
			throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request for customer signin with mobile number: " + mobileNumber);

		CustomerDBObject cd = null;

		try {

			cd = customerDomainService.findByMobileNumber(mobileNumber);

			// ?? Twilio call to send OTP.May be the id returned from twilio should be
			// stored in a seperate collection with user id and device id

		} catch (HHDomainException e) {

			if (e.getCode().equals(HighwayHelperConstants.CUSTOMER_NOT_FOUND_CODE)) {
				throw new UserSignUpException(e.getCode(), e.getMessage());
			} else {
				throw new HHDomainException(e.getCode(), e.getMessage());
			}

		}
		CustomerSignInResponse response = new CustomerSignInResponse(HighwayHelperConstants.OTP_SEND_SUCCESSFULLY_CODE,
				HighwayHelperConstants.OTP_SEND_SUCCESSFULLY_CODE_MESSAGE);
		response.setUserId(cd.getId());
		response.setDeviceId(cd.getDeviceId());

		return response;
	}

	@Operation(summary = "Should be called to validate the otp which is sent over message")
	@PostMapping(path = "/validateOtp", produces = MediaType.APPLICATION_JSON_VALUE)
	public CustomerSignUpResponse validateOtp(@RequestParam String userId, @RequestParam String otp)
			throws UserSignUpException, HHDomainException {

		log.info("Received a valid request for verify otp for user ID : " + userId);

		CustomerDBObject cd = null;
		CustomerSignUpResponse response = new CustomerSignUpResponse();

		try {

			// Fetch the user details with the id
			cd = customerDomainService.findCustomerById(userId);

			// ?? Fetch the collection which stores the otp id along with the user id

			// ?? Invoke twilio to validate whether the otp sent is valid
			if (validateOtpWithTwilio(otp, otp)) {

				response.setCode(HighwayHelperConstants.OTP_VERIFIED_SUCCESSFULLY_CODE);
				response.setMessage(HighwayHelperConstants.OTP_VERIFIED_SUCCESSFULLY_CODE_MESSAGE);

				// Update the status of otp verified as true
				cd.setMobileNumberVerified(Boolean.TRUE);
				customerDomainService.updateCustomer(cd);

			} else {

				response.setCode(HighwayHelperConstants.OTP_VERIFICATION_FAILED_CODE);
				response.setMessage(HighwayHelperConstants.OTP_VERIFICATION_FAILED_MESSAGE);
			}

		} catch (HHDomainException e) {

			throw new HHDomainException(e.getCode(), e.getMessage());
		}
		response.setUserId(cd.getId());
		response.setDeviceId(cd.getDeviceId());
		response.setUserName(cd.getFirstName());
		return response;
	}

	@GetMapping(path = "/fetchToken", produces = MediaType.APPLICATION_JSON_VALUE)
	public Object login(@RequestParam String userId, @RequestParam String deviceId) {

		return customerAuthService.processLogin(userId, deviceId);
	}

	@GetMapping(path = "/getBusinessList")
	public BusinessListResponse getBusinessListByLocation(@RequestParam(name = "latitude") double latitude,
			@RequestParam(name = "longitude") double longitude) throws HHDomainException {
		List<BusinessDTO> businessDTOList = new ArrayList<>();
		try {
			businessDTOList = businessDomainService.findNearByBusinessesByLocation(longitude, latitude);

			// Hide closed businesses; the running-order business is added back below
			businessDTOList = filterOpenBusinesses(businessDTOList);

			businessDTOList = includeBusinessOfRunningOrder(businessDTOList, jwtUtils.getUserDetailsFromContext().getUserId());

			return new BusinessListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, businessDTOList);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting businessList for latitude :  " + latitude + " longitude : "
					+ longitude + "with message " + e.getMessage());
			return new BusinessListResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, businessDTOList);
		}

	}

	@Operation(summary = "The restraunts would be returned by taking origin and destination with boundary points should be considered as Edges of polygon. Edges of polygon should be given in clockwise direction and first and last points should be same so the polygon is closed.")
	@PostMapping(path = "/getBusinessListWithinShape")
	public BusinessListResponse getBusinessListWithInShape(@RequestBody GetBusinessListRequest request)
			throws HHDomainException, ApiException, InterruptedException, IOException {

		try {
			//Edges of polygon should be given in clockwise direction and first and last points should be same so the polygon is closed.
			List<BusinessDTO> businessDTOList = businessDomainService.findBusinessesWithinShape(request.getBoundaries());

			List<Location> locList = new ArrayList<>();
			boolean routeFilterApplied = false;
			try {
				locList = gdmServices.getNearbyLocations(businessDTOList.stream().map((business) -> business.getAddress().getLocation()).toList(),request.getOrigin(), request.getDestination());
				routeFilterApplied = true;
			} catch (Exception e) {
				log.error("Route filtering failed, returning businesses within the shape: " + e.getMessage());
			}
			System.out.println("locList: "+ locList);
			// Commenting this untill we fix the issue noticed with the implementation of Google matrix api
			//Filters out locations with the help of google maps with on the way calculator

//			List<Distance> filteredLocations = gmServices.filterPointsOnTheWay(request.getOrigin(), request.getDestination(),
//					businessDTOList.stream().map((business) -> business.getAddress().getLocation()).toList());
//			System.out.println("filteredLocations : "+filteredLocations);
			List<BusinessDTO> filteredBusinessList = new ArrayList<>();
					
			locList.stream().forEach( (location) -> {
				System.out.println("location: "+location);
				businessDTOList.stream().forEach(business  -> {
					Location busnLoc=business.getAddress().getLocation();
					System.out.println("busnLoc: "+busnLoc);
					if(location.equals(busnLoc)) {
						//Now the filtered locations are filtered with businesses
						filteredBusinessList.add(business);
					}
				});
			});
			
			// Use the route-filtered list; fall back to the full shape list only if route filtering failed
			List<BusinessDTO> openBusinessList = filterOpenBusinesses(
					routeFilterApplied ? filteredBusinessList : businessDTOList);

			List<BusinessDTO> updatedfilteredBusinessList = includeBusinessOfRunningOrder(openBusinessList, jwtUtils.getUserDetailsFromContext().getUserId());
			
			return new BusinessListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, updatedfilteredBusinessList);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting businessList for locations :  " + request.getBoundaries()
					+ "with message " + e.getMessage());
			return new BusinessListResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, Arrays.asList());
		}

	}

	private boolean validateOtpWithTwilio(String otpId, String otp) {

		// ?? This has to be replaced with the real logic of twilio call for otp
		// verification
		return true;
	}
	

	/**
	 * Customers only see businesses that passed both approval levels (so never
	 * pending or rejected ones) and are open right now.
	 */
	private List<BusinessDTO> filterOpenBusinesses(List<BusinessDTO> businessList) {
		// Mutable list, as includeBusinessOfRunningOrder may add to it
		return businessList.stream()
				.filter(b -> HighwayHelperConstants.APPROVED.equalsIgnoreCase(b.getApprovalStatus())
						&& HighwayHelperConstants.APPROVED.equalsIgnoreCase(b.getSecondLevelApprovalStatus()))
				.filter(b -> Boolean.TRUE.equals(b.getIsOpenNow()))
				.collect(Collectors.toCollection(ArrayList::new));
	}

	private List<BusinessDTO> includeBusinessOfRunningOrder(List<BusinessDTO> businessList, String customerId) {

	    try {
	        OrderDTO runningOrder = orderDomainService.findRunningOrderByCustomerID(customerId);

	        if (runningOrder != null && runningOrder.getBusinessId() != null && customerId != null) {

	            String businessId = runningOrder.getBusinessId();

	            BusinessDBObject business = businessDomainService.findBusinessbyId(businessId);
	            if (business != null) {
	                BusinessDTO dto = businessDomainService.transformToBusinessDTO(business);

	                // avoid duplicates
	                boolean alreadyPresent = businessList.stream()
	                        .anyMatch(b -> b.getId().equals(dto.getId()));

	                if (!alreadyPresent) {
	                    businessList.add(dto);
	                }
	            }
	        }
	    } catch (HHDomainException e) {
	        log.error("Exception occurred while getting business for running order of customer {}: {}",
	                  customerId, e.getMessage());
	    }

	    return businessList;
	}

}
