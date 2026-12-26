package com.startup.HighwayHelper.dto;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.startup.HighwayHelper.mongo.model.Address;
import com.startup.HighwayHelper.mongo.model.Certificate;
import com.startup.HighwayHelper.mongo.model.Document;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
import com.startup.HighwayHelper.mongo.model.UserInfo;

import lombok.Data;

@Data
public class BusinessDTO {

	private String id;

	private String type;

	private String name;

	private String phoneNo;

	private Address address;

	private UserInfo ownerInfo;

	private Date createdDate;

	private Date updatedDate;

	private String approvalStatus;

	private Boolean eligibleForSecondLevelApproval;

	private List<Certificate> certificates;

	private Map<String, Object> approvalData;

	private List<Document> images;

	private String secondLevelApprovalStatus;

	private Boolean temporarilyClosed;

	private Double rating;

	private Date reopenAt;

	// Menu sessions (defaults when the business has not set any)
	private List<SessionTiming> sessionTimings;

	private List<java.time.DayOfWeek> weeklyOff;

	// Computed at response time from the enabled sessions, weekly off and temporarilyClosed
	private Boolean isOpenNow;

	// True when at least one menu item can be ordered right now; used to hide
	// restaurants with an empty customer menu, not sent in responses
	@JsonIgnore
	private boolean hasAvailableMenuItems;

	// Ordering ahead: when the customer reaches this restaurant on the route, the drive
	// time in minutes, and the latest time to order so the food is served on arrival
	private Date estimatedArrivalTime;

	private Long travelMinutes;

	private Boolean isOpenAtArrival;

	private Date orderBy;

	// True when the customer can order now and be served on arrival; used to filter
	// the customer list, not sent in responses
	@JsonIgnore
	private boolean servableOnArrival;

	// Represents extra distance to be covered if the customer
	// decides to stop a particualar restraunt
	// This data will be shown to the customer he should decide based on this
	private long extraDistanceToBeCovered;
	// Represents extra distance to be covered if the customer
	// decides to stop a particualar restraunt
	// This data will be shown to the customer he should decide based on this
	private long extraTimeWouldBeTaken;
	// This number represents the distance of restaurant in the list from
	// origin point can be used for the sorting of restaurants
	private long distanceFromOrigin;
}
