package com.startup.HighwayHelper.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.startup.HighwayHelper.mongo.model.Address;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Where the customer goes to collect an order: the restaurant's contact and location,
 * returned with the customer's orders so the app can show the route after a reinstall
 * or on another device (customers cannot call /getBusiness).
 */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RestaurantInfo {

	private String name;
	private String phoneNo;
	private String line1;
	private String line2;
	private String landmark;
	private String district;
	private String state;
	private String pincode;
	private Double latitude;
	private Double longitude;

	public static RestaurantInfo of(BusinessDBObject business) {
		if (business == null) {
			return null;
		}
		RestaurantInfo info = new RestaurantInfo();
		info.setName(business.getName());
		info.setPhoneNo(business.getPhoneNo());
		Address a = business.getAddress();
		if (a != null) {
			info.setLine1(a.getLine1());
			info.setLine2(a.getLine2());
			info.setLandmark(a.getLandmark());
			info.setDistrict(a.getDistrict());
			info.setState(a.getState());
			info.setPincode(a.getPincode());
			if (a.getPoint() != null && a.getPoint().getCoordinates() != null) {
				// The stored point is longitude, latitude
				info.setLongitude(a.getPoint().getCoordinates().getValues().get(0));
				info.setLatitude(a.getPoint().getCoordinates().getValues().get(1));
			} else if (a.getLocation() != null) {
				info.setLatitude(a.getLocation().getLatitude());
				info.setLongitude(a.getLocation().getLongitude());
			}
		}
		return info;
	}
}
