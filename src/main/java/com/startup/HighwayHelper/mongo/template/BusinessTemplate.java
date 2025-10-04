package com.startup.HighwayHelper.mongo.template;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.geo.Polygon;
import org.springframework.data.geo.Shape;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.TypedAggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.GeoNearOptions;
import com.mongodb.client.model.geojson.Position;
import com.mongodb.client.result.UpdateResult;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.Location;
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
	
	public List<String> findDistinctRegions() throws HHDomainException {
	    List<String> regions = new ArrayList<>();
	    try {
	        regions = mongoOps().findDistinct(BusinessDBObject.BusinessDBObjectPaths.REGION, BusinessDBObject.class, String.class);
	    } catch (Exception e) {
	        throw new HHDomainException(
	            HighwayHelperConstants.INTERNAL_ERROR_CODE,
	            HighwayHelperConstants.INTERNAL_ERROR_MESSAGE
	        );
	    }
	    return regions;
	}


	public List<BusinessDBObject> findAllByTypeAndRegion(String type, String region) throws HHDomainException {
		List<BusinessDBObject> businessDBObj = null;
		try {
			Criteria criteria = new Criteria().andOperator(
					Criteria.where(BusinessDBObject.BusinessDBObjectPaths.TYPE).is(type),
					Criteria.where(BusinessDBObject.BusinessDBObjectPaths.REGION).regex(region, "i"));

			Query query = new Query(criteria);
			Sort sort = Sort.by(Sort.Order.desc(BusinessDBObject.BusinessDBObjectPaths.CREATEDDATE));
			query.with(sort);
			businessDBObj = mongoOps().find(query, BusinessDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObj;

	}

	public List<BusinessDBObject> findbyCriteria(String name, String type, String pincode, String district,
			String state, String country, String region) throws HHDomainException {
		List<BusinessDBObject> businessDBObjs = null;
		try {

			Query query = new Query();

			if (name != null)
				query.addCriteria(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.NAME).regex(name, "i"));
			if (type != null)
				query.addCriteria(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.TYPE).is(type));
			if (pincode != null)
				query.addCriteria(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.PINCODE).regex(pincode, "i"));
			if (district != null)
				query.addCriteria(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.DISTRICT).regex(district, "i"));
			if (state != null)
				query.addCriteria(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.STATE).regex(state, "i"));
			if (country != null)
				query.addCriteria(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.COUNTRY).regex(country, "i"));
			if (region != null)
				query.addCriteria(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.REGION).regex(region, "i"));
			Sort sort = Sort.by(Sort.Order.desc(BusinessDBObject.BusinessDBObjectPaths.CREATEDDATE));
			query.with(sort);
			businessDBObjs = mongoOps().find(query, BusinessDBObject.class);

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObjs;
	}

	public List<BusinessDBObject> findNearByBusinessesByLocation(double longitude, double latitude)
			throws HHDomainException {

		List<BusinessDBObject> businessDBObjs = null;
		try {

			com.mongodb.client.model.geojson.Point point = new com.mongodb.client.model.geojson.Point(
					new Position(Arrays.asList(longitude, latitude)));

			GeoNearOptions goeNearOptions = GeoNearOptions.geoNearOptions()
					.key(BusinessDBObject.BusinessDBObjectPaths.POINT)
					//If a location has to be shown after a specific distance update the below
					.minDistance(0)
					//The max range of query of the location i.e in meters
					.maxDistance(30000)
					//Considers the query as sperical query
					.spherical();

			TypedAggregation<BusinessDBObject> geoNear = TypedAggregation.newAggregation(BusinessDBObject.class,
					Aggregation.stage(Aggregates.geoNear(point, "dis", goeNearOptions)));

			businessDBObjs = mongoOps().aggregate(geoNear, BusinessDBObject.class).getMappedResults();

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObjs;

	}

	public List<BusinessDBObject> findBusinessesWithinShape(List<Location> edges) throws HHDomainException {

		List<BusinessDBObject> businessDBObjs = null;
		try {
			Query query = new Query();
			List<org.springframework.data.geo.Point> points = new ArrayList<>();
			edges.forEach(edge -> {
				points.add(new org.springframework.data.geo.Point(edge.getLongitude(), edge.getLatitude()));
			});
			Shape shape = new Polygon(points);

			query.addCriteria(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.POINT).within(shape));

			businessDBObjs = mongoOps().find(query, BusinessDBObject.class);

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObjs;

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

	public BusinessDBObject findbyBusinessUser(String businessUserId) throws HHDomainException {
		BusinessDBObject businessDBObj = null;
		try {

			Query query = new Query();
			query.addCriteria(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.BUSINESSUSERS).in(businessUserId));
			businessDBObj = mongoOps().findOne(query, BusinessDBObject.class);

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObj;

	}

}
