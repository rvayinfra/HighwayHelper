package com.startup.HighwayHelper.mongo.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.CouponDBObject;
import com.startup.HighwayHelper.mongo.template.CouponTemplate;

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
	
	public List<CouponDBObject> findByActiveTrue() throws HHDomainException {

		try {

			return couponTemplate.findByActive();

		} catch (HHDomainException e) {

			throw e;
		}

	}
}
