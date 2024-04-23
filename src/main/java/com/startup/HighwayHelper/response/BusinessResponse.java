package com.startup.HighwayHelper.response;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.dto.BusinessDTO;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("BusinessResponse")
@Data
@AllArgsConstructor
public class BusinessResponse {
	String code;
	BusinessDTO business;
	String message;

}
