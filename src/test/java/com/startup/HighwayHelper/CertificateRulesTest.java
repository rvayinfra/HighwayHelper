package com.startup.HighwayHelper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.startup.HighwayHelper.mongo.model.Certificate;
import com.startup.HighwayHelper.utils.CertificateRules;

class CertificateRulesTest {

	private static Certificate cert(String type) {
		Certificate c = new Certificate();
		c.setType(type);
		c.setNumber("123");
		c.setFileName("file.pdf");
		return c;
	}

	private static List<Certificate> certs(String... types) {
		List<Certificate> list = new ArrayList<>();
		Arrays.stream(types).forEach(t -> list.add(cert(t)));
		return list;
	}

	@Test
	void noCertificatesIsRefused() {
		assertEquals("No certificates found for Approval", CertificateRules.approvalProblem(null));
		assertEquals("No certificates found for Approval", CertificateRules.approvalProblem(new ArrayList<>()));
	}

	@Test
	void twoCertificatesWithoutFoodLicenseAreRefused() {
		assertEquals(CertificateRules.FOOD_LICENSE_MISSING,
				CertificateRules.approvalProblem(certs("WaterLicense", "PestControl")));
		assertEquals(CertificateRules.FOOD_LICENSE_MISSING,
				CertificateRules.approvalProblem(certs("GSTCertificate", "TradeLicenseCertificate", "NOT")));
	}

	@Test
	void foodLicenseAloneIsNotEnough() {
		assertEquals("At least 2 certificates required for Approval",
				CertificateRules.approvalProblem(certs("FoodLicenseCerficate")));
	}

	@Test
	void foodLicensePlusOneMorePasses() {
		assertNull(CertificateRules.approvalProblem(certs("FoodLicenseCerficate", "GSTCerficate")));
		assertNull(CertificateRules.approvalProblem(certs("PestControl", "FoodLicenseCertificate")));
	}

	@Test
	void bothSpellingsAndAnyCaseCountAsFoodLicense() {
		assertTrue(CertificateRules.hasFoodLicense(certs("FoodLicenseCerficate")));
		assertTrue(CertificateRules.hasFoodLicense(certs("FoodLicenseCertificate")));
		assertTrue(CertificateRules.hasFoodLicense(certs(" foodlicense ")));
		assertFalse(CertificateRules.hasFoodLicense(certs("GSTCertificate")));
		assertFalse(CertificateRules.hasFoodLicense(Arrays.asList(cert(null), null)));
	}
}
