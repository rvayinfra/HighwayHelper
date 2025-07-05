package com.startup.HighwayHelper.mongo.model;

import org.springframework.data.annotation.Id;

import lombok.Data;

@Data
@org.springframework.data.mongodb.core.mapping.Document(collection = "CouponUsage")
public class CouponUsage {

	 @Id
	    private String id;

	    private String couponCode;
	    private String userId;
	    private int usedCount = 0;
}
