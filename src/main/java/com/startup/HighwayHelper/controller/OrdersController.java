package com.startup.HighwayHelper.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;

import com.razorpay.RazorpayException;
import com.startup.HighwayHelper.dto.OrderDTO;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.HHInternalException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.CouponDBObject;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.OrderDBObject;
import com.startup.HighwayHelper.mongo.model.OrderItem;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.mongo.service.CouponDomainService;
import com.startup.HighwayHelper.mongo.service.OrderDomainService;
import com.startup.HighwayHelper.payment.RazorPayService;
import com.startup.HighwayHelper.request.CreateOrderRequest;
import com.startup.HighwayHelper.request.ETARequest;
import jakarta.validation.Valid;
import com.startup.HighwayHelper.response.CartCheckResponse;
import com.startup.HighwayHelper.request.ValidateCartRequest;
import com.startup.HighwayHelper.payment.OrderPaymentService;
import com.startup.HighwayHelper.request.OrderSummaryRequest;
import com.startup.HighwayHelper.response.CreateOrderResponse;
import com.startup.HighwayHelper.response.OrderResponse;
import com.startup.HighwayHelper.response.OrderStatusResponse;
import com.startup.HighwayHelper.response.OrderSummaryResponse;
import com.startup.HighwayHelper.response.OrdersListResponse;
import com.startup.HighwayHelper.response.Response;
import com.startup.HighwayHelper.security.config.User;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.JWTUtils;
import com.startup.HighwayHelper.utils.MenuSessionUtils;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;

/****
 * Collection of API's responsible for the order management with the below
 * listed funtionalities
 * 
 * <br/>
 * 
 * <br/>
 * 1. API to create a payment_order_id which should be used in transactions,
 * <br/>
 * 2. API to save payment status i.e either success/failure. <br/>
 * 3. API to fetch recent orders of a restraunt. <br/>
 * 4. API to let restraunts intimate user the food is ready. <br/>
 * 5. API to let restraunts close the order after serving.
 * 
 * 
 * @author chsow
 *
 */
@RestController
@Slf4j
@RequestMapping("/orders")
@Tag(name = "Orders Resource")
public class OrdersController {

	@Autowired
	OrderDomainService orderDomainService;

	@Autowired
	com.startup.HighwayHelper.maps.GDMService gdmService;

	@Autowired
	com.startup.HighwayHelper.payment.OrderPaymentService orderPaymentService;

	// Payment success needs Razorpay's signature; set razorpay.verifySignature=false only while the app is updated
	@org.springframework.beans.factory.annotation.Value("${razorpay.verifySignature:true}")
	boolean verifyPaymentSignature;

	@Autowired
	BusinessDomainService businessDomainService;

	@Autowired
	CouponDomainService couponDomainService;

	@Autowired
	RazorPayService razorPayService;

	@Autowired
	JWTUtils jwtUtils;
	
	private final ConcurrentHashMap<String, DeferredResult<OrdersListResponse>> waitingRequests = new ConcurrentHashMap<>();
	

	@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER','SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER','SCOPE_CUSTOMER')")
	@Operation(summary = "Should be called to create an order in the system. Returns paymentId, OrderId in the response which should be used in the all the later transactions")
	@PostMapping(path = "/createOrder", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public CreateOrderResponse createOrder(@RequestBody CreateOrderRequest createOrderRequest) {

		log.debug("Received a valid request to place order for user : " + createOrderRequest.getCustomerId());
		CreateOrderResponse response = null;
		try {

			BusinessDBObject businessDBObject = businessDomainService
					.findBusinessbyId(createOrderRequest.getBusinessId());

			if (businessDBObject == null) {
				// Unknown or deleted restaurant
				response = new CreateOrderResponse();
				response.setCode(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE);
				response.setMessage(HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
				return response;
			}

			// The customer's time is used only within 15 minutes of server time, else server time
			ZonedDateTime serverNow = ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE);
			ZonedDateTime orderTime = OperatingHoursUtils.trustedCustomerTime(createOrderRequest.getCurrentTime(),
					serverNow, HighwayHelperConstants.CUSTOMER_TIME_TOLERANCE_MINUTES);
			if (createOrderRequest.getCurrentTime() != null && orderTime == serverNow) {
				log.warn("currentTime " + createOrderRequest.getCurrentTime() + " of order by customer "
						+ createOrderRequest.getCustomerId() + " is more than "
						+ HighwayHelperConstants.CUSTOMER_TIME_TOLERANCE_MINUTES + " minutes off, using server time");
			}

			if (!OperatingHoursUtils.isOpenAt(businessDBObject, orderTime)) {

				response = new CreateOrderResponse();
				response.setCode(HighwayHelperConstants.HH_RESTAURANT_CLOSED_CODE);
				response.setMessage(HighwayHelperConstants.HH_RESTAURANT_CLOSED_MESSAGE);
				return response;
			}

			if (StringUtils.hasText(createOrderRequest.getCoupon())) {
				// Same rules as /coupons/validate: inactive, expired or restricted coupons give no discount
				String customerId = jwtUtils.isCustomer() && jwtUtils.getUserDetailsFromContext().getUserId() != null
						? jwtUtils.getUserDetailsFromContext().getUserId()
						: createOrderRequest.getCustomerId();
				String couponError = couponDomainService.getCouponRejectionReason(
						couponDomainService.findByCodeOrNull(createOrderRequest.getCoupon()),
						createOrderRequest.getBusinessId(), customerId, createOrderRequest.getPrice());
				if (couponError != null) {
					response = new CreateOrderResponse();
					response.setCode(HighwayHelperConstants.HH_COUPON_NOT_APPLICABLE_CODE);
					response.setMessage(couponError);
					return response;
				}
			}

			// Ordering ahead: with the customer's location, the server works out when they reach
			// the restaurant; the restaurant must be open then and serve the items for 15 minutes after.
			// Without it (older apps) the order is judged at the order time, as before.
			Long travelSeconds = null;
			if (createOrderRequest.getCustomerLocation() != null) {
				try {
					travelSeconds = gdmService.travelSeconds(createOrderRequest.getCustomerLocation(),
							BusinessDomainService.locationOf(businessDBObject));
				} catch (Exception e) {
					log.error("Drive time for order by customer " + createOrderRequest.getCustomerId()
							+ " failed, checking at the order time: " + e.getMessage());
				}
			}
			long travel = travelSeconds == null ? 0 : Math.max(0, travelSeconds);
			ZonedDateTime arrivalTime = orderTime.plusSeconds(travel);
			int buffer = HighwayHelperConstants.ARRIVAL_SERVE_BUFFER_MINUTES;
			if (travel > HighwayHelperConstants.MAX_ARRIVAL_AHEAD_MINUTES * 60L) {
				response = new CreateOrderResponse();
				response.setCode(HighwayHelperConstants.HH_ARRIVAL_TOO_FAR_CODE);
				response.setMessage("You are about " + (travel + 59) / 60 + " minutes away. Orders can be placed up to "
						+ HighwayHelperConstants.MAX_ARRIVAL_AHEAD_MINUTES + " minutes before you reach the restaurant.");
				return response;
			}
			if (!MenuSessionUtils.isOpenOnArrival(businessDBObject, arrivalTime, buffer)) {
				response = new CreateOrderResponse();
				response.setCode(HighwayHelperConstants.HH_CLOSED_ON_ARRIVAL_CODE);
				response.setMessage("The restaurant will be closed when you arrive at about " + hhmm(arrivalTime)
						+ ". Orders must reach the restaurant at least " + buffer + " minutes before it closes.");
				return response;
			}

			if (businessDBObject != null && !areItemsInSession(createOrderRequest, businessDBObject, arrivalTime)) {

				response = new CreateOrderResponse();
				response.setCode(HighwayHelperConstants.HH_MENU_ITEM_NOT_AVAILABLE_CODE);
				response.setMessage(travelSeconds == null ? HighwayHelperConstants.HH_MENU_ITEM_NOT_AVAILABLE_MESSAGE
						: "One or more items are not served when you arrive at about " + hhmm(arrivalTime) + ".");
				return response;
			}

			if (!validateOrderRequest(createOrderRequest, businessDBObject)) {

				response = new CreateOrderResponse();
				response.setCode(HighwayHelperConstants.INVALID_DATA_ERROR_CODE);
				response.setMessage(HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
				// Reject the request
				return response;
			}

			// All amounts stored and returned are in rupees (2 decimals). Only the amount
			// sent to Razorpay is converted to paise.
			BigDecimal gstRate = BigDecimal.valueOf(5);
			BigDecimal discountedPrice = BigDecimal.valueOf(createOrderRequest.getFinalPrice());
			BigDecimal gstAmount = discountedPrice.multiply(gstRate).divide(BigDecimal.valueOf(100), 2,
					RoundingMode.HALF_UP);
			BigDecimal payableRupees = discountedPrice.add(gstAmount).setScale(2, RoundingMode.HALF_UP);
			BigDecimal payablePaise = payableRupees.movePointRight(2).setScale(0, RoundingMode.HALF_UP);
			// Save the order to DB
			OrderDTO orderDto = transformToOrderDTO(createOrderRequest);
			// Discount as validated on the server, not the value the client sent
			orderDto.setDiscount(BigDecimal.valueOf(createOrderRequest.getPrice())
					.subtract(discountedPrice).setScale(2, RoundingMode.HALF_UP).doubleValue());
			orderDto.setGstPrice(gstAmount.doubleValue());
			orderDto.setOrderStatus(OrderDBObject.OrderStatus.CREATED.toString());
			orderDto.setPaymentStatus(OrderDBObject.PaymentStatus.PENDING.toString());
			orderDto.setCreatedDateTime(Date.from(Instant.now()));
			orderDto.setVerificationCode(getRandomNumber());
			if (travelSeconds != null) {
				orderDto.setExpectedArrivalTime(Date.from(arrivalTime.toInstant()));
				orderDto.setEta((travel + 59) / 60);
				orderDto.setEtaUpdatedTime(new Date());
			}

			// Order id would be populated here
			orderDto = orderDomainService.save(orderDto);

			// Create order with 3rd party API for the payment transaction ??Yet to be done
			String paymentID = razorPayService.createRazorPayTrasaction(payablePaise, orderDto.getOrderId());

			orderDto.setPaymentId(paymentID);
			orderDto.setFinalPrice(payableRupees.doubleValue());
			orderDomainService.save(orderDto);

			// Populate the id in the response and push back
			response = tranformToCreateOrderResponse(orderDto);
			response.setAmountInPaise(payablePaise.longValueExact());
			if (travelSeconds != null) {
				response.setExpectedArrivalTime(orderDto.getExpectedArrivalTime());
				response.setTravelMinutes((travel + 59) / 60);
			}
			response.setCode(HighwayHelperConstants.HH_ORDER_CREATED_SUCCESSFULLY_CODE);
			response.setMessage(HighwayHelperConstants.HH_ORDER_CREATED_SUCCESSFULLY_MESSASGE);

		} catch (Exception e) {

			if (e instanceof RazorpayException) {
				// Placeholder to sepearate issues from razorpay
				log.error("Exception occured while creating order at the razorpay end for the user : "
						+ createOrderRequest.getCustomerId());
			} else {
				log.error("Exception occured while creating order by user : " + createOrderRequest.getCustomerId());
			}

			response = new CreateOrderResponse();
			response.setCode(HighwayHelperConstants.HH_ORDER_CREATION_FAILED_CODE);
			response.setMessage(HighwayHelperConstants.HH_ORDER_CREATION_FAILED_MESSASGE);

		}
		return response;
	}

	@PreAuthorize("hasAuthority('SCOPE_CUSTOMER')")
	@Operation(summary = "Should be called to update the payment status at the server side with payment id created from createOrder API")
	@PostMapping(path = "/updatePaymentStatus/{paymentId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response updatePaymentStatus(@PathVariable String paymentId,
			@RequestParam(name = "isPaymentSuccessfull") Boolean isPaymentSuccessfull,
			@RequestParam(name = "razorpayPaymentId", required = false) String razorpayPaymentId,
			@RequestParam(name = "razorpaySignature", required = false) String razorpaySignature) {

		log.debug("Received a valid request to update payment status for the paymentID : " + paymentId);
		try {

			// Validate whether the same user did the payment
			OrderDTO orderDTO = orderDomainService.findbyPaymentId(paymentId);

			if (orderDTO == null) {
				return new Response("400", "Invalid Payment ID");
//				return ResponseEntity.badRequest().body("Invalid Payment ID");
			} else if (!orderDTO.getPaymentStatus().equalsIgnoreCase(OrderDBObject.PaymentStatus.PENDING.toString())) {
				return new Response("400", "Payment Id already processed");
//				return ResponseEntity.badRequest().body("Payment Id already processed");
			} else {

				if (isPaymentSuccessfull) {
					// Success only with the values Razorpay checkout returns, checked against Razorpay:
					// the paymentId in the path is the Razorpay order id
					if (verifyPaymentSignature
							&& !razorPayService.isPaymentGenuine(paymentId, razorpayPaymentId, razorpaySignature)) {
						log.warn("Payment of order " + orderDTO.getOrderId() + " could not be verified with Razorpay");
						return new Response(HighwayHelperConstants.HH_PAYMENT_NOT_VERIFIED_CODE,
								"Payment could not be verified with Razorpay. Send razorpayPaymentId and razorpaySignature from the checkout response.");
					}
					// The order may no longer be servable (item gone, restaurant closed): then it is
					// rejected and refunded here, and the restaurant never gets it
					String refundReason = orderPaymentService.onPaymentConfirmed(orderDTO, razorpayPaymentId);
					if (refundReason != null) {
						return new Response(HighwayHelperConstants.HH_PAID_ORDER_REFUNDED_CODE,
								"Payment received, but the order could not be placed: " + refundReason
										+ OrderPaymentService.refundNote(orderDTO));
					}
				} else {
					// Marking the order as Failed
					orderDTO.setPaymentStatus(OrderDBObject.PaymentStatus.FAILED.toString());
					orderDTO = orderDomainService.save(orderDTO);
				}
				
				
				if(orderDTO.getPaymentStatus().equals(OrderDBObject.PaymentStatus.SUCCCESSFULL.toString())) {
					
					// ??Payment is done so the restraunt has to be intimated here
					DeferredResult<OrdersListResponse> deferred = waitingRequests.remove(orderDTO.getBusinessId());
				    if (deferred != null) {
				    	OrdersListResponse response = new OrdersListResponse();
				    	orderDTO.setVerificationCode(0);
				    	response.setOrdersList(List.of(orderDTO));
				        deferred.setResult(response);
				    }
				}

				return new Response("200", "Payment status updated successfully");
//				return ResponseEntity.ok().body("Payment status updated successfully");
			}

		} catch (Exception e) {

			log.error("Exception occured while updating the payment status for payment id : " + paymentId);
			return new Response("500", "Internal Server Error: " + e.getMessage());
//			return ResponseEntity.internalServerError().body(e.getMessage());
		}
	}

	@Operation(summary = "Returns orders in the system for the requested restraunt which are in created status")
	@GetMapping(path = "/fetchOrders/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('SCOPE_SUPERUSER','SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
	public OrdersListResponse getFoodOrders(@PathVariable String businessId) throws HHInternalException {

		log.debug("Received a valid request to fetch new food orders for business Id : " + businessId);

		try {

			if (isUserEligibleToUpdateOrder(businessId)) {

				OrdersListResponse orderListResponse = new OrdersListResponse();
				Calendar calendar = Calendar.getInstance();
				calendar.set(Calendar.HOUR_OF_DAY, 0);
				calendar.set(Calendar.MINUTE, 0);
				calendar.set(Calendar.SECOND, 0);
				calendar.set(Calendar.MILLISECOND, 0);
				Date startOfDay = calendar.getTime();

				// Get end of today
				calendar.add(Calendar.DAY_OF_MONTH, 1);
				Date endOfDay = calendar.getTime();
				orderListResponse.setOrdersList(
						orderDomainService.findOrdersByBusinessIdAndCreatedDate(businessId, startOfDay, endOfDay));

				// Remove verification code for orders in response as the restraunts should not
				// view the code
				if (orderListResponse.getOrdersList() != null) {
					orderListResponse.getOrdersList().forEach(order -> order.setVerificationCode(0));
				}
				
				return orderListResponse;
				
			} else {

				throw new HHDomainException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

		} catch (HHDomainException e) {

			log.error("Exception occured while fetching new food orders for business Id : " + businessId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}
	
	
	@Operation(summary = "Returns orders in the system for the requested user which are in not in completed status")
	@GetMapping(path = "/fetchCurrentOrders", produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('SCOPE_CUSTOMER')")
	public OrdersListResponse getCurrentFoodOrders() throws HHInternalException {

		try {
			
			String customerId = jwtUtils.getUserDetailsFromContext().getUserId();
			
			log.debug("Received a valid request to fetch current orders for customer Id : " + customerId);

			OrderDTO order =  orderDomainService.findRunningOrderByCustomerID(customerId);
			
			if (order != null) {
				OrdersListResponse response = new OrdersListResponse();
				response.setOrdersList(withRestaurantInfo(Arrays.asList(order)));
				return response;

			} else {
				// Having no running order is a normal state, not a server error: 200 with an empty list
				OrdersListResponse response = new OrdersListResponse(new java.util.ArrayList<>());
				response.setCode(HighwayHelperConstants.NO_CURRENT_ORDERS_CODE);
				response.setMessage(HighwayHelperConstants.NO_CURRENT_ORDERS_MESSAGE);
				return response;
			}

		} catch (HHDomainException e) {

			log.error("Exception occured while fetching current food orders for customer Id : " + jwtUtils.getUserDetailsFromContext().getUserId());
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}
	
	@Operation(summary = "Returns orders in the system for the requested restraunt which are in created status")
	@PostMapping(path = "/getOrderSummary", produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('SCOPE_SUPERUSER','SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
	public OrderSummaryResponse  getOrderSummary(@RequestBody OrderSummaryRequest request) throws HHInternalException {

		log.debug("Received a valid request to fetch new food orders for business Id : " + request.getBusinessId());
		
		 OrderSummaryResponse response=null;
		try {
	        	response=orderDomainService.getOrderSummary(request.getFromDate(), request.getToDate(), request.getBusinessId());
						
				return response;

		} catch (HHDomainException e) {

			log.error("Exception occured while fetching summary for business Id : " + request.getBusinessId());
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}
	
	@Operation(summary = "Returns orders in the system for the requested restraunt which are in created status")
	@PostMapping(path = "/getOrderSummaryReport", produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('SCOPE_SUPERUSER','SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
	public List<OrderSummaryResponse> getOrderSummaryReport(@RequestBody OrderSummaryRequest request) throws HHInternalException {

		log.debug("Received a valid request to fetch new food orders for business Id : " + request.getBusinessId());
		
		 List<OrderSummaryResponse> response=null;
		try {

			LocalDate from = request.getFromDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
	        LocalDate to   = request.getToDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
	        String businessId = request.getBusinessId();

	        long daysDiff = ChronoUnit.DAYS.between(from, to) + 1; // inclusive

	        if (daysDiff <= 31) {
	        	response=orderDomainService.getOrderSummaryReport(request.getFromDate(), request.getToDate(), businessId,"day");
	        }else {
	        	response=orderDomainService.getOrderSummaryReport(request.getFromDate(), request.getToDate(), businessId,"month");

	        }
						
				return response;

		} catch (HHDomainException e) {

			log.error("Exception occured while fetching summary for business Id : " + request.getBusinessId());
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}

	@Operation(summary = "Returns orders in the system for the requested restraunt which are in created status")
	@GetMapping(path = "/fetchNewOrders/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
	public DeferredResult<OrdersListResponse> getNewFoodOrders(@PathVariable String businessId, @RequestParam(name = "from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime ordersAfter) throws HHInternalException {

		log.debug("Received a valid request to fetch new food orders for business Id : " + businessId);

		try {

			if (isUserEligibleToUpdateOrder(businessId)) {
				
				OrdersListResponse response = new OrdersListResponse();
				response.setOrdersList(orderDomainService.findNewOrdersByBusinessId(businessId,ordersAfter.toInstant()));

				// Remove verification code for orders in response as the restraunts should not
				// view the code
				if (response.getOrdersList() != null) {
					response.getOrdersList().forEach(order -> order.setVerificationCode(0));
				}
				
				if(response.getOrdersList().isEmpty()) {
					
					//Wait for the orders to populate
					DeferredResult<OrdersListResponse> deferredResult = new DeferredResult<>(25000L);
				    waitingRequests.put(businessId, deferredResult);
				    deferredResult.onCompletion(() -> waitingRequests.remove(businessId));
				    deferredResult.onTimeout(() -> {
				        deferredResult.setResult(response);
				    });
				    return deferredResult;
					
				}

				DeferredResult<OrdersListResponse> finalResponse =  new DeferredResult<OrdersListResponse>();
				finalResponse.setResult(response);
				return finalResponse;
			} else {

				throw new HHDomainException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

		} catch (HHDomainException e) {

			log.error("Exception occured while fetching new food orders for business Id : " + businessId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}

	@PreAuthorize("hasAnyAuthority('SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
	@Operation(summary = "Should be called to accept an order by the restraunt providing order id")
	@PostMapping(path = "/acceptOrder/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response acceptOrder(@PathVariable String orderId) throws HHInternalException {

		log.debug("Received a valid request to acccept the order with orderId : " + orderId);

		try {

			OrderDTO orderDto = orderDomainService.findbyId(orderId);

			if (isUserEligibleToUpdateOrder(orderDto.getBusinessId())
					// Only a created order can be accepted
					&& orderDto.getOrderStatus().equalsIgnoreCase(OrderDBObject.OrderStatus.CREATED.toString())) {

				orderDto.setOrderStatus(OrderDBObject.OrderStatus.ACCEPTED.toString());
				orderDto.setAcceptedDateTime(Date.from(Instant.now()));

				orderDomainService.save(orderDto);

			} else {

				throw new HHDomainException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			// User has to be intimated regarding the acceptance of the order

			return new Response("200", "Order Accepted Successfully");

		} catch (HHDomainException e) {

			log.error("Exception occured while acccepting the order with orderId : " + orderId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}

	@PreAuthorize("hasAnyAuthority('SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
	@Operation(summary = "Should be called to reject an order by the restraunt providing order id")
	@PostMapping(path = "/rejectOrder/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response rejectOrder(@PathVariable String orderId,
			@RequestHeader(name = "rejectionReason") String rejectionReason) throws HHInternalException {

		log.debug("Received a valid request to acccept the order with orderId : " + orderId);

		try {

			OrderDTO orderDto = orderDomainService.findbyId(orderId);

			if (isUserEligibleToUpdateOrder(orderDto.getBusinessId())
					// Only a created order can be rejected
					&& orderDto.getOrderStatus().equalsIgnoreCase(OrderDBObject.OrderStatus.CREATED.toString())) {

				// A paid order is refunded at once (full amount, GST included)
				orderDto = orderPaymentService.rejectAndRefund(orderDto, OrderPaymentService.REJECTED_BY_RESTAURANT,
						rejectionReason);

				return new Response("200", "Order Rejected Successfully." + OrderPaymentService.refundNote(orderDto));

			} else {

				throw new HHDomainException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

			// ??User has to be intimated regarding the rejectance of the order

		} catch (HHDomainException e) {

			log.error("Exception occured while acccepting the order with orderId : " + orderId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}

	@PreAuthorize("hasAnyAuthority('SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
	@Operation(summary = "Should be called to mark an order by the restraunt providing order id as PREPARED.")
	@PostMapping(path = "/orderPrepared/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response orderPrepared(@PathVariable String orderId) throws HHInternalException {

		log.debug("Received a valid request to update the order status as prepared for orderId : " + orderId);

		try {

			OrderDTO orderDto = orderDomainService.findbyId(orderId);

			if (isUserEligibleToUpdateOrder(orderDto.getBusinessId())
					// Only an accepted order can be marked as order prepared
					&& orderDto.getOrderStatus().equalsIgnoreCase(OrderDBObject.OrderStatus.ACCEPTED.toString())) {

				orderDto.setOrderStatus(OrderDBObject.OrderStatus.PREPARED.toString());
				orderDto.setPreparedDateTime(Date.from(Instant.now()));

				orderDomainService.save(orderDto);

				return new Response("200", "Order Status updated Successfully");

			} else {

				throw new HHDomainException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

			// ??User has to be intimated regarding the status of the order

		} catch (HHDomainException e) {

			log.error("Exception occured while updating the order status as prepared for orderId : " + orderId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}

	@PreAuthorize("hasAnyAuthority('SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
	@Operation(summary = "Should be called to verify an order by restraunt manager.")
	@PostMapping(path = "/verifyOrder/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response verifyOrder(@PathVariable String orderId,
			@RequestParam(name = "verificationCode") int verificationCode) throws HHInternalException {

		log.debug("Received a valid request to verify the order bearing orderId : " + orderId);

		try {

			OrderDTO orderDto = orderDomainService.findbyId(orderId);

			if (isUserEligibleToUpdateOrder(orderDto.getBusinessId())
					// Only a prepared order can be verified
					&& orderDto.getOrderStatus().equalsIgnoreCase(OrderDBObject.OrderStatus.PREPARED.toString())) {

				// Verification Code should match
				if (orderDto.getVerificationCode() != verificationCode) {
					throw new HHDomainException(HighwayHelperConstants.OTP_VERIFICATION_FAILED_CODE,
							HighwayHelperConstants.OTP_VERIFICATION_FAILED_MESSAGE);
				}

				orderDto.setOrderStatus(OrderDBObject.OrderStatus.VERIFIED.toString());
				orderDto.setVerifiedDateTime(Date.from(Instant.now()));

				orderDomainService.save(orderDto);

				return new Response("200", "Order verified Successfully");

			} else {

				throw new HHDomainException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

			// ??User has to be intimated regarding the status of the order

		} catch (HHDomainException e) {

			log.error("Exception occured while updating the order status as prepared for orderId : " + orderId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}

	@PreAuthorize("hasAnyAuthority('SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
	@Operation(summary = "Should be called to mark an order by the restraunt providing order id as COMPLETED.")
	@PostMapping(path = "/orderCompleted/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response orderCompleted(@PathVariable String orderId) throws HHInternalException {

		log.debug("Received a valid request to mark the order status as completed for orderId : " + orderId);

		try {

			OrderDTO orderDto = orderDomainService.findbyId(orderId);

			if (isUserEligibleToUpdateOrder(orderDto.getBusinessId())
					// Only a verified order can be marked as completed
					&& orderDto.getOrderStatus().equalsIgnoreCase(OrderDBObject.OrderStatus.VERIFIED.toString())) {

				orderDto.setOrderStatus(OrderDBObject.OrderStatus.COMPLETED.toString());
				orderDto.setPreparedDateTime(Date.from(Instant.now()));

				orderDomainService.save(orderDto);

				return new Response("200", "Order completed Successfully");

			} else {

				throw new HHDomainException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

			// ?? We can push the user the feedback form to get more details about his
			// service.

		} catch (HHDomainException e) {

			log.error("Exception occured while updating the order status as completed for orderId : " + orderId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}

	@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER','SCOPE_USER','SCOPE_CUSTOMER')")
	@Operation(summary = "Should be called to order status of an order based on order id")
	@GetMapping(path = "/fetchOrderStatus/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public OrderStatusResponse fetchOrderStatus(@PathVariable String orderId) throws HHInternalException {

		log.info("Received a valid request to status of order with orderId : " + orderId);

		try {

			OrderDTO orderDto = orderDomainService.findbyId(orderId);

			if (orderDto != null) {

				return new OrderStatusResponse("200", orderId, orderDto.getOrderStatus(),
						"order status fetched successfully");

			} else {
				return new OrderStatusResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, orderId,
						orderDto.getOrderStatus(), HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			// User has to be intimated regarding the acceptance of the order
		} catch (HHDomainException e) {

			log.error("Exception occured while fetching the order status with orderId : " + orderId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}
	
	@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER','SCOPE_USER','SCOPE_CUSTOMER')")
	@Operation(summary = "Should be called to update ETA of an order based on order id")
	@PostMapping(path = "/updateETA", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response updateETA(@RequestBody ETARequest etaRequest) throws HHInternalException {

		log.info("Received a valid request to update ETA of order with orderId : " + etaRequest.getOrderId());

		try {

			OrderDTO orderDto = orderDomainService.findbyId(etaRequest.getOrderId());

			if (orderDto != null
					&& !orderDto.getOrderStatus().equalsIgnoreCase(OrderDBObject.OrderStatus.COMPLETED.toString())) {

				orderDto.setEta(etaRequest.getEta());
				orderDto.setEtaUpdatedTime(Optional.ofNullable(etaRequest.getEtaUpdateTime()).orElse(new Date()));
				orderDomainService.save(orderDto);

			} else {

				throw new HHDomainException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			// User has to be intimated regarding the acceptance of the order

			return new Response("200", "Order ETA updated Successfully");

		} catch (HHDomainException e) {

			log.error("Exception occured while acccepting the order with orderId : " + etaRequest.getOrderId());
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}

	@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER','SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER','SCOPE_CUSTOMER')")
	@Operation(summary = "Should be called to fetch ETA of an order based on order id")
	@GetMapping(path = "/fetchETA/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public OrderResponse fetchETA(@PathVariable String orderId) throws HHInternalException {

		log.debug("Received a valid request to update ETA of order with orderId : " + orderId);

		try {

			OrderDTO orderDto = orderDomainService.findbyId(orderId);

			return new OrderResponse("200", orderDto);

		} catch (HHDomainException e) {

			log.error("Exception occured while acccepting the order with orderId : " + orderId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}
	

	@Operation(summary = "Checks the customer's cart against the menu as it is now, at the customer's arrival when customerLocation is sent. Call it when the cart opens, when the app returns to the foreground and on Place Order. Code 74 = can order; otherwise 41 (closed now), 71 (closed on arrival), 72 (too far) or 44 with issues: each item that is unavailable, not served on arrival, no longer a half plate, or whose price changed (with currentPrice).")
	@PreAuthorize("hasAnyAuthority('SCOPE_CUSTOMER','SCOPE_ADMIN','SCOPE_SUPERUSER')")
	@PostMapping(path = "/validateCart", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public CartCheckResponse validateCart(@RequestBody @Valid ValidateCartRequest request) throws HHDomainException {
		BusinessDBObject business = businessDomainService.findBusinessbyId(request.getBusinessId());
		ZonedDateTime now = OperatingHoursUtils.trustedCustomerTime(request.getCurrentTime(),
				ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE),
				HighwayHelperConstants.CUSTOMER_TIME_TOLERANCE_MINUTES);
		Long travelSeconds = null;
		if (business != null && request.getCustomerLocation() != null) {
			try {
				travelSeconds = gdmService.travelSeconds(request.getCustomerLocation(),
						BusinessDomainService.locationOf(business));
			} catch (Exception e) {
				log.error("Drive time for cart check failed, checking at the time now: " + e.getMessage());
			}
		}
		ZonedDateTime arrival = now.plusSeconds(travelSeconds == null ? 0 : Math.max(0, travelSeconds));
		OrderPaymentService.OrderCheck check = orderPaymentService.checkOrderable(business, request.getItems(), now,
				arrival, travelSeconds);
		CartCheckResponse response = new CartCheckResponse();
		response.setCanOrder(check.ok());
		response.setCode(check.ok() ? HighwayHelperConstants.HH_CART_OK_CODE : check.code());
		response.setMessage(check.ok() ? "All items can be ordered." : check.message());
		response.setIssues(check.issues().isEmpty() ? null : check.issues());
		if (travelSeconds != null) {
			response.setExpectedArrivalTime(Date.from(arrival.toInstant()));
			response.setTravelMinutes((Math.max(0, travelSeconds) + 59) / 60);
		}
		return response;
	}

	@Operation(summary = "Call just before opening Razorpay checkout. Checks the order again (restaurant open, items available and served on arrival, prices unchanged) and that it is within 15 minutes of createOrder. Code 75 = go ahead with payment. Otherwise the order is closed (rejected by SYSTEM, nothing was paid) and the response has 76 (expired), 41, 71 or 44 with issues; the app should update the cart and create a new order.")
	@PreAuthorize("hasAuthority('SCOPE_CUSTOMER')")
	@PostMapping(path = "/confirmOrder/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public CartCheckResponse confirmOrder(@PathVariable String orderId) throws HHDomainException {
		OrderDTO order = orderDomainService.findbyId(orderId);
		String customerId = jwtUtils.getUserDetailsFromContext().getUserId();
		if (order == null || customerId == null || !customerId.equals(order.getCustomerId())) {
			return new CartCheckResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, "Order not found.", false,
					orderId, null, null, null);
		}
		if (!OrderDBObject.PaymentStatus.PENDING.toString().equalsIgnoreCase(order.getPaymentStatus())
				|| !OrderDBObject.OrderStatus.CREATED.toString().equalsIgnoreCase(order.getOrderStatus())) {
			return new CartCheckResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
					"This order is already paid or closed.", false, orderId, null, null, null);
		}
		ZonedDateTime now = ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE);
		if (order.getCreatedDateTime() != null && order.getCreatedDateTime().toInstant()
				.plusSeconds(HighwayHelperConstants.PAYMENT_WINDOW_MINUTES * 60L).isBefore(now.toInstant())) {
			orderPaymentService.rejectAndRefund(order, OrderPaymentService.REJECTED_BY_SYSTEM,
					"Order expired before payment");
			return new CartCheckResponse(HighwayHelperConstants.HH_ORDER_EXPIRED_CODE,
					"This order expired. Orders must be paid within " + HighwayHelperConstants.PAYMENT_WINDOW_MINUTES
							+ " minutes; please place it again.",
					false, orderId, null, null, null);
		}
		OrderPaymentService.OrderCheck check = orderPaymentService.recheckOrder(order, now);
		if (!check.ok()) {
			orderPaymentService.rejectAndRefund(order, OrderPaymentService.REJECTED_BY_SYSTEM, check.message());
			return new CartCheckResponse(check.code(), check.message(), false, orderId,
					check.issues().isEmpty() ? null : check.issues(), null, null);
		}
		return new CartCheckResponse(HighwayHelperConstants.HH_ORDER_CONFIRMED_CODE,
				"Order confirmed. Go ahead with payment.", true, orderId, null, order.getExpectedArrivalTime(), null);
	}

	@Operation(summary = "Admin: starts the refund of a rejected, paid order again when it FAILED (or never started). Code 78 with the new refund status.")
	@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER')")
	@PostMapping(path = "/retryRefund/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response retryRefund(@PathVariable String orderId) throws HHDomainException {
		OrderDTO order = orderDomainService.findbyId(orderId);
		if (order == null || !OrderDBObject.OrderStatus.REJECTED.toString().equalsIgnoreCase(order.getOrderStatus())
				|| !OrderDBObject.PaymentStatus.SUCCCESSFULL.toString().equalsIgnoreCase(order.getPaymentStatus())) {
			return new Response(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, "Only a rejected, paid order can be refunded.");
		}
		if (order.getRefundStatus() != null
				&& !OrderDBObject.RefundStatus.FAILED.toString().equals(order.getRefundStatus())) {
			return new Response(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
					"The refund is already " + order.getRefundStatus().toLowerCase() + ".");
		}
		orderPaymentService.initiateRefund(order);
		orderDomainService.save(order);
		return new Response(HighwayHelperConstants.HH_REFUND_RETRIED_CODE,
				"Refund status: " + order.getRefundStatus() + "." + (order.getRefundFailureReason() != null
						? " " + order.getRefundFailureReason() : ""));
	}

	@Operation(summary = "All orders of the customer, each with its restaurant (address, latitude, longitude, phone) and, for a rejected paid order, the refund fields.")
	@GetMapping(path = "/getOrderHistory/{customerId}", produces = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasAnyAuthority('SCOPE_SUPERUSER','SCOPE_CUSTOMER')")
	public OrdersListResponse getFoodOrderHistory(@PathVariable String customerId) throws HHInternalException {

		log.debug("Received a valid request to fetch food orders for customer Id : " + customerId);

		try {

			if (isUserEligibleTogetOrder(customerId)) {

				OrdersListResponse orderListResponse = new OrdersListResponse();
				
				orderListResponse.setOrdersList(
						orderDomainService.findAllbyCustomerID(customerId));

				// Remove verification code for orders in response as the restraunts should not
				// view the code
				if (orderListResponse.getOrdersList() != null) {
					orderListResponse.getOrdersList().forEach(order -> order.setVerificationCode(0));
					withRestaurantInfo(orderListResponse.getOrdersList());
				}
				
				return orderListResponse;
				
			} else {

				throw new HHDomainException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

		} catch (HHDomainException e) {

			log.error("Exception occured while fetching new orders for customer Id : " + customerId);
			throw new HHInternalException(
					e.getCode() != null ? e.getCode() : HighwayHelperConstants.INTERNAL_ERROR_CODE, e.getMessage());
		}
	}

	/** Adds each order's restaurant address, location and phone (one lookup per restaurant). */
	private List<OrderDTO> withRestaurantInfo(List<OrderDTO> orders) {
		Map<String, com.startup.HighwayHelper.dto.RestaurantInfo> cache = new HashMap<>();
		for (OrderDTO order : orders) {
			if (order.getBusinessId() == null) {
				continue;
			}
			order.setRestaurant(cache.computeIfAbsent(order.getBusinessId(), id -> {
				try {
					return com.startup.HighwayHelper.dto.RestaurantInfo.of(businessDomainService.findBusinessbyId(id));
				} catch (Exception e) {
					log.error("Restaurant " + id + " of an order could not be read: " + e.getMessage());
					return null;
				}
			}));
		}
		return orders;
	}

	/***
	 * Only users who are business users and their business id matches the request
	 * business id are eligible to update the order
	 * 
	 * @param businessId
	 * @return
	 */
	private boolean isUserEligibleToUpdateOrder(String businessId) {

		// Get the user from context and check whether the user belongs to same
		// restraunt or not
		User user = jwtUtils.getUserDetailsFromContext();

		// Futher conditions like role should be added here
		if (user.getBusinessId() != null && user.getBusinessId().equals(businessId)) {

			return true;
		} else {
			return false;
		}
	}
	
	private boolean isUserEligibleTogetOrder(String customerID) {

		// Get the user from context and check whether the user belongs to same
		// restraunt or not
		User user = jwtUtils.getUserDetailsFromContext();

		// Futher conditions like role should be added here
		if (user.getUserId() != null && user.getUserId().equals(customerID)) {

			return true;
		} else if(jwtUtils.isAdminOrSuperUser()){
			return true;
		}else {
			return false;
		}
	}

	/***
	 * Returns a random generated string
	 * 
	 * @return
	 */
	private String getRandomAlfhaNumbericString() {

		String upperAlphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
		String lowerAlphabet = "abcdefghijklmnopqrstuvwxyz";
		String numbers = "0123456789";
		String alphaNumeric = upperAlphabet + lowerAlphabet + numbers;
		StringBuilder sb = new StringBuilder();
		Random random = new Random();
		int length = 10;
		for (int i = 0; i < length; i++) {
			int index = random.nextInt(alphaNumeric.length());
			char randomChar = alphaNumeric.charAt(index);
			sb.append(randomChar);
		}
		return sb.toString();
	}

	/***
	 * Returns a random 4 digit number
	 * 
	 * @param length
	 * @return
	 */
	private int getRandomNumber() {

		// Should be replaced with a more logical approach of random number generation
		Random random = new Random();
		return random.nextInt(9999);

	}

	private boolean validateOrderRequest(CreateOrderRequest createOrderRequest, BusinessDBObject businessObject)
			throws HHDomainException {

		double calculatedTotalCostWithoutDiscount = 0;
		// Check whether the item id exists and the price matches
		for (int i = 0; i < createOrderRequest.getItems().size(); i++) {

			// Check whether the menu is valid
			if (!isValidMenuId(createOrderRequest.getItems().get(i), businessObject.getMenuItems())) {

				return false;
			}

			calculatedTotalCostWithoutDiscount = calculatedTotalCostWithoutDiscount
					+ (createOrderRequest.getItems().get(i).getPricePerItem()
							* createOrderRequest.getItems().get(i).getQuantity());
		}

		// Total Cost check
		if (calculatedTotalCostWithoutDiscount != createOrderRequest.getPrice()) {

			return false;
		}

		// ?Promocode validity check

		if (StringUtils.hasText(createOrderRequest.getCoupon())) {
			CouponDBObject coupon = couponDomainService.findByCodeOrNull(createOrderRequest.getCoupon());

			// Applicability is checked in createOrder; checked again so no path can apply an inactive coupon
			if (coupon == null || !coupon.isActive()) {
				return false;
			}
			double discount = couponDomainService.calculateDiscount(coupon, calculatedTotalCostWithoutDiscount);
			double finalCost = calculatedTotalCostWithoutDiscount - discount;

			if (finalCost != createOrderRequest.getFinalPrice()) {

				return false;
			}
		} else {
			if (calculatedTotalCostWithoutDiscount != createOrderRequest.getFinalPrice()) {

				return false;
			}
		}
		// If all the conditions are met
		return true;
	}

	/**
	 * True if every ordered item can be ordered at the order time, by the same rule as
	 * the customer menu (item available, category enabled, inside the category's or
	 * item's hours). Unknown item ids are left to validateOrderRequest.
	 */
	private static String hhmm(ZonedDateTime time) {
		return time.withZoneSameInstant(OperatingHoursUtils.BUSINESS_ZONE)
				.format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a"));
	}

	/** Every ordered item is served at the arrival and for the buffer after it. */
	private boolean areItemsInSession(CreateOrderRequest createOrderRequest, BusinessDBObject businessObject,
			ZonedDateTime now) {

		if (createOrderRequest.getItems() == null || businessObject.getMenuItems() == null) {
			return true;
		}
		for (OrderItem orderItem : createOrderRequest.getItems()) {
			for (MenuItem menuItem : businessObject.getMenuItems()) {
				if (menuItem.getId() != null && menuItem.getId().equals(orderItem.getId())
						&& !MenuSessionUtils.isItemServableOnArrival(businessObject, menuItem, now,
								HighwayHelperConstants.ARRIVAL_SERVE_BUFFER_MINUTES)) {
					return false;
				}
			}
		}
		return true;
	}

	private boolean isValidMenuId(OrderItem orderItem, List<MenuItem> menuItems) {

		boolean isValid = false;

		for (int i = 0; i < menuItems.size(); i++) {

			MenuItem menuItem = menuItems.get(i);
			if (orderItem.getId().equals(menuItem.getId())) {

				// Check the prices
				if (!orderItem.isIshalfPlate() && menuItem.getPrice() == orderItem.getPricePerItem()) {

					// Check the total price

					if ((orderItem.getPricePerItem()) * (orderItem.getQuantity()) == orderItem.getPrice()) {

						isValid = true;
					}
				}else if(orderItem.isIshalfPlate() && menuItem.getHalfPlatePrice() == orderItem.getPricePerItem()){
					if ((orderItem.getPricePerItem()) * (orderItem.getQuantity()) == orderItem.getPrice()) {

						isValid = true;
					}
				}

			}
		}
		return isValid;

	}

	private CreateOrderResponse tranformToCreateOrderResponse(OrderDTO orderDTO) {
		CreateOrderResponse cor = new CreateOrderResponse();
		cor.setBusinessId(orderDTO.getBusinessId());
		cor.setBusinessName(orderDTO.getBusinessName());
		cor.setCustomerId(orderDTO.getCustomerId());
		cor.setCustomerName(orderDTO.getCustomerName());
		cor.setItems(orderDTO.getItems());
		cor.setCoupon(orderDTO.getCoupon());
		cor.setPrice(orderDTO.getPrice());
		cor.setDiscount(orderDTO.getDiscount());
		cor.setGstPrice(orderDTO.getGstPrice());
		cor.setFinalPrice(orderDTO.getFinalPrice());
		cor.setOrderId(orderDTO.getOrderId());
		cor.setPaymentId(orderDTO.getPaymentId());
		cor.setVerificationCode(orderDTO.getVerificationCode());
		return cor;

	}

	private OrderDTO transformToOrderDTO(CreateOrderRequest cor) {

		OrderDTO orderDTO = new OrderDTO();
		orderDTO.setBusinessId(cor.getBusinessId());
		orderDTO.setBusinessName(cor.getBusinessName());
		orderDTO.setCustomerId(cor.getCustomerId());
		orderDTO.setCustomerName(cor.getCustomerName());
		orderDTO.setItems(cor.getItems());
		orderDTO.setCoupon(cor.getCoupon());
		orderDTO.setPrice(cor.getPrice());
		orderDTO.setDiscount(cor.getDiscount());
		orderDTO.setFinalPrice(cor.getFinalPrice());

		return orderDTO;
	}

}
