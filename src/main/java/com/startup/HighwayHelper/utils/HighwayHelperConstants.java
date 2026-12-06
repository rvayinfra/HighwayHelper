package com.startup.HighwayHelper.utils;

import java.util.Arrays;
import java.util.List;

import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.SessionTiming;

public class HighwayHelperConstants {

	// Internal server error
	public static String INTERNAL_ERROR_CODE = "01";
	public static String INTERNAL_ERROR_MESSAGE = "Internal Server Error";

	// Username not found
	public static String USERNAME_NOT_FOUND_CODE = "02";
	public static String USERNAME_NOT_FOUND_MESSAGE = "UserName not found in our records";

	// Username already exists
	public static String USERNAME_ALREADY_EXISTS_CODE = "03";
	public static String USERNAME_ALREADY_EXISTS_MESSAGE = "Username already present in the records, Kindly try with another username";

	// Input validations error
	public static String HH_DETAILS_VALIDATIONS_CODE = "04";

	// User Signup
	public static String HH_USER_SIGNUP_SUCCESSFUL_CODE = "05";
	public static String HH_USER_SIGNUP_SUCCESSFUL_MESSAGE = "User Added Successfully";

	// Get HH
	public static String HH_GETUSER_SUCCESSFULL_CODE = "06";
	public static String HH_GETUSER_SUCCESSFULL_MESSAGE = "User Retrieved Successfully";

	// login
	public static String HH_LOGIN_SUCCESSFULL_CODE = "07";
	public static String HH_LOGIN_SUCCESSFULL_MESSAGE = "User Logged Successfully";

	public static String HH_LOGIN_INVALIDUSER_CODE = "08";
	public static String HH_LOGIN_INVALIDUSER_MESSAGE = "User Name is invalid. Kindly check the username and retry";

	public static String HH_LOGIN_INVALID_CODE = "09";
	public static String HH_LOGIN_INVALID_MESSAGE = "User Name or Password is invalid. Kindly check the password and retry";

	public static String HH_AUTHENTICATION_ERROR_CODE = "10";
	public static String HH_AUTHENTICATION_ERROR_INVALIDJWT = "Invalid JWT Token supplied";

	public static String HH_NO_ENOUGH_AUTHENTICATION_ERROR_CODE = "11";
	public static String HH_NO_ENOUGH_AUTHENTICATION_ERROR_MESSAGE = "Insufficient Privilages";

	public static String HH_UNAUTHORIZED_ERROR_CODE = "12";
	public static String HH_UNAUTHORIZED_ERROR_ERROR_MESSAGE = "Fetch a new JWT Token";

	public static String HH_RESTRAUNT_ONBOARD_SUCCESSFUL_CODE = "13";
	public static String HH_RESTRAUNT_ONBOARD_SUCCESSFUL_MESSAGE = "Restraunt added successfully. Our office would come to inspect";
	public static String HH_RESTRAUNT_ONBOARD_APPROVALCHECK_RESPONSE_MESSAGE = "Inspection completed.Will be Eligible for Approval Status";

	public static String HH_RESTRAUNT_ONBOARD_APPROVED_CODE = "14";
	public static String HH_RESTRAUNT_ONBOARD_APPROVED_MESSAGE = "Business onboard successfull. Kindly proceed with services inclusion.";

	public static String HH_RESTRAUNT_ONBOARD_SECOND_LEVEL_APPROVED_CODE = "24";
	public static String HH_RESTRAUNT_ONBOARD_SECOND_LEVEL_APPROVED_MESSAGE = "Business Level check Completed.It is ready to display";

	public static String HH_INVALID_BUSINESS_ID_CODE = "15";
	public static String HH_INVALID_BUSINESS_MESSAGE = "Business id supplied is invalid. Kindly insert a valid id.";

	public static String HH_RESTRAUNT_APPROVAL_PENDING_CODE = "16";
	public static String HH_RESTRAUNT_APPROVAL_PENDING_MESSAGE = "Business approval is still in pending status. Kindly wait for the approval to proceed further";

	public static String HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_CODE = "17";
	public static String HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_MESSAGE = "Menu added successfully.";

	public static String HH_RESTRAUNT_UPDATE_SUCCESSFUL_CODE = "18";
	public static String HH_RESTRAUNT_UPDATE_SUCCESSFUL_MESSAGE = "Restraunt updated successfully. Our office would come to inspect";

	public static String HH_INVALID_MENUITEM_ID_CODE = "19";
	public static String HH_INVALID_MENUITEM_MESSAGE = "Menu id supplied is invalid. Kindly insert a valid id.";

	public static String HH_MENU_UPDATE_SUCCESSFUL_CODE = "18";
	public static String HH_MENU_UPDATE_SUCCESSFUL_MESSAGE = "Menu updated successfully.";

	public static String HH_RESTRAUNT_ONBOARD_REJECTED_CODE = "21";
	public static String HH_RESTRAUNT_ONBOARD_REJECTED_MESSAGE = "Business onboard REJECTED. Please contact support for further queries.";

	public static String HH_PASSWORD_CHANGE_SUCCESSFUL_CODE = "22";
	public static String HH_PASSWORD_CHANGE_SUCCESSFUL_MESSAGE = "Password Updated Successfully.";

	public static String HH_BUSINESS_INELIGBLE_FOR_APPROVAL_CODE = "26";
	public static String HH_BUSINESS_INELIGBLE_FOR_APPROVAL_MESSAGE = "Business is ineligible for the approval. Kindly reach Adminstration office.";

	public static String HH_BUSINESS_INELIGBLE_FOR_SECONDLEVELAPPROVAL_CODE = "23";
	public static String HH_BUSINESS_INELIGBLE_FOR_SECONDLEVELAPPROVAL_MESSAGE = "Business is ineligible for the second level approval. Kindly check the menu item details.";

	public static String HH_IMAGE_DELETED_SUCCESSFULLY_CODE = "27";
	public static String HH_IMAGE_DELETED_SUCCESSFULLY_MESSAGE = "Image deleted successfully";

	public static String HH_ORDER_CREATED_SUCCESSFULLY_CODE = "28";
	public static String HH_ORDER_CREATED_SUCCESSFULLY_MESSASGE = "Order created successfully";

	public static String HH_ORDER_CREATION_FAILED_CODE = "29";
	public static String HH_ORDER_CREATION_FAILED_MESSASGE = "order creation failed";

	public static String MOBILE_NUMBER_ALREADY_EXISTS_CODE = "30";
	public static String MOBILE_NUMBER_ALREADY_EXISTS_MESSAGE = "Mobile number already exists in the system. Try logging in with the mobile number";

	// Customer not found
	public static String CUSTOMER_NOT_FOUND_CODE = "31";
	public static String CUSTOMER_NOT_FOUND_MESSAGE = "Customer not found in the records.";

	// OTP SENT SUCCESSFULLY
	public static String OTP_SEND_SUCCESSFULLY_CODE = "32";
	public static String OTP_SEND_SUCCESSFULLY_CODE_MESSAGE = "OTP Sent successfully.Kindly verify";

	// OTP SENT SUCCESSFULLY
	public static String OTP_VERIFIED_SUCCESSFULLY_CODE = "33";
	public static String OTP_VERIFIED_SUCCESSFULLY_CODE_MESSAGE = "OTP verified successfully.";

	// OTP SENT SUCCESSFULLY
	public static String OTP_VERIFICATION_FAILED_CODE = "34";
	public static String OTP_VERIFICATION_FAILED_MESSAGE = "OTP verification failed. Kindly enter valid otp";
	
	//No current orders for customer
	public static String NO_CURRENT_ORDERS_CODE = "35";
	public static String NO_CURRENT_ORDERS_MESSAGE = "No current orders present for the customer";

	public static String HH_AUTHENTICATION_ERROR_AUTHORIZATION_HEADER_NOT_SUPPLIED = "Authorization Header not supplied or Token did not start with Bearer";
	public static String HH_AUTHENTICATION_ERROR_JWTEXPIRED = "The supplied JWT Token is expired";
	public static String HH_AUTHENTICATION_ERROR_BEARERSTRING_NOT_SUPPLIED = "JWT Token needs to start with Bearer";

	public static String HH_FILE_UPLOADED_SUCCESSFULLY = "File Uploaded Successfully";
	public static String HH_FILE_UPLOAD_FAILED = "File Upload Failed";

	public static String HH_HTTP_SUCCESS_CODE = "200";
	public static String HH_HTTP_SUCCESS_MESSAGE = "SUCCESS";
	// Internal server error
	public static String INVALID_DATA_ERROR_CODE = "400";
	public static String INVALID_DATA_ERROR_MESSAGE = "Invalid data or bad request";

	// User String.format() to fill the %s with the business id so that the
	// certificates are seggrated
	public static String BUSINESS_CERTIFCATES_FILEPATH_PATTERN = "/Documents/%s/Certificates/";
	public static String BUSINESS_IMAGES_FILEPATH_PATTERN = "/Documents/%s/images/";
	public static String BUSINESS_MENUITEM_IMAGES_FILEPATH_PATTERN = "/Documents/%s/%s/images";

	public static List<String> FILES_REQUIRED_BY_BUSINESS = Arrays.asList("FoodLicenseCerficate", "GSTCerficate",
			"TradeLicenseCertificate", "WaterLicenseCertificate", "PestControlCertificate");

	public static final String HH_PASSWORD_REGEX_PATTERN = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=])(?=\\S+$).{8,}$";

	// Business Status
	public static String APPROVED = "APPROVED";
	public static String PENDING = "PENDING";
	public static String REJECTED = "REJECTED";
	
	
	public static String COUPONCODE_ALREADY_EXISTS_CODE = "36";
	public static String COUPONCODE_ALREADY_EXISTS_MESSAGE = "coupon code already exists in the system";
	
	public static String COUPONCODE_NOT_EXISTS_CODE = "37";
	public static String COUPONCODE_NOT_EXISTS_MESSAGE = "coupon code not exists in the system";

	// Operating hours
	public static final String BUSINESS_ZONE_ID = "Asia/Kolkata";

	public static String HH_OPERATING_HOURS_UPDATED_CODE = "38";
	public static String HH_OPERATING_HOURS_UPDATED_MESSAGE = "Operating hours updated successfully.";

	public static String HH_TEMPORARY_CLOSE_UPDATED_CODE = "39";
	public static String HH_TEMPORARY_CLOSE_UPDATED_MESSAGE = "Temporary close status updated successfully.";

	public static String HH_INVALID_OPERATING_HOURS_CODE = "40";

	public static String HH_RESTAURANT_CLOSED_CODE = "41";
	public static String HH_RESTAURANT_CLOSED_MESSAGE = "Restaurant is currently closed and not accepting orders.";

	// Meal sessions
	public static final List<SessionTiming> DEFAULT_SESSION_TIMINGS = List.of(
			new SessionTiming(MealSession.BREAKFAST, "06:00", "11:00"),
			new SessionTiming(MealSession.LUNCH, "11:30", "16:00"),
			new SessionTiming(MealSession.DINNER, "18:30", "23:30"));

	public static String HH_SESSION_TIMINGS_UPDATED_CODE = "42";
	public static String HH_SESSION_TIMINGS_UPDATED_MESSAGE = "Session timings updated successfully.";

	public static String HH_INVALID_SESSION_TIMINGS_CODE = "43";

	public static String HH_MENU_ITEM_NOT_AVAILABLE_CODE = "44";
	public static String HH_MENU_ITEM_NOT_AVAILABLE_MESSAGE = "One or more items are not available in the current session.";

	public static String HH_USER_NOT_LINKED_TO_BUSINESS_CODE = "45";
	public static String HH_USER_NOT_LINKED_TO_BUSINESS_MESSAGE = "User is not linked to any restaurant. Kindly contact the administration office.";

	// Deletes
	public static String HH_BUSINESS_DELETED_CODE = "46";
	public static String HH_BUSINESS_DELETED_MESSAGE = "Restaurant deleted successfully.";

	public static String HH_BUSINESS_HAS_ACTIVE_ORDERS_CODE = "47";
	public static String HH_BUSINESS_HAS_ACTIVE_ORDERS_MESSAGE = "Restaurant has orders in progress. Complete or reject them before deleting.";

	public static String HH_MENU_ITEM_DELETED_CODE = "48";
	public static String HH_MENU_ITEM_DELETED_MESSAGE = "Menu item deleted successfully.";

	public static String HH_BUSINESS_USER_DELETED_CODE = "49";
	public static String HH_BUSINESS_USER_DELETED_MESSAGE = "Restaurant user deleted successfully.";

	public static String HH_COUPON_NOT_APPLICABLE_CODE = "50";

}
