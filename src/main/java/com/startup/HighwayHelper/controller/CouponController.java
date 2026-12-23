package com.startup.HighwayHelper.controller;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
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

import io.swagger.v3.oas.annotations.Operation;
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
			        .filter(c -> c.isActive() && (c.getExpiryDate() == null || c.getExpiryDate().after(new Date())))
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
	
	@Operation(summary = "Activates or deactivates a coupon. Inactive coupons are hidden from /coupons/getAll and give no discount in validation or order creation.")
	@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER')")
	@PutMapping("/coupons/{code}/status")
	public Response updateCouponStatus(@PathVariable String code, @RequestParam(name = "active") boolean active)
			throws HHDomainException {
		log.info("Received a request to set coupon " + code + " active=" + active);
		if (!couponService.updateActiveStatus(code, active)) {
			return new Response(HighwayHelperConstants.COUPONCODE_NOT_EXISTS_CODE,
					HighwayHelperConstants.COUPONCODE_NOT_EXISTS_MESSAGE);
		}
		return new Response(HighwayHelperConstants.HH_COUPON_STATUS_UPDATED_CODE,
				active ? HighwayHelperConstants.HH_COUPON_ACTIVATED_MESSAGE
						: HighwayHelperConstants.HH_COUPON_DEACTIVATED_MESSAGE);
	}

	@PostMapping("/coupons/validate")
	public CouponValidateResponse validateCoupon(@RequestBody CouponValidationRequest req) throws HHDomainException {
	    CouponDBObject coupon = couponService.findByCodeOrNull(req.getCode());

	    // Same rules as order creation (active, expiry, minimum order, restaurant, user)
	    String reason = couponService.getCouponRejectionReason(coupon, req.getBusinessId(), req.getUserId(),
	            req.getOrderAmount());
	    if (reason != null) {
	        return new CouponValidateResponse("400", reason);
	    }

	    // Check usage
//	    CouponUsage usage = usageRepo
//	        .findByCouponCodeAndUserId(coupon.getCode(), req.getUserId())
//	        .orElse(new CouponUsage());
//
//	    if (usage.getUsedCount() >= coupon.getMaxUsesPerUser()) {
//	        return bad("Coupon usage limit reached for this user");
//	    }

	    double discount = couponService.calculateDiscount(coupon, req.getOrderAmount());

	    return new CouponValidateResponse("200","discount applied successfully",discount);
	}

}
