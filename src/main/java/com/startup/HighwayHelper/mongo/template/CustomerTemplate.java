package com.startup.HighwayHelper.mongo.template;

import java.math.BigInteger;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.CustomerDBObject;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

@Component
public class CustomerTemplate extends AbstractMongoTemplate {

	public CustomerDBObject save(CustomerDBObject userObject) throws HHDomainException {
		CustomerDBObject savedObject = null;
		try {
			savedObject = mongoOps().save(userObject);
		} catch (Exception e) {

			if (e instanceof DuplicateKeyException) {

				throw new HHDomainException(HighwayHelperConstants.MOBILE_NUMBER_ALREADY_EXISTS_CODE,
						HighwayHelperConstants.MOBILE_NUMBER_ALREADY_EXISTS_MESSAGE);
			}

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return savedObject;

	}

	/** Hard deletes the customer document. */
	public void deleteById(String customerId) throws HHDomainException {
		try {
			mongoOps().remove(new Query(Criteria.where("_id").is(new org.bson.types.ObjectId(customerId))),
					CustomerDBObject.class);
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	public CustomerDBObject findByMobileNumber(BigInteger mobileNumber) throws HHDomainException {
		CustomerDBObject customerDBObject = null;
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where(CustomerDBObject.CustomerDBObjectPaths.MOBILENUMBER).is(mobileNumber));
			customerDBObject = mongoOps().findOne(query, CustomerDBObject.class);

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}

		if (customerDBObject == null) {
			throw new HHDomainException(HighwayHelperConstants.CUSTOMER_NOT_FOUND_CODE,
					HighwayHelperConstants.CUSTOMER_NOT_FOUND_MESSAGE);
		}
		return customerDBObject;

	}

	public CustomerDBObject findbyDeviceId(String deviceId) throws HHDomainException {
		CustomerDBObject customerDBObject = null;
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where(CustomerDBObject.CustomerDBObjectPaths.DEVICEID).is(deviceId));
			customerDBObject = mongoOps().findOne(query, CustomerDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		if (customerDBObject == null) {
			throw new HHDomainException(HighwayHelperConstants.CUSTOMER_NOT_FOUND_CODE,
					HighwayHelperConstants.CUSTOMER_NOT_FOUND_MESSAGE);
		}
		return customerDBObject;

	}

	public CustomerDBObject findbyId(String userId) throws HHDomainException {
		CustomerDBObject CustomerDBObject = null;
		try {
			CustomerDBObject = mongoOps().findById(userId, CustomerDBObject.class);

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}

		if (CustomerDBObject == null) {
			throw new HHDomainException(HighwayHelperConstants.CUSTOMER_NOT_FOUND_CODE,
					HighwayHelperConstants.CUSTOMER_NOT_FOUND_MESSAGE);
		}
		return CustomerDBObject;
	}
	
	public List<CustomerDBObject> findAll() throws HHDomainException {
		List<CustomerDBObject> customerDBObjectList = null;
		try {
			customerDBObjectList = mongoOps().findAll(CustomerDBObject.class);

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return customerDBObjectList;
	}
}
