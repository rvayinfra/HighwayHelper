package com.startup.HighwayHelper;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;

import org.junit.jupiter.api.Test;

import com.startup.HighwayHelper.mongo.model.CustomerDBObject;
import com.startup.HighwayHelper.request.MyDetailsRequest;
import com.startup.HighwayHelper.response.MyDetailsResponse.MyDetails;
import com.startup.HighwayHelper.utils.CustomerGender;
import com.startup.HighwayHelper.utils.MyDetailsUtils;

class MyDetailsRulesTest {

	private static final BigInteger LOGIN = new BigInteger("9876543210");

	private static CustomerDBObject newCustomer() {
		CustomerDBObject c = new CustomerDBObject();
		c.setId("c1");
		c.setMobileNumber(LOGIN);
		c.setMobileNumberVerified(true);
		return c;
	}

	@Test
	void fullNameSplitsAtFirstSpace() {
		assertArrayEquals(new String[] { "Siva", "Kumar" }, MyDetailsUtils.splitFullName("Siva Kumar"));
		assertArrayEquals(new String[] { "Siva", "Kumar Reddy" }, MyDetailsUtils.splitFullName("  Siva   Kumar  Reddy "));
		assertArrayEquals(new String[] { "Siva", null }, MyDetailsUtils.splitFullName("Siva"));
	}

	@Test
	void customerFromMobileOnlySignupHasNoDetails() {
		CustomerDBObject c = newCustomer();
		assertFalse(MyDetailsUtils.hasDetails(c));
		MyDetails d = MyDetailsUtils.toDetails(c);
		assertNull(d.getFullName());
		assertEquals(LOGIN, d.getMobileNumber(), "Add My Details pre-fills the login number");
	}

	@Test
	void applyDetailsSetsNameEmailGender() {
		CustomerDBObject c = newCustomer();
		MyDetailsUtils.applyDetails(c,
				new MyDetailsRequest("Siva Kumar", " Siva@Example.com ", CustomerGender.PREFER_NOT_TO_SAY, LOGIN));
		assertTrue(MyDetailsUtils.hasDetails(c));
		assertEquals("Siva", c.getFirstName());
		assertEquals("Kumar", c.getLastName());
		assertEquals("Siva Kumar", MyDetailsUtils.fullName(c));
		assertEquals("siva@example.com", c.getEmail());
		assertEquals("PREFER_NOT_TO_SAY", c.getGender());
		assertEquals(LOGIN, c.getMobileNumber(), "mobile is never changed by applyDetails");
	}

	@Test
	void editToSingleWordClearsLastNameAndGender() {
		CustomerDBObject c = newCustomer();
		MyDetailsUtils.applyDetails(c, new MyDetailsRequest("Siva Kumar", "a@b.com", CustomerGender.MALE, null));
		MyDetailsUtils.applyDetails(c, new MyDetailsRequest("Siva", "a@b.com", null, null));
		assertNull(c.getLastName());
		assertNull(c.getGender());
		assertEquals("Siva", MyDetailsUtils.fullName(c));
	}

	@Test
	void mobileChangeOnlyWhenADifferentNumberIsSent() {
		CustomerDBObject c = newCustomer();
		assertFalse(MyDetailsUtils.isMobileChange(c, null));
		assertFalse(MyDetailsUtils.isMobileChange(c, new BigInteger("9876543210")));
		assertTrue(MyDetailsUtils.isMobileChange(c, new BigInteger("9123456789")));
	}

	@Test
	void detailsShowPendingNumberSeparately() {
		CustomerDBObject c = newCustomer();
		c.setPendingMobileNumber(new BigInteger("9123456789"));
		MyDetails d = MyDetailsUtils.toDetails(c);
		assertEquals(LOGIN, d.getMobileNumber());
		assertEquals(new BigInteger("9123456789"), d.getPendingMobileNumber());
	}
}
