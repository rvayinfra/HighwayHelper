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

	/** Matches businesses that are not soft deleted (field missing or false). */
	private static Criteria notDeleted() {
		return Criteria.where(BusinessDBObject.BusinessDBObjectPaths.DELETED).ne(true);
	}

	/** Returns the business, or null if it does not exist or is soft deleted. */
	public BusinessDBObject findbyId(String businessDBObjectId) throws HHDomainException {
		BusinessDBObject businessDBObj = null;
		try {
			businessDBObj = mongoOps().findOne(
					new Query(new Criteria().andOperator(Criteria.where("_id").is(businessDBObjectId), notDeleted())),
					BusinessDBObject.class);
		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObj;

	}

	/** Soft deletes the business and clears its user list (those users are deleted separately). */
	public UpdateResult softDelete(String businessId, String deletedByUserName) throws HHDomainException {
		try {
			com.startup.HighwayHelper.mongo.model.UserInfo deletedBy = new com.startup.HighwayHelper.mongo.model.UserInfo();
			deletedBy.setName(deletedByUserName);
			Update update = new Update().set(BusinessDBObject.BusinessDBObjectPaths.DELETED, true)
					.set(BusinessDBObject.BusinessDBObjectPaths.DELETEDDATE, new java.util.Date())
					.set(BusinessDBObject.BusinessDBObjectPaths.DELETEDBY, deletedBy)
					.set(BusinessDBObject.BusinessDBObjectPaths.BUSINESSUSERS, new ArrayList<String>());
			return mongoOps().updateFirst(
					new Query(new Criteria().andOperator(Criteria.where("_id").is(businessId), notDeleted())), update,
					BusinessDBObject.class);
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	/**
	 * Sets only the isAvailable flag of one menu item, in place, so a change made at the same
	 * time by another user or session (price, description) is never overwritten.
	 */
	public UpdateResult updateMenuItemAvailability(String businessId, String menuItemId, boolean isAvailable)
			throws HHDomainException {
		try {
			return mongoOps().updateFirst(
					new Query(new Criteria().andOperator(Criteria.where("_id").is(businessId), notDeleted(),
							Criteria.where(BusinessDBObject.BusinessDBObjectPaths.MENUITEMS + ".id").is(menuItemId))),
					new Update().set(BusinessDBObject.BusinessDBObjectPaths.MENUITEMS + ".$.isAvailable", isAvailable)
							.set(BusinessDBObject.BusinessDBObjectPaths.UPDATEDDATE, new java.util.Date()),
					BusinessDBObject.class);
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	/** Removes the user id from every business user list. */
	public UpdateResult removeBusinessUser(String userId) throws HHDomainException {
		try {
			return mongoOps().updateMulti(
					new Query(Criteria.where(BusinessDBObject.BusinessDBObjectPaths.BUSINESSUSERS).is(userId)),
					new Update().pull(BusinessDBObject.BusinessDBObjectPaths.BUSINESSUSERS, userId)
							.set(BusinessDBObject.BusinessDBObjectPaths.UPDATEDDATE, new java.util.Date()),
					BusinessDBObject.class);
		} catch (Exception e) {
			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
	}

	public List<String> findDistinctRegions() throws HHDomainException {
	    List<String> regions = new ArrayList<>();
	    try {
	        regions = mongoOps().findDistinct(new Query(notDeleted()), BusinessDBObject.BusinessDBObjectPaths.REGION, BusinessDBObject.class, String.class);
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
					Criteria.where(BusinessDBObject.BusinessDBObjectPaths.REGION).regex(region, "i"), notDeleted());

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

			Query query = new Query(notDeleted());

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
					// Leave out soft deleted businesses
					.query(new org.bson.Document(BusinessDBObject.BusinessDBObjectPaths.DELETED,
							new org.bson.Document("$ne", true)))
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
			query.addCriteria(notDeleted());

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

	/**
	 * Atomically adds the user id to the business's businessUsers ($addToSet: no
	 * duplicates, no lost updates when two users are added at the same time).
	 */
	public UpdateResult addBusinessUser(String businessId, String userId) throws HHDomainException {
		try {
			Update update = new Update().addToSet(BusinessDBObject.BusinessDBObjectPaths.BUSINESSUSERS, userId)
					.set(BusinessDBObject.BusinessDBObjectPaths.UPDATEDDATE, new java.util.Date());
			return mongoOps().updateFirst(new Query(Criteria.where("_id").is(businessId)), update,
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
			query.addCriteria(notDeleted());
			businessDBObj = mongoOps().findOne(query, BusinessDBObject.class);

		} catch (Exception e) {

			throw new HHDomainException(HighwayHelperConstants.INTERNAL_ERROR_CODE,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
		}
		return businessDBObj;

	}

}
