package com.startup.HighwayHelper.mongo.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.startup.HighwayHelper.dto.OrderDTO;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.OrderDBObject;
import com.startup.HighwayHelper.mongo.template.OrderTemplate;
import com.startup.HighwayHelper.response.OrderSummaryResponse;

@Service
public class OrderDomainService {

	@Autowired
	OrderTemplate orderTemplate;

	public long countActiveOrdersByBusinessId(String businessId) throws HHDomainException {
		return orderTemplate.countActiveOrdersByBusinessId(businessId);
	}

	public OrderDTO save(OrderDTO orderDTO) throws HHDomainException {

		try {

			return transformToOrderDTO(orderTemplate.save(transformToOrderDBObject(orderDTO)));

		} catch (HHDomainException e) {

			throw e;
		}
	}


	public long anonymiseCustomer(String customerId, String replacementName) throws HHDomainException {
		return orderTemplate.anonymiseCustomer(customerId, replacementName);
	}

	public OrderDTO findbyId(String orderId) throws HHDomainException {

		try {

			return transformToOrderDTO(orderTemplate.findbyId(orderId));

		} catch (HHDomainException e) {

			throw e;
		}

	}

	/** The order refunded with this Razorpay refund id (rfnd_...), or null. */
	public OrderDTO findByRefundReference(String refundReference) throws HHDomainException {
		return transformToOrderDTO(orderTemplate.findOneBy(OrderDBObject.OrderDBObjectPaths.REFUNDREFERENCE, refundReference));
	}

	public OrderDTO findbyPaymentId(String paymentId) throws HHDomainException {

		try {

			return transformToOrderDTO(orderTemplate.findbyPaymentId(paymentId));

		} catch (HHDomainException e) {

			throw e;
		}

	}


	private static final List<String> FINISHED = java.util.Arrays.asList(OrderDBObject.OrderStatus.COMPLETED.name(),
			OrderDBObject.OrderStatus.REJECTED.name());

	/** My Orders, Active tab: paid orders not yet completed or rejected, newest first (all of them). */
	public List<OrderDTO> findActiveCustomerOrders(String customerId) throws HHDomainException {
		List<OrderDTO> list = new ArrayList<>();
		orderTemplate.findPaidCustomerOrders(customerId, FINISHED, false, 0, 0)
				.forEach(o -> list.add(transformToOrderDTO(o)));
		return list;
	}

	/** My Orders, Past tab: one page of paid completed or rejected orders, newest first. */
	public List<OrderDTO> findPastCustomerOrders(String customerId, int page, int size) throws HHDomainException {
		List<OrderDTO> list = new ArrayList<>();
		orderTemplate.findPaidCustomerOrders(customerId, FINISHED, true, page * size, size)
				.forEach(o -> list.add(transformToOrderDTO(o)));
		return list;
	}

	public long countPastCustomerOrders(String customerId) throws HHDomainException {
		return orderTemplate.countPaidCustomerOrders(customerId, FINISHED, true);
	}

	public List<OrderDTO> findAllbyCustomerID(String customerId) throws HHDomainException {

		try {

			List<OrderDTO> orderList = new ArrayList<>();
			orderTemplate.findAllbyCustomerID(customerId).forEach((orderDBObj) -> {
				orderList.add(transformToOrderDTO(orderDBObj));
			});
			return orderList;

		} catch (HHDomainException e) {

			throw e;
		}
	}


	public List<OrderDTO> findAllbyBusinessId(String businessId) throws HHDomainException {

		try {

			List<OrderDTO> orderList = new ArrayList<>();
			orderTemplate.findAllbyBusinessId(businessId).forEach((orderDBObj) -> {
				orderList.add(transformToOrderDTO(orderDBObj));
			});
			return orderList;

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public List<OrderDTO> findOrdersByBusinessIdAndCreatedDate(String businessId,Date StartDate,Date endDate) throws HHDomainException {

		try {
			
			List<OrderDTO> orderList = new ArrayList<>();
			orderTemplate.findOrdersByBusinessIdAndCreatedDate(businessId,StartDate,endDate).forEach((orderDBObj) -> {
				orderList.add(transformToOrderDTO(orderDBObj));
			});
			return orderList;

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public List<OrderDTO> findNewOrdersByBusinessId(String businessId,Instant ordersAfter) throws HHDomainException{

		try {

			List<OrderDTO> orderList = new ArrayList<>();
			orderTemplate.findNewOrdersByBusinessId(businessId,ordersAfter).forEach((orderDBObj) -> {
				orderList.add(transformToOrderDTO(orderDBObj));
			});
			return orderList;

		} catch (HHDomainException e) {

			throw e;
		}

	}

	public OrderDTO findRunningOrderByCustomerID(String customerID) throws HHDomainException{

		try {

			return transformToOrderDTO(orderTemplate.findRunningOrderByCustomerID(customerID));

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public List<OrderSummaryResponse> getOrderSummaryReport(Date date, Date date2, String businessId, String groupby) throws HHDomainException{

		try {

			return orderTemplate.getOrderSummaryReport(date, date2,businessId, groupby);

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public OrderSummaryResponse getOrderSummary(Date date, Date date2, String businessId) throws HHDomainException{

		try {

			return orderTemplate.getOrderSummary(date, date2,businessId);

		} catch (HHDomainException e) {

			throw e;
		}
	}


	private OrderDTO transformToOrderDTO(OrderDBObject orderDBObject) {

		if(orderDBObject==null) return null;
		OrderDTO orderDTO = new OrderDTO();
		orderDTO.setAcceptedDateTime(orderDBObject.getAcceptedDateTime());
		orderDTO.setBusinessId(orderDBObject.getBusinessId());
		orderDTO.setBusinessName(orderDBObject.getBusinessName());
		orderDTO.setCompletedDateTime(orderDBObject.getCompletedDateTime());
		orderDTO.setCoupon(orderDBObject.getCoupon());
		orderDTO.setCreatedDateTime(orderDBObject.getCreatedDateTime());
		orderDTO.setCustomerId(orderDBObject.getCustomerId());
		orderDTO.setCustomerName(orderDBObject.getCustomerName());
		orderDTO.setDiscount(orderDBObject.getDiscount());
		orderDTO.setFinalPrice(orderDBObject.getFinalPrice());
		orderDTO.setGstPrice(orderDBObject.getGstPrice());
		orderDTO.setItems(orderDBObject.getItems());
		orderDTO.setOrderId(orderDBObject.getOrderId());
		orderDTO.setOrderStatus(orderDBObject.getOrderStatus().toString());
		orderDTO.setPaymentId(orderDBObject.getPaymentId());
		orderDTO.setPaymentStatus(orderDBObject.getPaymentStatus().toString());
		orderDTO.setPrice(orderDBObject.getPrice());
		orderDTO.setRejectedDateTime(orderDBObject.getRejectedDateTime());
		orderDTO.setRejectedReason(orderDBObject.getRejectedReason());
		orderDTO.setPreparedDateTime(orderDBObject.getPreparedDateTime());
		orderDTO.setVerifiedDateTime(orderDBObject.getVerifiedDateTime());
		orderDTO.setVerificationCode(orderDBObject.getVerificationCode());
		orderDTO.setEta(orderDBObject.getEta());
		orderDTO.setEtaUpdatedTime(orderDBObject.getEtaUpdatedTime());
		orderDTO.setExpectedArrivalTime(orderDBObject.getExpectedArrivalTime());
		orderDTO.setRazorpayPaymentId(orderDBObject.getRazorpayPaymentId());
		orderDTO.setRejectedBy(orderDBObject.getRejectedBy());
		orderDTO.setRefundStatus(orderDBObject.getRefundStatus());
		orderDTO.setRefundAmount(orderDBObject.getRefundAmount());
		orderDTO.setRefundInitiatedAt(orderDBObject.getRefundInitiatedAt());
		orderDTO.setRefundCompletedAt(orderDBObject.getRefundCompletedAt());
		orderDTO.setRefundReference(orderDBObject.getRefundReference());
		orderDTO.setRefundFailureReason(orderDBObject.getRefundFailureReason());
		return orderDTO;
	}

	private OrderDBObject transformToOrderDBObject(OrderDTO orderDTO) {

		OrderDBObject orderDBJ = new OrderDBObject();
		orderDBJ.setAcceptedDateTime(orderDTO.getAcceptedDateTime());
		orderDBJ.setBusinessId(orderDTO.getBusinessId());
		orderDBJ.setBusinessName(orderDTO.getBusinessName());
		orderDBJ.setCompletedDateTime(orderDTO.getCompletedDateTime());
		orderDBJ.setCoupon(orderDTO.getCoupon());
		orderDBJ.setCreatedDateTime(orderDTO.getCreatedDateTime());
		orderDBJ.setCustomerId(orderDTO.getCustomerId());
		orderDBJ.setCustomerName(orderDTO.getCustomerName());
		orderDBJ.setDiscount(orderDTO.getDiscount());
		orderDBJ.setFinalPrice(orderDTO.getFinalPrice());
		orderDBJ.setGstPrice(orderDTO.getGstPrice());
		orderDBJ.setItems(orderDTO.getItems());
		orderDBJ.setOrderId(orderDTO.getOrderId());
		orderDBJ.setOrderStatus(Enum.valueOf(OrderDBObject.OrderStatus.class, orderDTO.getOrderStatus()));
		orderDBJ.setPaymentId(orderDTO.getPaymentId());
		orderDBJ.setPaymentStatus(Enum.valueOf(OrderDBObject.PaymentStatus.class, orderDTO.getPaymentStatus()));
		orderDBJ.setPrice(orderDTO.getPrice());
		orderDBJ.setRejectedDateTime(orderDTO.getRejectedDateTime());
		orderDBJ.setRejectedReason(orderDTO.getRejectedReason());
		orderDBJ.setPreparedDateTime(orderDTO.getPreparedDateTime());
		orderDBJ.setVerificationCode(orderDTO.getVerificationCode());
		orderDBJ.setVerifiedDateTime(orderDTO.getVerifiedDateTime());
		orderDBJ.setEta(orderDTO.getEta());
		orderDBJ.setEtaUpdatedTime(orderDTO.getEtaUpdatedTime());
		orderDBJ.setExpectedArrivalTime(orderDTO.getExpectedArrivalTime());
		orderDBJ.setRazorpayPaymentId(orderDTO.getRazorpayPaymentId());
		orderDBJ.setRejectedBy(orderDTO.getRejectedBy());
		orderDBJ.setRefundStatus(orderDTO.getRefundStatus());
		orderDBJ.setRefundAmount(orderDTO.getRefundAmount());
		orderDBJ.setRefundInitiatedAt(orderDTO.getRefundInitiatedAt());
		orderDBJ.setRefundCompletedAt(orderDTO.getRefundCompletedAt());
		orderDBJ.setRefundReference(orderDTO.getRefundReference());
		orderDBJ.setRefundFailureReason(orderDTO.getRefundFailureReason());
		return orderDBJ;
	}

}
