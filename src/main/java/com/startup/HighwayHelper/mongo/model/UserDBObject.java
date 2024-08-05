package com.startup.HighwayHelper.mongo.model;

import java.math.BigInteger;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Data;
/***
 * Collection will hold the details of all business users i.e <br/>
 * 1. Restaurant owners<br/>
 * 2. Restaurant managers<br/>
 * 3. Admins<br/>
 * 4. Super Users <br/>
 * @author saiteja
 *
 */
@Data
@Document(collection = "User")
public class UserDBObject {

	@Id
	private String id;
	
	private String userName;
	
	private String password;
	
	private String firstName;
	
	private String lastName;
	
	private BigInteger mobileNumber;
	
	private String address;
	
	private String gender;
	
	private String dateOfBirth;
	
	private List<String> roles;
	
	private String businessType;
	
	private String region;
	
	private String businessId;
	
	public static class UserDBObjectPaths{

		public static final String ROLES = "roles";
		public static final String ID = "id";
		public static final String BUSINESSTYPE = "businessType";
	}
}


