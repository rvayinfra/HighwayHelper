package com.startup.HighwayHelper.mongo.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import com.mongodb.client.result.UpdateResult;
import com.startup.HighwayHelper.dto.BusinessDTO;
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
	
	public List<BusinessDTO> findBusinessbyTypeAndRegion(String type, String region) throws HHDomainException {
		
		List<BusinessDTO> businessDTOList = new ArrayList<>();
		try {
			
			List<BusinessDBObject> businessDBList = businessTemplate.findAllByTypeAndRegion(type, region);

			businessDTOList = transformToBusinessDTOList(businessDBList);

		} catch (HHDomainException e) {

			throw e;
		}
		return businessDTOList;
	}
	
	public List<BusinessDTO> findBusinessbyCrtieria(String name, String type, String pincode, String district,
			String state, String country,String region) throws HHDomainException {

		try {

			List<BusinessDTO> businessList = new ArrayList<>();
			businessTemplate.findbyCriteria(name, type, pincode, district, state, country,region).forEach((businessDBObj) -> {
				businessList.add(transformToBusinessDTO(businessDBObj));
			});
			return businessList;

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
		businessObj.setRegion(onBoardBusinessReq.getAddress().getState());
		businessObj.setPhoneNo(onBoardBusinessReq.getPhoneNo());
		businessObj.setOwnerInfo(onBoardBusinessReq.getOwnerInfo());
		businessObj.setCreatedDate(new Date());
		UserInfo createdbyUser=new UserInfo();
		createdbyUser.setName(userName);
		businessObj.setCreatedByUser(createdbyUser);

		return businessObj;

	}
	
	private List<BusinessDTO> transformToBusinessDTOList(List<BusinessDBObject> businessDBObjectList) {
		List<BusinessDTO> businessDTOList=new ArrayList<>();
		if(!CollectionUtils.isEmpty(businessDBObjectList)) {
			businessDTOList=businessDBObjectList.stream().map(busineessObj->transformToBusinessDTO(busineessObj)).collect(Collectors.toList());
		}
		return businessDTOList;
	}
	
	private BusinessDTO transformToBusinessDTO(BusinessDBObject businessDBObject) {
		
		BusinessDTO businessDTO = new BusinessDTO();
		businessDTO.setId(businessDBObject.getId());
		businessDTO.setType(businessDBObject.getType());
		businessDTO.setName(businessDBObject.getName());
		businessDTO.setAddress(businessDBObject.getAddress());
		businessDTO.setPhoneNo(businessDBObject.getPhoneNo());
		businessDTO.setOwnerInfo(businessDBObject.getOwnerInfo());
		businessDTO.setCreatedDate(businessDBObject.getCreatedDate());
		businessDTO.setUpdatedDate(businessDBObject.getUpdatedDate());
		businessDTO.setApprovalStatus(businessDBObject.getApprovalStatus());
		return businessDTO;

	}
}
