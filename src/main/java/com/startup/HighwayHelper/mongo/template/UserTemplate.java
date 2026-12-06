package com.startup.HighwayHelper.mongo.template;

import java.util.ArrayList;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

@Component
public class UserTemplate extends AbstractMongoTemplate {

	public UserDBObject save(UserDBObject userObject) throws HHDomainException {
		UserDBObject savedObject = null;
		try {
			savedObject = mongoOps().save(userObject);
		} catch (Exception e) {

			if (e instanceof DuplicateKeyException) {

				throw new HHDomainException(HighwayHelperConstants.USERNAME_ALREADY_EXISTS_CODE,
						HighwayHelperConstants.USERNAME_ALREADY_EXISTS_MESSAGE);
			}

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return savedObject;

	}
	
	public UserDBObject findByUsername(String username) throws HHDomainException {
		UserDBObject userDbObject = null;
		try {
			Query query = new Query();
			query.addCriteria(Criteria.where("userName").is(username));
			userDbObject = mongoOps().findOne(query,UserDBObject.class);
			
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		
		if(userDbObject == null) {
			throw new HHDomainException(HighwayHelperConstants.USERNAME_NOT_FOUND_CODE , HighwayHelperConstants.USERNAME_NOT_FOUND_MESSAGE);
		}
		return userDbObject;

	}

	public List<UserDBObject> findbyRoles(List<String> roles) throws HHDomainException {
		List<UserDBObject> userList=new ArrayList<>();
		try {
		Query query = new Query();
		query.addCriteria(Criteria.where(UserDBObject.UserDBObjectPaths.ROLES).in(roles));
		userList = mongoOps().find(query, UserDBObject.class);
	} catch (Exception e) {

		throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
				HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
	}
		return userList;
	}

	public UserDBObject findbyId(String userId) throws HHDomainException {
		UserDBObject userDbObject = null;
		try {
			userDbObject = mongoOps().findById(userId,UserDBObject.class);
			
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		
		if(userDbObject == null) {
			throw new HHDomainException(HighwayHelperConstants.USERNAME_NOT_FOUND_CODE , HighwayHelperConstants.USERNAME_NOT_FOUND_MESSAGE);
		}
		return userDbObject;
	}

	public long deleteById(String userId) throws HHDomainException {
		try {
			return mongoOps().remove(new Query(Criteria.where("_id").is(userId)), UserDBObject.class)
					.getDeletedCount();
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	/**
	 * Deletes the restaurant owners/managers of a business: users whose businessId
	 * is the business, or whose id is in the business's user list. Users with other
	 * roles (admins, super users) are never deleted here.
	 */
	public long deleteRestaurantUsersOfBusiness(String businessId, List<String> businessUserIds,
			List<String> restaurantRoles) throws HHDomainException {
		try {
			List<Criteria> linkedTo = new ArrayList<>();
			linkedTo.add(Criteria.where("businessId").is(businessId));
			if (businessUserIds != null && !businessUserIds.isEmpty()) {
				linkedTo.add(Criteria.where("_id").in(businessUserIds));
			}
			Criteria criteria = new Criteria().andOperator(
					new Criteria().orOperator(linkedTo.toArray(new Criteria[0])),
					Criteria.where(UserDBObject.UserDBObjectPaths.ROLES).in(restaurantRoles),
					Criteria.where(UserDBObject.UserDBObjectPaths.ROLES).nin("ADMIN", "SUPERUSER"));
			return mongoOps().remove(new Query(criteria), UserDBObject.class).getDeletedCount();
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	public List<UserDBObject> findUsersByIds(List<String> userIds) throws HHDomainException {
		List<UserDBObject> userList=new ArrayList<>();
		try {
		Query query = new Query();
		query.addCriteria(Criteria.where(UserDBObject.UserDBObjectPaths.ID).in(userIds));
		userList = mongoOps().find(query, UserDBObject.class);
	} catch (Exception e) {

		throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
				HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
	}
		return userList;
	}

}
