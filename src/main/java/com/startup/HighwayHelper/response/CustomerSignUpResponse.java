package com.startup.HighwayHelper.response;

import com.fasterxml.jackson.annotation.JsonRootName;
import lombok.Data;
import lombok.NoArgsConstructor;

@JsonRootName("CustomerSignUpResponse")
@Data
@NoArgsConstructor
public class CustomerSignUpResponse {

	String code;
	String message;
	String userId;
	String deviceId;
	String userName;
	
	public CustomerSignUpResponse(String code, String message) {
		super();
		this.code = code;
		this.message = message;
	}
	
	
}
