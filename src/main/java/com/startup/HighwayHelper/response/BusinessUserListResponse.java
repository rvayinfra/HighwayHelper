package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.mongo.model.UserDBObject;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("BusinessUserListResponse")
@Data
@AllArgsConstructor
public class BusinessUserListResponse {

	String code;
	List<UserDBObject> businessList;
}
