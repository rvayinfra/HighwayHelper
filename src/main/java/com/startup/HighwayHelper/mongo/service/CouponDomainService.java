package com.startup.HighwayHelper.mongo.service;

import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.CouponDBObject;
import com.startup.HighwayHelper.mongo.template.CouponTemplate;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

@Service
public class CouponDomainService {

	

	@Autowired
	CouponTemplate couponTemplate;
	
	public CouponDBObject save(CouponDBObject couponDBObject) throws HHDomainException {

		try {

			return couponTemplate.save(couponDBObject);

		} catch (HHDomainException e) {

			throw e;
		}
	}


	public CouponDBObject findByCode(String couponCode) throws HHDomainException {

		try {

			return couponTemplate.findByCouponCode(couponCode);

		} catch (HHDomainException e) {

			throw e;
		}

	}
	
	/** Returns the coupon, or null if the code does not exist. */
	public CouponDBObject findByCodeOrNull(String couponCode) throws HHDomainException {
		try {
			return couponTemplate.findByCouponCode(couponCode);
		} catch (HHDomainException e) {
			if (HighwayHelperConstants.INTERNAL_ERROR_CODE.equals(e.getCode())) {
				throw e;
			}
			return null;
		}
	}

	/**
	 * Returns why the coupon cannot be used for this order, or null if it can. Used
	 * by both coupon validation and order creation so the rules stay the same.
	 */
	public String getCouponRejectionReason(CouponDBObject coupon, String businessId, String userId,
			double orderAmount) {
		if (coupon == null) {
			return "Coupon not found";
		}
		if (!coupon.isActive() || (coupon.getExpiryDate() != null && coupon.getExpiryDate().before(new Date()))) {
			return "Coupon expired or inactive";
		}
		if (coupon.getMinOrderValue() != null && orderAmount < coupon.getMinOrderValue()) {
			return "Minimum order not met";
		}
		if (coupon.getApplicableRestaurantIds() != null && !coupon.getApplicableRestaurantIds().isEmpty()
				&& !coupon.getApplicableRestaurantIds().contains(businessId)) {
			return "Coupon not valid for this restaurant";
		}
		if (coupon.getApplicableUserIds() != null && !coupon.getApplicableUserIds().isEmpty()
				&& !coupon.getApplicableUserIds().contains(userId)) {
			return "Coupon not available for this user";
		}
		return null;
	}

	public double calculateDiscount(CouponDBObject coupon, double orderAmount) {
		double discount = 0;
		if (coupon.getFlatDiscountAmount() != null) {
			discount = coupon.getFlatDiscountAmount();
		} else if (coupon.getDiscountPercent() != null) {
			discount = orderAmount * (coupon.getDiscountPercent() / 100.0);
			if (coupon.getMaxDiscountAmount() != null) {
				discount = Math.min(discount, coupon.getMaxDiscountAmount());
			}
		}
		// A discount can never exceed the order amount
		return Math.min(discount, orderAmount);
	}

	/** Activates or deactivates a coupon; returns false if the code does not exist. */
	public boolean updateActiveStatus(String couponCode, boolean active) throws HHDomainException {
		return couponTemplate.updateActiveStatus(couponCode, active) > 0;
	}

	public List<CouponDBObject> findByActiveTrue() throws HHDomainException {

		try {

			return couponTemplate.findByActive();

		} catch (HHDomainException e) {

			throw e;
		}

	}
}
