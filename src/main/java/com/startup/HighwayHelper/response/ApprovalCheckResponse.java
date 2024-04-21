package com.startup.HighwayHelper.response;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("ApprovalCheckResponse")
@Data
@AllArgsConstructor
public class ApprovalCheckResponse {

	String code;
	String businessId;
	String message;
}
