package com.startup.HighwayHelper.mongo.template;

import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.CouponDBObject;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

@Component
public class CouponTemplate extends AbstractMongoTemplate {

	public CouponDBObject save(CouponDBObject couponObject) throws HHDomainException {
		CouponDBObject savedObject = null;
		try {
			savedObject = mongoOps().save(couponObject);
		} catch (Exception e) {

			if (e instanceof DuplicateKeyException) {

				throw new HHDomainException(HighwayHelperConstants.COUPONCODE_ALREADY_EXISTS_CODE,
						HighwayHelperConstants.COUPONCODE_ALREADY_EXISTS_CODE);
			}

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return savedObject;

	}

	public CouponDBObject findByCouponCode(String couponCode) throws HHDomainException {
		CouponDBObject couponDBObject = null;
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where(CouponDBObject.CouponDBObjectPaths.CODE).is(couponCode));
			couponDBObject = mongoOps().findOne(query, CouponDBObject.class);

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}

		if (couponDBObject == null) {
			throw new HHDomainException(HighwayHelperConstants.CUSTOMER_NOT_FOUND_CODE,
					HighwayHelperConstants.CUSTOMER_NOT_FOUND_MESSAGE);
		}
		return couponDBObject;

	}
	
	/** Sets the active flag of the coupon with this code; returns the number of coupons matched. */
	public long updateActiveStatus(String couponCode, boolean active) throws HHDomainException {
		try {
			Query query = new Query(Criteria.where(CouponDBObject.CouponDBObjectPaths.CODE).is(couponCode));
			return mongoOps().updateFirst(query, new Update().set(CouponDBObject.CouponDBObjectPaths.ACTIVE, active),
					CouponDBObject.class).getMatchedCount();
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	public List<CouponDBObject> findByActive() throws HHDomainException {
		List<CouponDBObject> couponDBObject = null;
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where(CouponDBObject.CouponDBObjectPaths.ACTIVE).is(true));
			couponDBObject = mongoOps().find(query, CouponDBObject.class);

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}

		if (couponDBObject == null) {
			throw new HHDomainException(HighwayHelperConstants.CUSTOMER_NOT_FOUND_CODE,
					HighwayHelperConstants.CUSTOMER_NOT_FOUND_MESSAGE);
		}
		return couponDBObject;

	}

}
