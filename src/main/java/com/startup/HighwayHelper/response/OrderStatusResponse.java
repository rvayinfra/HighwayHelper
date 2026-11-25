package com.startup.HighwayHelper.response;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("OrderStatusResponse")
@Data
@AllArgsConstructor
public class OrderStatusResponse {
	
	String code;
	String orderId;
	String status;
	String message;
	

}
