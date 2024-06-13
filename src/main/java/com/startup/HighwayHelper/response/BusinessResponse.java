package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.dto.BusinessDTO;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.request.UserSignUpRequest;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("BusinessResponse")
@Data
@AllArgsConstructor
public class BusinessResponse {
	String code;
	BusinessDTO business;
	String message;
	List<UserDBObject> userList;

}
