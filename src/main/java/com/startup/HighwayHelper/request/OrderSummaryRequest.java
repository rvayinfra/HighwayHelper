package com.startup.HighwayHelper.request;


import java.util.Date;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.Data;

@Data
@JsonRootName(value = "OrderSummaryRequest")
public class OrderSummaryRequest {
	
	private Date fromDate;
    private Date toDate;
    private String businessId;
}
