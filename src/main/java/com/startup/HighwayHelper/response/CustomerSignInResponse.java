package com.startup.HighwayHelper.response;

import com.fasterxml.jackson.annotation.JsonRootName;
import lombok.Data;
import lombok.NoArgsConstructor;

@JsonRootName("CustomerSignInResponse")
@Data
@NoArgsConstructor
public class CustomerSignInResponse {

	String code;
	String message;
	String userId;
	String deviceId;
	
	public CustomerSignInResponse(String code, String message) {
		super();
		this.code = code;
		this.message = message;
	}
	
	
}
