package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.dto.BusinessDTO;
import com.startup.HighwayHelper.mongo.model.CouponDBObject;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("CouponListResponse")
@Data
@AllArgsConstructor
public class CouponListResponse {

	String code;
	List<CouponDBObject> couponList;
}
