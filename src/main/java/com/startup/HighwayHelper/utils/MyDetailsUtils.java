package com.startup.HighwayHelper.utils;

import java.math.BigInteger;
import java.util.Objects;

import org.springframework.util.StringUtils;

import com.startup.HighwayHelper.mongo.model.CustomerDBObject;
import com.startup.HighwayHelper.request.MyDetailsRequest;
import com.startup.HighwayHelper.response.MyDetailsResponse.MyDetails;

/** Rules for the customer's My Details screens, kept free of the database so they can be unit tested. */
public final class MyDetailsUtils {

	private MyDetailsUtils() {
	}

	/** "Siva  Kumar Reddy" -> ["Siva", "Kumar Reddy"]; a single word has no last name. */
	public static String[] splitFullName(String fullName) {
		String clean = fullName == null ? "" : fullName.trim().replaceAll("\\s+", " ");
		int space = clean.indexOf(' ');
		if (space < 0) {
			return new String[] { clean, null };
		}
		return new String[] { clean.substring(0, space), clean.substring(space + 1) };
	}

	public static String fullName(CustomerDBObject c) {
		String first = c.getFirstName() == null ? "" : c.getFirstName().trim();
		String last = c.getLastName() == null ? "" : c.getLastName().trim();
		String full = (first + " " + last).trim();
		return full.isEmpty() ? null : full;
	}

	/** Details count as added once the customer has a name (signup takes the mobile number only). */
	public static boolean hasDetails(CustomerDBObject c) {
		return StringUtils.hasText(c.getFirstName());
	}

	/** True when the request asks for a mobile number other than the current one. */
	public static boolean isMobileChange(CustomerDBObject c, BigInteger requested) {
		return requested != null && !Objects.equals(requested, c.getMobileNumber());
	}

	/** Copies name, email and gender; the mobile number is handled separately (OTP). */
	public static void applyDetails(CustomerDBObject c, MyDetailsRequest request) {
		String[] name = splitFullName(request.getFullName());
		c.setFirstName(name[0]);
		c.setLastName(name[1]);
		c.setEmail(request.getEmail().trim().toLowerCase());
		c.setGender(request.getGender() == null ? null : request.getGender().name());
	}

	public static MyDetails toDetails(CustomerDBObject c) {
		return new MyDetails(fullName(c), c.getFirstName(), c.getLastName(), c.getMobileNumber(),
				c.isMobileNumberVerified(), c.getEmail(), c.getGender(), c.getPendingMobileNumber());
	}
}
