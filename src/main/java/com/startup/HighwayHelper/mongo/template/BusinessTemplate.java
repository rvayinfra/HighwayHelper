package com.startup.HighwayHelper.mongo.template;

import java.util.List;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import com.mongodb.client.result.UpdateResult;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

@Component
public class BusinessTemplate extends AbstractMongoTemplate {

	public BusinessDBObject save(BusinessDBObject businessDBObject) throws HHDomainException {
		BusinessDBObject businessDBObj = null;
		try {
			businessDBObj = mongoOps().save(businessDBObject);
		} catch (Exception e) {

			if (e instanceof DuplicateKeyException) {

				throw new HHDomainException(HighwayHelperConstants.USERNAME_ALREADY_EXISTS_CODE,
						HighwayHelperConstants.USERNAME_ALREADY_EXISTS_MESSAGE);
			}

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObj;

	}
	
	public BusinessDBObject findbyId(String businessDBObjectId) throws HHDomainException {
		BusinessDBObject businessDBObj = null;
		try {
			businessDBObj = mongoOps().findById(businessDBObjectId, BusinessDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObj;

	}
	
	public List<BusinessDBObject> findAllByTypeAndRegion(String type,String region) throws HHDomainException {
		List<BusinessDBObject> businessDBObj = null;
		try {
			Criteria criteria = new Criteria().andOperator(
		            Criteria.where("type").is(type),
		            Criteria.where("region").is(region)
		        );
			Query query=new Query(criteria);
			businessDBObj = mongoOps().find(query, BusinessDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObj;

	}
	
	public UpdateResult updateBusinessFieldsbyId(String businessDBObjectId, Map<String, Object> updateMap)
			throws HHDomainException {
		Update update = new Update();

		for (Map.Entry<String, Object> entry : updateMap.entrySet()) {
			update.set(entry.getKey(), entry.getValue());

		}
		try {
			return mongoOps().updateFirst(new Query(Criteria.where("_id").is(businessDBObjectId)), update,
					BusinessDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}

	}
	
	

}
