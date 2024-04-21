package com.startup.HighwayHelper.request;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.Data;

@Data
@JsonRootName("ApprovalRequest")

public class ApprovalRequest {
	
    private Map<String, Object> approvalData;
 
}
