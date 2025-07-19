package com.startup.HighwayHelper.controller;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.CouponDBObject;
import com.startup.HighwayHelper.mongo.service.CouponDomainService;
import com.startup.HighwayHelper.request.CouponReuqest;
import com.startup.HighwayHelper.request.CouponValidationRequest;
import com.startup.HighwayHelper.response.CouponListResponse;
import com.startup.HighwayHelper.response.CouponValidateResponse;
import com.startup.HighwayHelper.response.Response;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

import lombok.extern.slf4j.Slf4j;

@RestController
@Slf4j
@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER','SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER','SCOPE_CUSTOMER')")
public class CouponController {
	
	@Autowired
	CouponDomainService couponService;
	
	@GetMapping("/coupons/getAll")
    public CouponListResponse getActiveCoupons() throws HHDomainException {
		List<CouponDBObject> couponList=new ArrayList<>();
        try {
        	couponList= couponService.findByActiveTrue().stream()
			        .filter(c -> c.getExpiryDate().after(new Date()))
			        .toList();
		} catch (HHDomainException e) {
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
        return new CouponListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE,couponList);
    }
	
	@PostMapping("/coupons/create")
    public Response createCoupon(@RequestBody CouponReuqest request) throws HHDomainException {

		
        try {
			if (couponService.findByCode(request.getCode())!=null) {
			    return new Response("400", "Coupon code already exists");
			}
		} catch (HHDomainException e) {
			log.debug("couponcode not found");
		}

        if (request.getDiscountPercent() != null && request.getFlatDiscountAmount() != null) {
            return new Response("400", "Provide either discountPercent or flatDiscountAmount, not both");
        }

        if (request.getDiscountPercent() == null && request.getFlatDiscountAmount() == null) {
            return new Response("400", "Provide at least one type of discount");
        }

        CouponDBObject coupon = new CouponDBObject();
        coupon.setCode(request.getCode());
        coupon.setDescription(request.getDescription());
        coupon.setDiscountPercent(request.getDiscountPercent());
        coupon.setMaxDiscountAmount(request.getMaxDiscountAmount());
        coupon.setFlatDiscountAmount(request.getFlatDiscountAmount());
        coupon.setMinOrderValue(request.getMinOrderValue());
        coupon.setExpiryDate(request.getExpiryDate());
        coupon.setActive(true);
        coupon.setMaxUsesPerUser(request.getMaxUsesPerUser());
        coupon.setApplicableUserIds(request.getApplicableUserIds());
        coupon.setApplicableRestaurantIds(request.getApplicableRestaurantIds());

        couponService.save(coupon);

        return new Response("200", "Coupon created successfully");
    }
	
	@PostMapping("/coupons/validate")
	public CouponValidateResponse validateCoupon(@RequestBody CouponValidationRequest req) throws HHDomainException {
	    CouponDBObject coupon = couponService.findByCode(req.getCode());

	    if (coupon==null) return new CouponValidateResponse("400","Coupon not found");

	    // Expired or inactive
	    if (!coupon.isActive() || coupon.getExpiryDate().before(new Date())) {
	        return new CouponValidateResponse("400","Coupon expired or inactive");
	    }

	    // Minimum order
	    if (req.getOrderAmount() < coupon.getMinOrderValue()) {
	        return new CouponValidateResponse("400","Minimum order not met");
	    }

	    // Restaurant restriction
	    if (coupon.getApplicableRestaurantIds() != null && !coupon.getApplicableRestaurantIds().isEmpty()) {
	        if (!coupon.getApplicableRestaurantIds().contains(req.getBusinessId())) {
	            return new CouponValidateResponse("400","Coupon not valid for this restaurant");
	        }
	    }

	    // User restriction
	    if (coupon.getApplicableUserIds() != null && !coupon.getApplicableUserIds().isEmpty()) {
	        if (!coupon.getApplicableUserIds().contains(req.getUserId())) {
	            return new CouponValidateResponse("400","Coupon not available for this user");
	        }
	    }

	    // Check usage
//	    CouponUsage usage = usageRepo
//	        .findByCouponCodeAndUserId(coupon.getCode(), req.getUserId())
//	        .orElse(new CouponUsage());
//
//	    if (usage.getUsedCount() >= coupon.getMaxUsesPerUser()) {
//	        return bad("Coupon usage limit reached for this user");
//	    }

	    // Calculate discount
	    double discount = 0;
	    if (coupon.getFlatDiscountAmount() != null) {
	        discount = coupon.getFlatDiscountAmount();
	    } else if (coupon.getDiscountPercent() != null) {
	        discount = req.getOrderAmount() * (coupon.getDiscountPercent() / 100.0);
	        if (coupon.getMaxDiscountAmount() != null) {
	            discount = Math.min(discount, coupon.getMaxDiscountAmount());
	        }
	    }

	    return new CouponValidateResponse("200","discount applied successfully",discount);
	}

}
