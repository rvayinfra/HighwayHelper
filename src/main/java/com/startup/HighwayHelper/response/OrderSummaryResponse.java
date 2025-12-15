package com.startup.HighwayHelper.response;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@JsonRootName("OrderSummaryResponse")
@NoArgsConstructor
@AllArgsConstructor
public class OrderSummaryResponse {
	
	private String period;
	
	private double ordersAmount;
    private int ordersCount;
    private double cancelledOrdersAmount;
    private int cancelledOrdersCount;

    private OrderTypeSummaryResponse orders;
    private OrderTypeSummaryResponse cancellations;

}
