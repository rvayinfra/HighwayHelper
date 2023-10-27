package com.startup.HighwayHelper.dto;

import java.util.Date;

import com.startup.HighwayHelper.mongo.model.Address;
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
}
