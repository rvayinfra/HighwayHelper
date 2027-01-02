package com.startup.HighwayHelper.utils;

import java.util.List;

import com.startup.HighwayHelper.mongo.model.Certificate;

/**
 * The certificates a restaurant needs before first level approval.
 */
public final class CertificateRules {

	public static final int MIN_CERTIFICATES = 2;

	/**
	 * Certificate types are stored as the app sent them: most restaurants have
	 * "FoodLicenseCerficate" (the spelling /getCertificatesNames returns), masterDataSync
	 * spells it "FoodLicenseCertificate". Any type starting with this prefix counts.
	 */
	public static final String FOOD_LICENSE_PREFIX = "foodlicense";

	public static final String FOOD_LICENSE_MISSING = "Food License certificate is required for Approval";

	private CertificateRules() {
	}

	public static boolean hasFoodLicense(List<Certificate> certificates) {
		if (certificates == null) {
			return false;
		}
		return certificates.stream().anyMatch(c -> c != null && c.getType() != null
				&& c.getType().trim().toLowerCase().startsWith(FOOD_LICENSE_PREFIX));
	}

	/** Why the certificates block approval, or null when they are enough. */
	public static String approvalProblem(List<Certificate> certificates) {
		if (certificates == null || certificates.isEmpty()) {
			return "No certificates found for Approval";
		}
		if (!hasFoodLicense(certificates)) {
			return FOOD_LICENSE_MISSING;
		}
		if (certificates.size() < MIN_CERTIFICATES) {
			return "At least " + MIN_CERTIFICATES + " certificates required for Approval";
		}
		return null;
	}
}
