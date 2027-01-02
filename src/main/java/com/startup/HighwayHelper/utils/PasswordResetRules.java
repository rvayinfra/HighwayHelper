package com.startup.HighwayHelper.utils;

import java.security.SecureRandom;
import java.util.Date;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.startup.HighwayHelper.mongo.model.PasswordResetDBObject;

/**
 * Rules of the forgot password code: 6 digits, valid 10 minutes, 5 wrong tries,
 * and at most one email a minute per user.
 */
public final class PasswordResetRules {

	public static final int CODE_VALID_MINUTES = 10;
	public static final int MAX_ATTEMPTS = 5;
	public static final int RESEND_AFTER_SECONDS = 60;

	private static final SecureRandom RANDOM = new SecureRandom();

	public enum CodeCheck {
		OK, NO_REQUEST, EXPIRED, TOO_MANY_ATTEMPTS, WRONG_CODE
	}

	private PasswordResetRules() {
	}

	/** A 6 digit code, leading zeros kept. */
	public static String newCode() {
		return String.format("%06d", RANDOM.nextInt(1_000_000));
	}

	public static Date expiryFrom(Date now) {
		return new Date(now.getTime() + CODE_VALID_MINUTES * 60_000L);
	}

	/** True while the last code is too recent to send another one. */
	public static boolean tooSoonToResend(PasswordResetDBObject existing, Date now) {
		return existing != null && existing.getCreatedAt() != null
				&& now.getTime() - existing.getCreatedAt().getTime() < RESEND_AFTER_SECONDS * 1000L;
	}

	public static CodeCheck check(PasswordResetDBObject reset, String code, Date now, PasswordEncoder encoder) {
		if (reset == null || reset.getCodeHash() == null) {
			return CodeCheck.NO_REQUEST;
		}
		if (reset.getExpiresAt() == null || !now.before(reset.getExpiresAt())) {
			return CodeCheck.EXPIRED;
		}
		if (reset.getAttempts() >= MAX_ATTEMPTS) {
			return CodeCheck.TOO_MANY_ATTEMPTS;
		}
		if (code == null || !encoder.matches(code.trim(), reset.getCodeHash())) {
			return CodeCheck.WRONG_CODE;
		}
		return CodeCheck.OK;
	}

	public static String emailBody(String firstName, String code) {
		String name = firstName == null || firstName.isBlank() ? "there" : firstName.trim();
		return "Hi " + name + ",\n\n"
				+ "Your HighwayHelper password reset code is " + code + ". It is valid for "
				+ CODE_VALID_MINUTES + " minutes.\n\n"
				+ "If you did not ask to reset your password, ignore this email: your password stays the same.\n\n"
				+ "HighwayHelper";
	}
}
