package com.startup.HighwayHelper.request;

import java.util.Date;
import java.util.List;

import lombok.Data;
@Data
public class CouponReuqest {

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
    private List<String> applicableRestaurantIds;
}
