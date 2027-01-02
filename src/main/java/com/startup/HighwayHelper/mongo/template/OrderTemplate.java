package com.startup.HighwayHelper.mongo.template;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.ComparisonOperators;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.aggregation.DateOperators;
import org.springframework.data.mongodb.core.aggregation.GroupOperation;
import org.springframework.data.mongodb.core.aggregation.MatchOperation;
import org.springframework.data.mongodb.core.aggregation.ProjectionOperation;
import org.springframework.data.mongodb.core.aggregation.SortOperation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.OrderDBObject;
import com.startup.HighwayHelper.mongo.model.OrderDBObject.OrderDBObjectPaths;
import com.startup.HighwayHelper.response.OrderSummaryResponse;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;


@Component
public class OrderTemplate extends AbstractMongoTemplate {

	
	public OrderDBObject save(OrderDBObject orderDBObject) throws HHDomainException {
		OrderDBObject orderDBObj = null;
		try {
			orderDBObj = mongoOps().save(orderDBObject);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return orderDBObj;

	}

	/** Replaces the customer name on all of a customer's orders (account deletion). Returns how many changed. */
	public long anonymiseCustomer(String customerId, String replacementName) throws HHDomainException {
		try {
			return mongoOps().updateMulti(
					new Query(Criteria.where(OrderDBObject.OrderDBObjectPaths.CUSTOMERID).is(customerId)),
					new org.springframework.data.mongodb.core.query.Update().set("customerName", replacementName),
					OrderDBObject.class).getModifiedCount();
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	/**
	 * A customer's paid orders whose status is (in=true) or is not (in=false) one of the given statuses,
	 * newest first. skip/limit page the result; limit 0 means no limit.
	 */
	public List<OrderDBObject> findPaidCustomerOrders(String customerId, List<String> statuses, boolean in, int skip,
			int limit) throws HHDomainException {
		try {
			Query query = new Query(paidCustomerOrders(customerId, statuses, in))
					.with(Sort.by(Sort.Order.desc(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME))).skip(skip);
			if (limit > 0) {
				query.limit(limit);
			}
			return mongoOps().find(query, OrderDBObject.class);
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	public long countPaidCustomerOrders(String customerId, List<String> statuses, boolean in) throws HHDomainException {
		try {
			return mongoOps().count(new Query(paidCustomerOrders(customerId, statuses, in)), OrderDBObject.class);
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	private Criteria paidCustomerOrders(String customerId, List<String> statuses, boolean in) {
		Criteria status = Criteria.where(OrderDBObject.OrderDBObjectPaths.ORDERSTATUS);
		return new Criteria().andOperator(Criteria.where(OrderDBObject.OrderDBObjectPaths.CUSTOMERID).is(customerId),
				Criteria.where(OrderDBObject.OrderDBObjectPaths.PAYMENTSTATUS)
						.is(OrderDBObject.PaymentStatus.SUCCCESSFULL.name()),
				in ? status.in(statuses) : status.nin(statuses));
	}

	public OrderDBObject findbyId(String orderId) throws HHDomainException {
		OrderDBObject orderDBObj = null;
		try {
			orderDBObj = mongoOps().findById(orderId, OrderDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return orderDBObj;

	}
	
	/** The newest order whose field equals the value, or null. */
	public OrderDBObject findOneBy(String field, String value) throws HHDomainException {
		try {
			Query query = new Query(Criteria.where(field).is(value));
			query.with(Sort.by(Sort.Order.desc(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME)));
			return mongoOps().findOne(query, OrderDBObject.class);
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	public OrderDBObject findbyPaymentId(String paymentId) throws HHDomainException {
		OrderDBObject orderDBObj = null;
		try {
			Criteria criteria = new Criteria().andOperator(
					Criteria.where(OrderDBObject.OrderDBObjectPaths.PAYMENTID).is(paymentId));

			Query query = new Query(criteria);
			Sort sort = Sort.by(Sort.Order.desc(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME));
			query.with(sort);
			orderDBObj = mongoOps().findOne(query, OrderDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return orderDBObj;

	}
	
	/***
	 * Returns orders based on customer id in sorted manner of descending order created time
	 * @param customerId
	 * @return
	 * @throws HHDomainException
	 */
	public List<OrderDBObject> findAllbyCustomerID(String customerId) throws HHDomainException {
		List<OrderDBObject> orders = null;
		try {
			Criteria criteria = new Criteria().andOperator(
					Criteria.where(OrderDBObject.OrderDBObjectPaths.CUSTOMERID).is(customerId));

			Query query = new Query(criteria);
			Sort sort = Sort.by(Sort.Order.desc(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME));
			query.with(sort);
			orders = mongoOps().find(query, OrderDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return orders;

	}
	
	/***
	 * Returns orders based on business id in sorted manner of descending order created time
	 * @param businessId
	 * @return
	 * @throws HHDomainException
	 */
	public List<OrderDBObject> findAllbyBusinessId(String businessId) throws HHDomainException {
		List<OrderDBObject> orders = null;
		try {
			Criteria criteria = new Criteria().andOperator(
					Criteria.where(OrderDBObject.OrderDBObjectPaths.BUSINESSID).is(businessId));

			Query query = new Query(criteria);
			Sort sort = Sort.by(Sort.Order.desc(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME));
			query.with(sort);
			orders = mongoOps().find(query, OrderDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return orders;
	}
	
	/***
	 * Returns orders based on business id for today in sorted manner of descending order created time
	 * @param businessId
	 * @return
	 * @throws HHDomainException
	 */
	public List<OrderDBObject> findOrdersByBusinessIdAndCreatedDate(String businessId,Date startDate,Date endDate) throws HHDomainException {
		List<OrderDBObject> orders = null;
		try {
			Criteria criteria = new Criteria().andOperator(
					Criteria.where(OrderDBObject.OrderDBObjectPaths.BUSINESSID).is(businessId),
					Criteria.where(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME).gte(startDate).lt(endDate));

			Query query = new Query(criteria);
			Sort sort = Sort.by(Sort.Order.desc(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME));
			query.with(sort);
			orders = mongoOps().find(query, OrderDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return orders;
	}

	/***
	 * Returns new orders which are yet to be accepted by restraunt. Should be used to fetch the new orders.
	 * @param businessId
	 * @return
	 * @throws HHDomainException 
	 */
	public List<OrderDBObject> findNewOrdersByBusinessId(String businessId,Instant ordersAfterTime) throws HHDomainException{
		
		List<OrderDBObject> orders = null;
		try {
			Criteria criteria = new Criteria().andOperator(
					Criteria.where(OrderDBObject.OrderDBObjectPaths.BUSINESSID).is(businessId),
					Criteria.where(OrderDBObject.OrderDBObjectPaths.ORDERSTATUS).in(OrderDBObject.OrderStatus.CREATED.name()),
					Criteria.where(OrderDBObject.OrderDBObjectPaths.PAYMENTSTATUS).in(OrderDBObject.PaymentStatus.SUCCCESSFULL),
					Criteria.where(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME).gt(ordersAfterTime));

			Query query = new Query(criteria);
			Sort sort = Sort.by(Sort.Order.asc(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME));
			query.with(sort);
			orders = mongoOps().find(query, OrderDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return orders;
		
	}
	
	
	/***
	 * Counts paid orders of a business that are still in progress (not completed or rejected).
	 */
	public long countActiveOrdersByBusinessId(String businessId) throws HHDomainException {
		try {
			Criteria criteria = new Criteria().andOperator(
					Criteria.where(OrderDBObject.OrderDBObjectPaths.BUSINESSID).is(businessId),
					Criteria.where(OrderDBObject.OrderDBObjectPaths.PAYMENTSTATUS)
							.is(OrderDBObject.PaymentStatus.SUCCCESSFULL.name()),
					Criteria.where(OrderDBObject.OrderDBObjectPaths.ORDERSTATUS)
							.nin(Arrays.asList(OrderDBObject.OrderStatus.COMPLETED.name(),
									OrderDBObject.OrderStatus.REJECTED.name())));
			return mongoOps().count(new Query(criteria), OrderDBObject.class);
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	public OrderDBObject findRunningOrderByCustomerID(String customerID) throws HHDomainException{
		
		OrderDBObject order = null;
		try {
			ZoneId zoneId = ZoneId.systemDefault();

			Date startOfToday = Date.from(
			        LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant()
			);

			Date endOfToday = Date.from(
			        LocalDate.now(zoneId).plusDays(1).atStartOfDay(zoneId).toInstant()
			);

			Criteria criteria = new Criteria().andOperator(
					Criteria.where(OrderDBObject.OrderDBObjectPaths.CUSTOMERID).is(customerID),
					// Only paid orders are running orders; failed or never-paid ones are left out
					Criteria.where(OrderDBObject.OrderDBObjectPaths.PAYMENTSTATUS)
							.is(OrderDBObject.PaymentStatus.SUCCCESSFULL.name()),
					//Condition filtering out the non completed orders
					Criteria.where(OrderDBObject.OrderDBObjectPaths.ORDERSTATUS)
					.nin(Arrays.asList(OrderDBObject.OrderStatus.COMPLETED.name(),
							OrderDBObject.OrderStatus.REJECTED.name())),
					Criteria.where(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME)
	                .gte(startOfToday)
	                .lt(endOfToday));

			Query query = new Query(criteria).limit(1);
			Sort sort = Sort.by(Sort.Order.asc(OrderDBObject.OrderDBObjectPaths.CREATEDDATETIME));
			query.with(sort);
			order = mongoOps().findOne(query, OrderDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return order;
		
	}
	
	public OrderSummaryResponse getOrderSummary(Date from, Date to, String businessId)
			throws HHDomainException {

		OrderSummaryResponse orderSummary = null;

		try {

			// Match stage: filter by date range and businessId
			MatchOperation match = Aggregation.match(Criteria.where(OrderDBObjectPaths.CREATEDDATETIME).gte(from)
					.lte(to).and(OrderDBObjectPaths.BUSINESSID).is(businessId));

			// Project stage: groupDate + fields
			ProjectionOperation project = Aggregation.project()
					.and(OrderDBObjectPaths.FINALPRICE).as("orderAmount").and(OrderDBObjectPaths.ORDERSTATUS)
					.as("orderStatus");

			// Group stage: cancelled and non-cancelled orders
			GroupOperation group = Aggregation.group()
					// Cancelled orders
					.sum(ConditionalOperators.when(ComparisonOperators.Eq.valueOf(OrderDBObjectPaths.ORDERSTATUS)
							.equalToValue(OrderDBObject.OrderStatus.REJECTED.name())).then(1).otherwise(0))
					.as("cancelledOrdersCount")
					.sum(ConditionalOperators
							.when(ComparisonOperators.Eq.valueOf(OrderDBObjectPaths.ORDERSTATUS)
									.equalToValue(OrderDBObject.OrderStatus.REJECTED.name()))
							.thenValueOf("orderAmount").otherwise(0))
					.as("cancelledOrdersAmount")
					// Non-cancelled orders
					.sum(ConditionalOperators.when(ComparisonOperators.Ne.valueOf(OrderDBObjectPaths.ORDERSTATUS)
							.notEqualToValue(OrderDBObject.OrderStatus.REJECTED.name())).then(1).otherwise(0))
					.as("ordersCount")
					.sum(ConditionalOperators
							.when(ComparisonOperators.Ne.valueOf(OrderDBObjectPaths.ORDERSTATUS)
									.notEqualToValue(OrderDBObject.OrderStatus.REJECTED.name()))
							.thenValueOf("orderAmount").otherwise(0))
					.as("ordersAmount");

			// Final projection with calculations (safe rounding)
			ProjectionOperation finalProjection = Aggregation.project().andExpression("round(ifNull(ordersAmount,0)*0.01)")
					.as("ordersAmount").and("ordersCount").as("ordersCount").andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01)")
					.as("cancelledOrdersAmount").and("cancelledOrdersCount").as("cancelledOrdersCount")
					// Orders calculations
					.andExpression("round(ifNull(ordersAmount,0)*0.01 * 0.95, 2)").as("orders.totalSales")
					.andExpression("round(ifNull(ordersAmount,0)*0.01 * 0.95 * 0.10, 2)").as("orders.commission")
					.andExpression("round(ifNull(ordersAmount,0)*0.01 * 0.95 * 0.05, 2)").as("orders.gst")
					.andExpression("round(ifNull(ordersAmount,0)*0.01 * 0.95 * 0.10 * 0.18, 2)").as("orders.commissionGst")
					.andExpression(
							"round(ifNull(ordersAmount,0)*0.01 * 0.95 - (ifNull(ordersAmount,0)*0.01 * 0.95 * 0.10 + ifNull(ordersAmount,0)*0.01 * 0.95 * 0.10 * 0.18), 2)")
					.as("orders.payout")
					// Cancellations calculations
//					.andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95, 2)").as("cancellations.totalSales")
//					.andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.10, 2)")
//					.as("cancellations.commission")
//					.andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.05, 2)").as("cancellations.gst")
//					.andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.10 * 0.18, 2)")
//					.as("cancellations.commissionGst")
//					.andExpression(
//							"round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 - (ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.10 + ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.10 * 0.18), 2)")
//					.as("cancellations.payout")
					;

			// Build aggregation pipeline
			Aggregation aggregation = Aggregation.newAggregation(match, project, group, finalProjection);
			System.out.println(aggregation);

			// Execute aggregation (debugger-safe)
			try {
				orderSummary = mongoOps().aggregate(aggregation, OrderDBObject.class, OrderSummaryResponse.class)
						.getUniqueMappedResult();
			} catch (Exception mongoEx) {
				// Print full MongoDB exception to console
				mongoEx.printStackTrace();
				throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
						"MongoDB aggregation failed: " + mongoEx.getMessage());
			}

		} catch (Exception e) {
			e.printStackTrace();
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}

		return orderSummary!=null?orderSummary:new OrderSummaryResponse();
	}
	
	public List<OrderSummaryResponse> getOrderSummaryReport(Date from, Date to, String businessId, String groupBy)
			throws HHDomainException {

		List<OrderSummaryResponse> orderSummary = Collections.emptyList();

		try {

			// Decide date format
			String dateFormat = "day".equalsIgnoreCase(groupBy) ? "%Y-%m-%d" : "%Y-%m";

			// Match stage: filter by date range and businessId
			MatchOperation match = Aggregation.match(Criteria.where(OrderDBObjectPaths.CREATEDDATETIME).gte(from)
					.lte(to).and(OrderDBObjectPaths.BUSINESSID).is(businessId));

			// Project stage: groupDate + fields
			ProjectionOperation project = Aggregation.project()
					.and(DateOperators.dateOf(OrderDBObjectPaths.CREATEDDATETIME).toString(dateFormat)).as("groupDate")
					.and(OrderDBObjectPaths.FINALPRICE).as("orderAmount").and(OrderDBObjectPaths.ORDERSTATUS)
					.as("orderStatus");

			// Group stage: cancelled and non-cancelled orders
			GroupOperation group = Aggregation.group("groupDate")
					// Cancelled orders
					.sum(ConditionalOperators.when(ComparisonOperators.Eq.valueOf(OrderDBObjectPaths.ORDERSTATUS)
							.equalToValue(OrderDBObject.OrderStatus.REJECTED.name())).then(1).otherwise(0))
					.as("cancelledOrdersCount")
					.sum(ConditionalOperators
							.when(ComparisonOperators.Eq.valueOf(OrderDBObjectPaths.ORDERSTATUS)
									.equalToValue(OrderDBObject.OrderStatus.REJECTED.name()))
							.thenValueOf("orderAmount").otherwise(0))
					.as("cancelledOrdersAmount")
					// Non-cancelled orders
					.sum(ConditionalOperators.when(ComparisonOperators.Ne.valueOf(OrderDBObjectPaths.ORDERSTATUS)
							.notEqualToValue(OrderDBObject.OrderStatus.REJECTED.name())).then(1).otherwise(0))
					.as("ordersCount")
					.sum(ConditionalOperators
							.when(ComparisonOperators.Ne.valueOf(OrderDBObjectPaths.ORDERSTATUS)
									.notEqualToValue(OrderDBObject.OrderStatus.REJECTED.name()))
							.thenValueOf("orderAmount").otherwise(0))
					.as("ordersAmount");

			// Final projection with calculations (safe rounding)
			ProjectionOperation finalProjection = Aggregation.project().and("_id").as("period").andExpression("round(ifNull(ordersAmount,0)*0.01)")
					.as("ordersAmount").and("ordersCount").as("ordersCount").andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01)")
					.as("cancelledOrdersAmount").and("cancelledOrdersCount").as("cancelledOrdersCount")
					// Orders calculations
					.andExpression("round(ifNull(ordersAmount,0)*0.01 * 0.95, 2)").as("orders.totalSales")
					.andExpression("round(ifNull(ordersAmount,0)*0.01 * 0.95 * 0.10, 2)").as("orders.commission")
					.andExpression("round(ifNull(ordersAmount,0)*0.01 * 0.95 * 0.05, 2)").as("orders.gst")
					.andExpression("round(ifNull(ordersAmount,0)*0.01 * 0.95 * 0.10 * 0.18, 2)").as("orders.commissionGst")
					.andExpression(
							"round(ifNull(ordersAmount,0)*0.01 * 0.95 - (ifNull(ordersAmount,0)*0.01 * 0.95 * 0.10 + ifNull(ordersAmount,0)*0.01 * 0.95 * 0.10 * 0.18), 2)")
					.as("orders.payout")
					// Cancellations calculations
					/*.andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95, 2)").as("cancellations.totalSales")
					.andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.10, 2)")
					.as("cancellations.commission")
					.andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.05, 2)").as("cancellations.gst")
					.andExpression("round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.10 * 0.18, 2)")
					.as("cancellations.commissionGst")
					.andExpression(
							"round(ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 - (ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.10 + ifNull(cancelledOrdersAmount,0)*0.01 * 0.95 * 0.10 * 0.18), 2)")
					.as("cancellations.payout")*/;
			
			SortOperation sort = Aggregation.sort(Sort.by(Sort.Direction.DESC, "_id")); 
			
			// Build aggregation pipeline
			Aggregation aggregation = Aggregation.newAggregation(match, project, group, sort, finalProjection);
			System.out.println(aggregation);

			// Execute aggregation (debugger-safe)
			try {
				orderSummary = mongoOps().aggregate(aggregation, OrderDBObject.class, OrderSummaryResponse.class)
						.getMappedResults();
			} catch (Exception mongoEx) {
				// Print full MongoDB exception to console
				mongoEx.printStackTrace();
				throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
						"MongoDB aggregation failed: " + mongoEx.getMessage());
			}

		} catch (Exception e) {
			e.printStackTrace();
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}

		return orderSummary;
	}

}
