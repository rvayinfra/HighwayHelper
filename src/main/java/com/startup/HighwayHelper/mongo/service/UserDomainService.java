package com.startup.HighwayHelper.mongo.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.mongo.template.UserTemplate;
import com.startup.HighwayHelper.request.UserSignUpRequest;

@Service
public class UserDomainService {

	@Autowired
	UserTemplate userTemplate;

	public UserDBObject saveUser(UserSignUpRequest signUpRequest) throws HHDomainException {

		try {

			return userTemplate.save(transformToUserDBObject(signUpRequest));

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public UserDBObject updateUser(UserDBObject userDBObject) throws HHDomainException {

		try {

			return userTemplate.save(userDBObject);

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public UserDBObject findUserById(String UserId) throws HHDomainException {

		try {
			return	userTemplate.findbyId(UserId);


		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public List<UserDBObject> findUsersByIds(List<String> userIds) throws HHDomainException {

		try {
			return	userTemplate.findUsersByIds(userIds);


		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public long deleteUserById(String userId) throws HHDomainException {
		return userTemplate.deleteById(userId);
	}

	public long deleteRestaurantUsersOfBusiness(String businessId, List<String> businessUserIds)
			throws HHDomainException {
		return userTemplate.deleteRestaurantUsersOfBusiness(businessId, businessUserIds,
				List.of(com.startup.HighwayHelper.utils.Roles.RESTAURANT_OWNER.name(),
						com.startup.HighwayHelper.utils.Roles.RESTAURANT_MANAGER.name()));
	}

	public UserDBObject findByUserName(String userName) throws HHDomainException {

		try {

			return userTemplate.findByUsername(userName);

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public Boolean isUserNameTaken(String userName) throws HHDomainException {

		try {

			userTemplate.findByUsername(userName);
			return Boolean.TRUE;

		} catch (HHDomainException e) {

			return Boolean.FALSE;
		}
	}

	private UserDBObject transformToUserDBObject(UserSignUpRequest signUpRequest) {

		UserDBObject userDBObj = new UserDBObject();
		userDBObj.setAddress(signUpRequest.getAddress());
		userDBObj.setDateOfBirth(signUpRequest.getDateOfBirth());
		userDBObj.setFirstName(signUpRequest.getFirstName());
		userDBObj.setGender(signUpRequest.getGender());
		userDBObj.setLastName(signUpRequest.getLastName());
		userDBObj.setMobileNumber(signUpRequest.getMobileNumber());
		userDBObj.setPassword(signUpRequest.getPassword());
		userDBObj.setRoles(signUpRequest.getRoles());
		userDBObj.setUserName(signUpRequest.getUserName());
		userDBObj.setBusinessType(signUpRequest.getBusinessType());
		userDBObj.setRegion(signUpRequest.getRegion());
		userDBObj.setBusinessId(signUpRequest.getBusinessId());
		return userDBObj;

	}

	public List<UserDBObject> findUserByRoles(List<String> roles) throws HHDomainException {

		try {
			return	userTemplate.findbyRoles(roles);


		} catch (HHDomainException e) {

			throw e;
		}
	}

}
