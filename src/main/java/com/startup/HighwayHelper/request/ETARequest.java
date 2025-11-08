package com.startup.HighwayHelper.request;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonRootName;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
@JsonRootName(value = "ETARequest")
public class ETARequest {
	
	@NotBlank(message ="The orderId should not be null or empty")
	@NotNull(message ="The orderId should not be null or empty")
	private String orderId;
	
	private String businessId;
	
	@NotNull(message ="The eta should not be null")
	@Positive(message = "eta must be greater than zero")
	private double eta;
	
	private Date etaUpdateTime;
	
}
