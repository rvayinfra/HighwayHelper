package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.dto.BusinessDTO;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("BusinessListResponse")
@Data
@AllArgsConstructor
public class BusinessListResponse {
	String code;
	List<BusinessDTO> businessList;
}
