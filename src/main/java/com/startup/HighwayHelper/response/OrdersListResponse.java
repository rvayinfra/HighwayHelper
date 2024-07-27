package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.dto.OrderDTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@JsonRootName("OrdersListResponse")
@NoArgsConstructor
@AllArgsConstructor
public class OrdersListResponse {

	
	List<OrderDTO> ordersList;
}
