package com.startup.HighwayHelper.response;


import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.dto.OrderDTO;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("OrderResponse")
@Data
@AllArgsConstructor
public class OrderResponse {

	String code;
	OrderDTO order;
}
