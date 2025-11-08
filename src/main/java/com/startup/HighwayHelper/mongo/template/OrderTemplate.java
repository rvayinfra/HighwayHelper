package com.startup.HighwayHelper.mongo.template;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.OrderDBObject;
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
	public List<OrderDBObject> findNewOrdersByBusinessId(String businessId) throws HHDomainException{
		
		List<OrderDBObject> orders = null;
		try {
			Criteria criteria = new Criteria().andOperator(
					Criteria.where(OrderDBObject.OrderDBObjectPaths.BUSINESSID).is(businessId),
					Criteria.where(OrderDBObject.OrderDBObjectPaths.ORDERSTATUS).is(OrderDBObject.OrderStatus.CREATED));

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
	
	
	public OrderDBObject findRunningOrderByCustomerID(String customerID) throws HHDomainException{
		
		OrderDBObject order = null;
		try {
			Criteria criteria = new Criteria().andOperator(
					Criteria.where(OrderDBObject.OrderDBObjectPaths.CUSTOMERID).is(customerID),
					//Condition filtering out the non completed orders
					Criteria.where(OrderDBObject.OrderDBObjectPaths.ORDERSTATUS).nin(Arrays.asList(OrderDBObject.OrderStatus.COMPLETED)));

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
}
