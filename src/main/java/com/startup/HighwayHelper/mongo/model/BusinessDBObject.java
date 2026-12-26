package com.startup.HighwayHelper.mongo.model;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.springframework.data.annotation.Id;
import lombok.Data;

@Data
@org.springframework.data.mongodb.core.mapping.Document(collection = "Business")
public class BusinessDBObject {

	@Id
	private String id;
	
	//Type of Business:  Restraunt, Theme park etc..
	private String type;
	
	private String name;
	
	private String phoneNo;
	
	private Address address;
	
	//need to set based on the location (as of now taking state in future better to maintain clusters)
	private String region;
	
	private UserInfo ownerInfo;
	
	private Date createdDate;
	
	private Date updatedDate;
	
	private Date approvedDate;
	
	private String approvalStatus;
	
	private UserInfo approvedby;
	
	private Date secondLevelApprovedDate;
	
	private String secondLevelApprovalStatus;
	
	private UserInfo secondLevelApprovedby;
	
	private UserInfo createdByUser;
	
	private UserInfo modifiedByUser;
	
	private List<Certificate> certificates;
	
    private Map<String, Object> approvalData;
	
	private List<MenuItem> menuItems;
	
	private List<String> businessUsers;
	
	private List<Document> images;

	// Manual override to close the business irrespective of its menu sessions
	private Boolean temporarilyClosed;

	// Star rating 0-5 shown to customers (Restaurants Visited); set by admin for now
	private Double rating;

	// When set, the temporary close ends automatically at this time
	private Date reopenAt;

	// Menu sessions (fixed and custom). The restaurant is open only while an enabled
	// session runs; defaults apply when not set. Replaces the old operatingHours.
	private List<SessionTiming> sessionTimings;

	// Days the restaurant is closed all day, e.g. [MONDAY]
	private List<java.time.DayOfWeek> weeklyOff;

	// Per category enable/disable and availability hours override, see CategorySetting
	private List<CategorySetting> categorySettings;

	// Soft delete: deleted businesses are hidden from every lookup
	private Boolean deleted;

	private Date deletedDate;

	private UserInfo deletedBy;

	public static class BusinessDBObjectPaths{

		public static final String NAME = "name";
		public static final String TYPE = "type";
		public static final String PHONENO = "phoneNo";
		public static final String OWNERINFO = "ownerInfo";
		public static final String ADDRESS = "address";
		public static final String POINT = "address.point";
		public static final String PINCODE = "address.pincode";
		public static final String DISTRICT= "address.district";
		public static final String STATE = "address.state";
		public static final String COUNTRY = "address.country";
		public static final String CREATEDDATE = "createdDate";
		public static final String UPDATEDDATE = "updatedDate";
		public static final String REGION = "region";
		public static final String CERTIFICATES = "certificates";
		public static final String MENUITEMS = "menuItems";
		public static final String APPROVALSTATUS = "approvalStatus";
		public static final String APPROVEDBY = "approvedby";
		public static final String APPROVEDDATE = "approvedDate";
		public static final String SECONDLEVELAPPROVALSTATUS = "secondLevelApprovalStatus";
		public static final String SECONDLEVELAPPROVEDBY = "secondLevelApprovedby";
		public static final String SECONDLEVELAPPROVEDDATE = "secondLevelApprovedDate";
		public static final String APPROVALDATA = "approvalData";
		public static final String BUSINESSUSERS = "businessUsers";
		public static final String IMAGES="images";
		public static final String WEEKLYOFF = "weeklyOff";
		public static final String TEMPORARILYCLOSED = "temporarilyClosed";
		public static final String RATING = "rating";
		public static final String REOPENAT = "reopenAt";
		public static final String SESSIONTIMINGS = "sessionTimings";
		public static final String CATEGORYSETTINGS = "categorySettings";
		public static final String DELETED = "deleted";
		public static final String DELETEDDATE = "deletedDate";
		public static final String DELETEDBY = "deletedBy";
		public static final String MODIFIEDBYUSER = "modifiedByUser";
	}
	
}


