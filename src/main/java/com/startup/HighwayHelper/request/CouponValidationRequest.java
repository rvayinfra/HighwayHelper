package com.startup.HighwayHelper.request;

import lombok.Data;

@Data
public class CouponValidationRequest {
	
	private String code;
    private double orderAmount;
    private String userId;
    private String businessId;
}
