package com.startup.HighwayHelper.dto;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.startup.HighwayHelper.mongo.model.Address;
import com.startup.HighwayHelper.mongo.model.Certificate;
import com.startup.HighwayHelper.mongo.model.Document;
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
