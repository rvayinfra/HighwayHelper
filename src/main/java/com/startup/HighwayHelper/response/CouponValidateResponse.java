package com.startup.HighwayHelper.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CouponValidateResponse {
	
	String code;
	String message;
	Double amount;
	
	public CouponValidateResponse(String code, String message) {

		this.code=code;
		this.message=message;
	}

}
