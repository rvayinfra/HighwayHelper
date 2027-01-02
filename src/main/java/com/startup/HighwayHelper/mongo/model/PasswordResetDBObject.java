package com.startup.HighwayHelper.mongo.model;

import java.util.Date;

import org.springframework.data.annotation.Id;

import lombok.Data;

/**
 * A forgot password request of a business user (owner, manager, admin, super user).
 * One record per user; a new request replaces the old one and a successful reset deletes it.
 * Only a hash of the code is stored, never the code itself.
 */
@Data
@org.springframework.data.mongodb.core.mapping.Document(collection = "PasswordReset")
public class PasswordResetDBObject {

	@Id
	private String id;

	private String userId;

	private String userName;

	private String codeHash;

	private Date createdAt;

	private Date expiresAt;

	// Wrong codes entered so far; the code stops working at PasswordResetRules.MAX_ATTEMPTS
	private int attempts;

	public static class PasswordResetDBObjectPaths {
		public static final String USERNAME = "userName";
		public static final String ATTEMPTS = "attempts";
	}
}
