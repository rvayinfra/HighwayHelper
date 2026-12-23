package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.dto.OrderDTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@JsonRootName("OrdersListResponse")
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrdersListResponse {


	List<OrderDTO> ordersList;

	// Set only by APIs that report a status, e.g. no current orders
	String code;

	String message;

	public OrdersListResponse(List<OrderDTO> ordersList) {
		this.ordersList = ordersList;
	}
}
