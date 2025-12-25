package com.startup.HighwayHelper.security.config;

import lombok.Data;

@Data
public class User {

	private String userName;
	
	//Will be populated only for business roles
	private String businessId;
	
	//will be populated only for customers
	private String userId;
}
