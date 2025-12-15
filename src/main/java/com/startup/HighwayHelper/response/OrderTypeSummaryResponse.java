package com.startup.HighwayHelper.response;


import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@JsonRootName("OrderTypeSummaryResponse")
@NoArgsConstructor
@AllArgsConstructor
public class OrderTypeSummaryResponse {

	private double totalSales;
    private double commission;
    private double gst;
    private double commissionGst;
    private double payout;
}
