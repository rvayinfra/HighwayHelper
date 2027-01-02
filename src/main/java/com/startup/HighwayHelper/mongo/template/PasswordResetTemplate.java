package com.startup.HighwayHelper.mongo.template;

import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import com.startup.HighwayHelper.mongo.model.PasswordResetDBObject;
import com.startup.HighwayHelper.mongo.model.PasswordResetDBObject.PasswordResetDBObjectPaths;

@Component
public class PasswordResetTemplate extends AbstractMongoTemplate {

	private static Query byUserName(String userName) {
		return new Query(Criteria.where(PasswordResetDBObjectPaths.USERNAME).is(userName));
	}

	public PasswordResetDBObject findByUserName(String userName) {
		return mongoOps().findOne(byUserName(userName), PasswordResetDBObject.class);
	}

	/** Saves a new request, replacing any earlier one of the same user. */
	public PasswordResetDBObject replace(PasswordResetDBObject reset) {
		deleteByUserName(reset.getUserName());
		return mongoOps().insert(reset);
	}

	public void incrementAttempts(String id) {
		mongoOps().updateFirst(new Query(Criteria.where("_id").is(id)),
				new Update().inc(PasswordResetDBObjectPaths.ATTEMPTS, 1), PasswordResetDBObject.class);
	}

	public void deleteByUserName(String userName) {
		mongoOps().remove(byUserName(userName), PasswordResetDBObject.class);
	}
}
