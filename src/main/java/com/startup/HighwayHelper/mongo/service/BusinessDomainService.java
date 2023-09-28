package com.startup.HighwayHelper.mongo.service;

import java.util.Date;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.mongodb.client.result.UpdateResult;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.UserInfo;
import com.startup.HighwayHelper.mongo.template.BusinessTemplate;
import com.startup.HighwayHelper.request.OnBoardBusinessRequest;

@Service
public class BusinessDomainService {

	@Autowired
	BusinessTemplate businessTemplate;

	public BusinessDBObject saveBusiness(OnBoardBusinessRequest signUpRequest,String user) throws HHDomainException {

		try {

			return businessTemplate.save(transformToBusinessDBObject(signUpRequest,user));

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public BusinessDBObject findBusinessbyId(String businessDBObjectId) throws HHDomainException {

		try {

			return businessTemplate.findbyId(businessDBObjectId);

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public UpdateResult updateBusinessFieldsbyId(String businessDBObjectId, Map<String, Object> updateMap) throws HHDomainException {

		try {

			return businessTemplate.updateBusinessFieldsbyId(businessDBObjectId, updateMap);

		} catch (HHDomainException e) {

			throw e;
		}
	}

	private BusinessDBObject transformToBusinessDBObject(OnBoardBusinessRequest onBoardBusinessReq,String userName) {

		BusinessDBObject businessObj = new BusinessDBObject();
		businessObj.setType(onBoardBusinessReq.getType());
		businessObj.setName(onBoardBusinessReq.getName());
		businessObj.setAddress(onBoardBusinessReq.getAddress());
		businessObj.setPhoneNo(onBoardBusinessReq.getPhoneNo());
		businessObj.setOwnerInfo(onBoardBusinessReq.getOwnerInfo());
		businessObj.setCreatedDate(new Date());
		UserInfo createdbyUser=new UserInfo();
		createdbyUser.setName(userName);
		businessObj.setCreatedByUser(createdbyUser);

		return businessObj;

	}
}
