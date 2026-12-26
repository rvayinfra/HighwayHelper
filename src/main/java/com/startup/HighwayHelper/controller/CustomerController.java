package com.startup.HighwayHelper.controller;

import java.io.IOException;
import java.math.BigInteger;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
import com.startup.HighwayHelper.request.MyDetailsRequest;
import com.startup.HighwayHelper.response.MyDetailsResponse;
import com.startup.HighwayHelper.response.MyOrdersResponse;
import com.startup.HighwayHelper.response.Response;
import com.startup.HighwayHelper.response.RestaurantsVisitedResponse;
import com.startup.HighwayHelper.utils.CustomerOrderUtils;
import com.startup.HighwayHelper.utils.MyDetailsUtils;
import com.startup.HighwayHelper.response.BusinessListResponse;
import com.startup.HighwayHelper.response.CustomerSignInResponse;
import com.startup.HighwayHelper.response.CustomerSignUpResponse;
import com.startup.HighwayHelper.response.MenuItemList;
import com.startup.HighwayHelper.response.MenuListResonse;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;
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

	@Operation(summary = "The restraunts would be returned by taking origin and destination with boundary points should be considered as Edges of polygon. Edges of polygon should be given in clockwise direction and first and last points should be same so the polygon is closed. Each restaurant on the route is judged at the customer's arrival there (time used + drive time from origin, worked out by the server): it is returned only when it is open now, reached within 2 hours, open on arrival and serves at least one item then (each for 15 minutes after arrival). Responses carry estimatedArrivalTime, travelMinutes, isOpenAtArrival and orderBy (latest time to order), nearest first. Optional currentTime (ISO-8601 with offset) is the time used; the server time when it is missing.")
	@PostMapping(path = "/getBusinessListWithinShape")
	public BusinessListResponse getBusinessListWithInShape(@RequestBody GetBusinessListRequest request)
			throws HHDomainException, ApiException, InterruptedException, IOException {

		try {
			ZonedDateTime time = toBusinessTime(request.getCurrentTime());
			//Edges of polygon should be given in clockwise direction and first and last points should be same so the polygon is closed.
			List<BusinessDBObject> inShape = businessDomainService.findBusinessObjectsWithinShape(request.getBoundaries());

			// Restaurants within 2 KM of the route, with the drive time to each from the origin
			Map<Location, Long> travelSeconds = null;
			try {
				travelSeconds = gdmServices.getNearbyLocationsWithTimes(
						inShape.stream().map(BusinessDomainService::locationOf).toList(), request.getOrigin(),
						request.getDestination());
			} catch (Exception e) {
				log.error("Route filtering failed, returning businesses within the shape: " + e.getMessage());
			}

			// Each restaurant is judged at the customer's arrival there (see transformForArrival).
			// Without the route (Google failed) every restaurant in the shape is judged at the time used.
			List<BusinessDTO> onTheWay = new ArrayList<>();
			for (BusinessDBObject business : inShape) {
				Location location = BusinessDomainService.locationOf(business);
				if (travelSeconds != null && !travelSeconds.containsKey(location)) {
					continue;
				}
				onTheWay.add(businessDomainService.transformForArrival(business, time,
						travelSeconds == null ? null : travelSeconds.get(location)));
			}
			// Nearest first along the route
			onTheWay.sort(java.util.Comparator.comparing(
					(BusinessDTO d) -> d.getTravelMinutes() == null ? Long.MAX_VALUE : d.getTravelMinutes()));
			List<BusinessDTO> openBusinessList = filterOpenBusinesses(onTheWay);

			List<BusinessDTO> updatedfilteredBusinessList = includeBusinessOfRunningOrder(openBusinessList, jwtUtils.getUserDetailsFromContext().getUserId());
			
			return new BusinessListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, updatedfilteredBusinessList);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting businessList for locations :  " + request.getBoundaries()
					+ "with message " + e.getMessage());
			return new BusinessListResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, Arrays.asList());
		}

	}

	@Operation(summary = "Customer app menu, grouped by category. With latitude and longitude (the customer's location) the server works out the drive time and lists only the items served when the customer arrives and for 15 minutes after, with estimatedArrivalTime, travelMinutes, isOpenAtArrival and orderBy; empty when the restaurant is closed now, closed on arrival, or more than 2 hours away. Without them, the items that can be ordered at the time. Optional currentTime (ISO-8601 with offset, '+' URL-encoded as %2B) is the time used; the server time when missing.")
	@PreAuthorize("hasAnyAuthority('SCOPE_CUSTOMER','SCOPE_ADMIN','SCOPE_SUPERUSER')")
	@GetMapping(path = "/getMenuList/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public MenuListResonse getCustomerMenuList(@PathVariable String businessId,
			@RequestParam(name = "currentTime", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime currentTime,
			@RequestParam(name = "latitude", required = false) Double latitude,
			@RequestParam(name = "longitude", required = false) Double longitude)
			throws HHDomainException {

		log.debug("Received a request to get customer menu for business: " + businessId);
		BusinessDBObject business = businessDomainService.findBusinessbyId(businessId);
		// Customers never see deleted or not fully approved restaurants
		if (business == null || !HighwayHelperConstants.APPROVED.equalsIgnoreCase(business.getApprovalStatus())
				|| !HighwayHelperConstants.APPROVED.equalsIgnoreCase(business.getSecondLevelApprovalStatus())) {
			return new MenuListResonse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId, null,
					HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
		}
		ZonedDateTime time = toBusinessTime(currentTime);
		MenuItemList menu;
		if (latitude != null && longitude != null) {
			// Ordering ahead: list the items served when the customer gets there
			long travel = 0;
			try {
				travel = gdmServices.travelSeconds(new Location(latitude, longitude),
						BusinessDomainService.locationOf(business));
			} catch (Exception e) {
				log.error("Drive time to business " + businessId + " failed, using the time now: " + e.getMessage());
			}
			menu = businessDomainService.buildCustomerMenuForArrival(business, time, travel);
		} else {
			menu = businessDomainService.buildCustomerMenu(business, time);
		}
		return new MenuListResonse(HighwayHelperConstants.HH_MENU_RETRIEVED_SUCCESSFUL_CODE, businessId, menu,
				HighwayHelperConstants.HH_MENU_RETRIEVED_SUCCESSFUL_MESSAGE);
	}

	/** The customer's time in the business time zone, or now when not given. */
	private ZonedDateTime toBusinessTime(OffsetDateTime currentTime) {
		return currentTime == null ? ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE)
				: currentTime.atZoneSameInstant(OperatingHoursUtils.BUSINESS_ZONE);
	}

	@PreAuthorize("hasAuthority('SCOPE_CUSTOMER')")
	@Operation(summary = "My Details of the logged in customer. detailsAdded false means the app shows 'No Details Added'")
	@GetMapping(path = "/myDetails", produces = MediaType.APPLICATION_JSON_VALUE)
	public MyDetailsResponse getMyDetails() {

		CustomerDBObject customer;
		try {
			customer = customerDomainService.findCustomerById(jwtUtils.getUserDetailsFromContext().getUserId());
		} catch (HHDomainException e) {
			return new MyDetailsResponse(e.getCode(), e.getMessage());
		}
		boolean added = MyDetailsUtils.hasDetails(customer);
		MyDetailsResponse response = new MyDetailsResponse(HighwayHelperConstants.HH_MY_DETAILS_RETRIEVED_CODE,
				added ? HighwayHelperConstants.HH_MY_DETAILS_RETRIEVED_MESSAGE
						: HighwayHelperConstants.HH_MY_DETAILS_EMPTY_MESSAGE);
		response.setDetailsAdded(added);
		// The login number is shown even before details are added (Add My Details pre-fills it)
		response.setDetails(MyDetailsUtils.toDetails(customer));
		return response;
	}

	@PreAuthorize("hasAuthority('SCOPE_CUSTOMER')")
	@Operation(summary = "Add or edit My Details. A new mobile number is kept pending and an OTP is sent to it; call /myDetails/verifyMobile to switch")
	@PutMapping(path = "/myDetails", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public MyDetailsResponse saveMyDetails(@RequestBody @Valid MyDetailsRequest request) {

		try {
			CustomerDBObject customer = customerDomainService
					.findCustomerById(jwtUtils.getUserDetailsFromContext().getUserId());
			boolean firstSave = !MyDetailsUtils.hasDetails(customer);
			boolean mobileChange = MyDetailsUtils.isMobileChange(customer, request.getMobileNumber());

			// Refuse the whole save, so the customer can correct the number and try again
			if (mobileChange && isMobileNumberUsedByOther(request.getMobileNumber(), customer.getId())) {
				return new MyDetailsResponse(HighwayHelperConstants.MOBILE_NUMBER_ALREADY_EXISTS_CODE,
						HighwayHelperConstants.HH_MOBILE_NUMBER_IN_USE_MESSAGE);
			}

			MyDetailsUtils.applyDetails(customer, request);
			// Sending the current number (or none) cancels an earlier, unverified change
			customer.setPendingMobileNumber(mobileChange ? request.getMobileNumber() : null);
			customer.setUpdatedDate(new java.util.Date());
			customerDomainService.updateCustomer(customer);

			if (mobileChange) {
				// ?? Twilio call to send the OTP to the new number (same placeholder as signup)
				log.info("OTP requested for mobile number change of customer " + customer.getId());
			}

			MyDetailsResponse response = firstSave
					? new MyDetailsResponse(HighwayHelperConstants.HH_MY_DETAILS_SAVED_CODE,
							HighwayHelperConstants.HH_MY_DETAILS_SAVED_MESSAGE)
					: new MyDetailsResponse(HighwayHelperConstants.HH_MY_DETAILS_UPDATED_CODE,
							HighwayHelperConstants.HH_MY_DETAILS_UPDATED_MESSAGE);
			if (mobileChange) {
				response.setMessage(response.getMessage() + HighwayHelperConstants.HH_MOBILE_OTP_SENT_MESSAGE);
			}
			response.setDetailsAdded(true);
			response.setMobileVerificationRequired(mobileChange);
			response.setDetails(MyDetailsUtils.toDetails(customer));
			return response;

		} catch (HHDomainException e) {
			return new MyDetailsResponse(e.getCode(), e.getMessage());
		}
	}

	@PreAuthorize("hasAuthority('SCOPE_CUSTOMER')")
	@Operation(summary = "Verify the OTP sent to the pending mobile number; on success it becomes the customer's mobile number")
	@PostMapping(path = "/myDetails/verifyMobile", produces = MediaType.APPLICATION_JSON_VALUE)
	public MyDetailsResponse verifyMobileChange(@RequestParam String otp) {

		try {
			CustomerDBObject customer = customerDomainService
					.findCustomerById(jwtUtils.getUserDetailsFromContext().getUserId());
			BigInteger pending = customer.getPendingMobileNumber();

			if (pending == null) {
				return new MyDetailsResponse(HighwayHelperConstants.HH_NO_PENDING_MOBILE_CODE,
						HighwayHelperConstants.HH_NO_PENDING_MOBILE_MESSAGE);
			}
			if (!validateOtpWithTwilio(otp, otp)) {
				return new MyDetailsResponse(HighwayHelperConstants.OTP_VERIFICATION_FAILED_CODE,
						HighwayHelperConstants.OTP_VERIFICATION_FAILED_MESSAGE);
			}
			// Someone may have signed up with the number since it was requested
			if (isMobileNumberUsedByOther(pending, customer.getId())) {
				return new MyDetailsResponse(HighwayHelperConstants.MOBILE_NUMBER_ALREADY_EXISTS_CODE,
						HighwayHelperConstants.HH_MOBILE_NUMBER_IN_USE_MESSAGE);
			}

			customer.setMobileNumber(pending);
			customer.setMobileNumberVerified(true);
			customer.setPendingMobileNumber(null);
			customer.setUpdatedDate(new java.util.Date());
			customerDomainService.updateCustomer(customer);

			MyDetailsResponse response = new MyDetailsResponse(HighwayHelperConstants.HH_MOBILE_NUMBER_UPDATED_CODE,
					HighwayHelperConstants.HH_MOBILE_NUMBER_UPDATED_MESSAGE);
			response.setDetailsAdded(MyDetailsUtils.hasDetails(customer));
			response.setDetails(MyDetailsUtils.toDetails(customer));
			return response;

		} catch (HHDomainException e) {
			// A unique index on mobileNumber surfaces here as code 30
			return new MyDetailsResponse(e.getCode(), e.getMessage());
		}
	}

	@PreAuthorize("hasAuthority('SCOPE_CUSTOMER')")
	@Operation(summary = "Clears name, email and gender (and any pending mobile change). The account, login number and orders stay")
	@DeleteMapping(path = "/myDetails", produces = MediaType.APPLICATION_JSON_VALUE)
	public MyDetailsResponse deleteMyDetails() {

		try {
			CustomerDBObject customer = customerDomainService
					.findCustomerById(jwtUtils.getUserDetailsFromContext().getUserId());
			customer.setFirstName(null);
			customer.setLastName(null);
			customer.setEmail(null);
			customer.setGender(null);
			customer.setPendingMobileNumber(null);
			customer.setUpdatedDate(new java.util.Date());
			customerDomainService.updateCustomer(customer);

			MyDetailsResponse response = new MyDetailsResponse(HighwayHelperConstants.HH_MY_DETAILS_DELETED_CODE,
					HighwayHelperConstants.HH_MY_DETAILS_DELETED_MESSAGE);
			response.setDetailsAdded(false);
			response.setDetails(MyDetailsUtils.toDetails(customer));
			return response;
		} catch (HHDomainException e) {
			return new MyDetailsResponse(e.getCode(), e.getMessage());
		}
	}

	@PreAuthorize("hasAuthority('SCOPE_CUSTOMER')")
	@Operation(summary = "Deletes the customer account. Refused while an order is active. Orders are kept for the restaurants with the customer name replaced")
	@DeleteMapping(path = "/account", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response deleteAccount() {

		try {
			String customerId = jwtUtils.getUserDetailsFromContext().getUserId();
			// Fails with code 31 if the account is already gone
			customerDomainService.findCustomerById(customerId);

			List<OrderDTO> orders = orderDomainService.findAllbyCustomerID(customerId);
			if (orders != null && CustomerOrderUtils.hasActiveOrder(orders)) {
				return new Response(HighwayHelperConstants.HH_ACCOUNT_HAS_ACTIVE_ORDER_CODE,
						HighwayHelperConstants.HH_ACCOUNT_HAS_ACTIVE_ORDER_MESSAGE);
			}

			orderDomainService.anonymiseCustomer(customerId, HighwayHelperConstants.HH_DELETED_CUSTOMER_NAME);
			customerDomainService.deleteCustomer(customerId);
			log.info("Customer account " + customerId + " deleted by the customer");

			return new Response(HighwayHelperConstants.HH_ACCOUNT_DELETED_CODE,
					HighwayHelperConstants.HH_ACCOUNT_DELETED_MESSAGE);
		} catch (HHDomainException e) {
			return new Response(e.getCode(), e.getMessage());
		}
	}

	@PreAuthorize("hasAuthority('SCOPE_CUSTOMER')")
	@Operation(summary = "My Orders: paid orders of the logged in customer, newest first. Active = not yet completed (always all of them); Past = completed or rejected, paged with page (from 0) and size (1-50, default 10)")
	@GetMapping(path = "/myOrders", produces = MediaType.APPLICATION_JSON_VALUE)
	public MyOrdersResponse getMyOrders(@RequestParam(defaultValue = "0") int page,
			@RequestParam(required = false) Integer size) {

		int pageSize = size == null ? HighwayHelperConstants.HH_ORDER_PAGE_SIZE_DEFAULT : size;
		if (page < 0 || pageSize < 1 || pageSize > HighwayHelperConstants.HH_ORDER_PAGE_SIZE_MAX) {
			return new MyOrdersResponse(HighwayHelperConstants.HH_INVALID_PAGE_CODE,
					HighwayHelperConstants.HH_INVALID_PAGE_MESSAGE);
		}

		try {
			String customerId = jwtUtils.getUserDetailsFromContext().getUserId();
			List<OrderDTO> active = orderDomainService.findActiveCustomerOrders(customerId);
			List<OrderDTO> past = orderDomainService.findPastCustomerOrders(customerId, page, pageSize);
			long pastTotal = orderDomainService.countPastCustomerOrders(customerId);

			MyOrdersResponse response = new MyOrdersResponse(HighwayHelperConstants.HH_MY_ORDERS_RETRIEVED_CODE,
					HighwayHelperConstants.HH_MY_ORDERS_RETRIEVED_MESSAGE);
			// The queries already select and sort; the card helpers keep the same rules as the unit tests
			response.setActiveOrders(CustomerOrderUtils.activeCards(active));
			response.setPastOrders(CustomerOrderUtils.pastCards(past));
			response.setPastPage(page);
			response.setPastPageSize(pageSize);
			response.setPastTotal(pastTotal);
			response.setHasMorePast(CustomerOrderUtils.hasMore(page, pageSize, pastTotal));
			return response;
		} catch (HHDomainException e) {
			return new MyOrdersResponse(e.getCode(), e.getMessage());
		}
	}

	@PreAuthorize("hasAuthority('SCOPE_CUSTOMER')")
	@Operation(summary = "Restaurants Visited: each restaurant the customer has a paid, not rejected order from, once, most recent first")
	@GetMapping(path = "/restaurantsVisited", produces = MediaType.APPLICATION_JSON_VALUE)
	public RestaurantsVisitedResponse getRestaurantsVisited() {

		try {
			List<OrderDTO> orders = orderDomainService
					.findAllbyCustomerID(jwtUtils.getUserDetailsFromContext().getUserId());
			List<RestaurantsVisitedResponse.VisitedRestaurant> restaurants = new ArrayList<>();

			for (CustomerOrderUtils.Visit visit : CustomerOrderUtils.visits(orders == null ? new ArrayList<>() : orders)) {
				// Deleted restaurants are left out: their name may be reused and images are no longer served
				BusinessDBObject business = businessDomainService.findBusinessbyId(visit.businessId);
				if (business == null) {
					continue;
				}
				String cover = business.getImages() == null || business.getImages().isEmpty() ? null
						: business.getImages().get(0).getId();
				restaurants.add(new RestaurantsVisitedResponse.VisitedRestaurant(business.getId(), business.getName(),
						business.getRating(), cover, visit.orderCount, visit.lastOrderDateTime));
			}

			RestaurantsVisitedResponse response = new RestaurantsVisitedResponse(
					HighwayHelperConstants.HH_RESTAURANTS_VISITED_CODE,
					HighwayHelperConstants.HH_RESTAURANTS_VISITED_MESSAGE);
			response.setRestaurants(restaurants);
			return response;
		} catch (HHDomainException e) {
			return new RestaurantsVisitedResponse(e.getCode(), e.getMessage());
		}
	}

	private boolean isMobileNumberUsedByOther(BigInteger mobileNumber, String customerId) throws HHDomainException {
		try {
			return !customerDomainService.findByMobileNumber(mobileNumber).getId().equals(customerId);
		} catch (HHDomainException e) {
			if (HighwayHelperConstants.CUSTOMER_NOT_FOUND_CODE.equals(e.getCode())) {
				return false;
			}
			throw e;
		}
	}

	private boolean validateOtpWithTwilio(String otpId, String otp) {

		// ?? This has to be replaced with the real logic of twilio call for otp
		// verification
		return true;
	}
	

	/**
	 * Customers only see businesses that passed both approval levels (so never
	 * pending or rejected ones), are open right now and have at least one menu item
	 * that can be ordered in the current session.
	 */
	private List<BusinessDTO> filterOpenBusinesses(List<BusinessDTO> businessList) {
		// Mutable list, as includeBusinessOfRunningOrder may add to it
		return businessList.stream()
				.filter(b -> HighwayHelperConstants.APPROVED.equalsIgnoreCase(b.getApprovalStatus())
						&& HighwayHelperConstants.APPROVED.equalsIgnoreCase(b.getSecondLevelApprovalStatus()))
				// Open now, open on arrival and at least one item served then (see transformForArrival)
				.filter(BusinessDTO::isServableOnArrival)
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
