package com.startup.HighwayHelper.mongo.model;

import java.util.Date;
import java.util.List;
import org.springframework.data.annotation.Id;

import lombok.Data;

@Data
@org.springframework.data.mongodb.core.mapping.Document(collection = "Coupons")
public class CouponDBObject {
	    @Id
	    private String id;

	    private String code;               // e.g., "FOOD20"
	    private String description;

	    private Double discountPercent;    // e.g., 20.0
	    private Double maxDiscountAmount;  // e.g., 100.0
	    private Double flatDiscountAmount; // Optional. Only one of flat/percent should be used.

	    private Double minOrderValue;

	    private Date expiryDate;
	    private boolean active = true;

	    private int maxUsesPerUser = 1;

	    private List<String> applicableUserIds;       // User IDs who can use this coupon
	    private List<String> applicableRestaurantIds; // Restaurant IDs where coupon applies
	    
	    public static class CouponDBObjectPaths{

			public static final String CODE = "code";
			public static final String ID = "id";
			public static final String EXPIRY_DATE = "expiryDate";
			public static final String ACTIVE = "active";
	    }
	}

