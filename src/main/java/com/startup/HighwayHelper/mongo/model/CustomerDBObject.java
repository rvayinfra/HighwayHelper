package com.startup.HighwayHelper.mongo.model;

import java.math.BigInteger;
import java.util.Date;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Data;

/***
 * Details of customer i.e end time users of the application.
 * 
 * @author saiteja
 *
 */
@Data
@Document(collection = "Customer")
public class CustomerDBObject {

	@Id
	private String id;

	private BigInteger mobileNumber;

	private String email;

	private List<String> roles;

	private String firstName;

	private String lastName;
	
	private String dateOfBirth;
	
	private String deviceId;

	private boolean mobileNumberVerified;

	// My Details
	private String gender;
	// New mobile number waiting for OTP verification; mobileNumber changes only after it
	private BigInteger pendingMobileNumber;
	private Date updatedDate;
	
	public static class CustomerDBObjectPaths{

		public static final String ROLES = "roles";
		public static final String ID = "id";
		public static final String MOBILENUMBER = "mobileNumber";
		public static final String DEVICEID = "deviceId";
	}
}
