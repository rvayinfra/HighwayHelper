package com.startup.HighwayHelper.response;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Restaurants Visited screen: one entry per restaurant, most recent visit first. */
@Data
@NoArgsConstructor
@JsonRootName("RestaurantsVisitedResponse")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RestaurantsVisitedResponse {

	String code;
	String message;
	List<VisitedRestaurant> restaurants;

	public RestaurantsVisitedResponse(String code, String message) {
		this.code = code;
		this.message = message;
	}

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public static class VisitedRestaurant {
		String businessId;
		String name;
		// null until the restaurant has a rating
		Double rating;
		// First restaurant image; download with GET /images/businessImages?imageId=&businessId=
		String coverImageId;
		int orderCount;
		Date lastOrderDateTime;
	}
}
