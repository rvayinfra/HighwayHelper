package com.startup.HighwayHelper.security.config;

import java.util.Collection;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import com.startup.HighwayHelper.mongo.model.CustomerDBObject;

public class CustomerAuthenticationToken extends UsernamePasswordAuthenticationToken {

	
	private static final long serialVersionUID = 1L;
	
	private CustomerDBObject customerObject;

	public CustomerAuthenticationToken(CustomerDBObject userObject , Object userId, Object deviceId) {
		//Initializes the token with Authorized as false
		super(userId, deviceId);
		this.customerObject = userObject;
	}
	
	public CustomerAuthenticationToken(Object userId, Object deviceId) {
		//Initializes the token with Authorized as false
		super(userId, deviceId);
	}
	
	public CustomerAuthenticationToken(CustomerDBObject userObject, Object userId, Object deviceId,
			Collection<? extends GrantedAuthority> authorities) {
		//Initializes the token with Authorized as true
		super(userId, deviceId,authorities);
		this.customerObject= userObject;
	}

	public CustomerDBObject getUserObject() {
		return customerObject;
	}
	
}
