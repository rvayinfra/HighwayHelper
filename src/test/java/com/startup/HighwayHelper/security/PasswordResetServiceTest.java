package com.startup.HighwayHelper.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.PasswordResetDBObject;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.mongo.service.UserDomainService;
import com.startup.HighwayHelper.mongo.template.PasswordResetTemplate;
import com.startup.HighwayHelper.response.Response;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.PasswordResetRules;
import com.startup.HighwayHelper.utils.PasswordResetRules.CodeCheck;

class PasswordResetServiceTest {

	private static final String OWNER = "owner@example.com";
	private static final String NEW_PASSWORD = "NewPass@123";

	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

	/** In-memory stand-in for the PasswordReset collection. */
	static class MemoryResets extends PasswordResetTemplate {
		final Map<String, PasswordResetDBObject> byUser = new HashMap<>();
		int nextId = 1;

		@Override
		public PasswordResetDBObject findByUserName(String userName) {
			return byUser.get(userName);
		}

		@Override
		public PasswordResetDBObject replace(PasswordResetDBObject reset) {
			reset.setId("r" + nextId++);
			byUser.put(reset.getUserName(), reset);
			return reset;
		}

		@Override
		public void incrementAttempts(String id) {
			byUser.values().stream().filter(r -> r.getId().equals(id)).forEach(r -> r.setAttempts(r.getAttempts() + 1));
		}

		@Override
		public void deleteByUserName(String userName) {
			byUser.remove(userName);
		}
	}

	static class MemoryUsers extends UserDomainService {
		final Map<String, UserDBObject> byName = new HashMap<>();

		@Override
		public UserDBObject findByUserName(String userName) throws HHDomainException {
			UserDBObject u = byName.get(userName);
			if (u == null) {
				throw new HHDomainException("404", "not found");
			}
			return u;
		}

		@Override
		public UserDBObject updateUser(UserDBObject user) {
			byName.put(user.getUserName(), user);
			return user;
		}
	}

	static class CapturingMail extends JavaMailSenderImpl {
		final List<SimpleMailMessage> sent = new ArrayList<>();
		boolean fail;

		@Override
		public void send(SimpleMailMessage message) {
			if (fail) {
				throw new MailSendException("SMTP down");
			}
			sent.add(message);
		}
	}

	private MemoryResets resets;
	private MemoryUsers users;
	private CapturingMail mail;
	private PasswordResetService service;

	@BeforeEach
	void setUp() {
		resets = new MemoryResets();
		users = new MemoryUsers();
		mail = new CapturingMail();
		UserDBObject owner = new UserDBObject();
		owner.setId("u1");
		owner.setUserName(OWNER);
		owner.setFirstName("Ravi");
		owner.setPassword(encoder.encode("OldPass@123"));
		users.byName.put(OWNER, owner);
		service = serviceWith(mail);
	}

	private PasswordResetService serviceWith(JavaMailSender sender) {
		DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
		if (sender != null) {
			beans.registerSingleton("mailSender", sender);
		}
		PasswordResetService s = new PasswordResetService();
		s.userDomainService = users;
		s.passwordResetTemplate = resets;
		s.passwordEncoder = encoder;
		s.mailSender = beans.getBeanProvider(JavaMailSender.class);
		s.fromAddress = "no-reply@example.com";
		return s;
	}

	private String codeFromMail() {
		Matcher m = java.util.regex.Pattern.compile("code is (\\d{6})").matcher(mail.sent.get(mail.sent.size() - 1).getText());
		assertTrue(m.find());
		return m.group(1);
	}

	@Test
	void forgotThenResetChangesThePassword() {
		Response r = service.requestReset(" " + OWNER + " ");
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_SENT_CODE, r.getCode());
		assertEquals(1, mail.sent.size());
		assertEquals(OWNER, mail.sent.get(0).getTo()[0]);
		assertEquals("no-reply@example.com", mail.sent.get(0).getFrom());
		assertTrue(mail.sent.get(0).getText().startsWith("Hi Ravi,"));

		String code = codeFromMail();
		assertNotEquals(code, resets.byUser.get(OWNER).getCodeHash(), "only a hash is stored");

		Response done = service.resetPassword(OWNER, code, NEW_PASSWORD);
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_SUCCESSFUL_CODE, done.getCode());
		assertTrue(encoder.matches(NEW_PASSWORD, users.byName.get(OWNER).getPassword()));
		assertNull(resets.findByUserName(OWNER), "a used code is deleted");

		// The same code cannot be used twice
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_INVALID_CODE,
				service.resetPassword(OWNER, code, "Other@1234").getCode());
	}

	@Test
	void unknownUserGetsTheSameAnswerAndNoMail() {
		Response r = service.requestReset("nobody@example.com");
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_SENT_CODE, r.getCode());
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_SENT_MESSAGE, r.getMessage());
		assertTrue(mail.sent.isEmpty());
		assertTrue(resets.byUser.isEmpty());
	}

	@Test
	void secondRequestWithinAMinuteSendsNothing() {
		service.requestReset(OWNER);
		service.requestReset(OWNER);
		assertEquals(1, mail.sent.size());
	}

	@Test
	void fiveWrongCodesBlockTheRightOne() {
		service.requestReset(OWNER);
		String code = codeFromMail();
		String wrong = code.equals("000000") ? "111111" : "000000";
		for (int i = 0; i < PasswordResetRules.MAX_ATTEMPTS; i++) {
			assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_INVALID_CODE,
					service.resetPassword(OWNER, wrong, NEW_PASSWORD).getCode());
		}
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_INVALID_CODE,
				service.resetPassword(OWNER, code, NEW_PASSWORD).getCode());
		assertFalse(encoder.matches(NEW_PASSWORD, users.byName.get(OWNER).getPassword()));
	}

	@Test
	void expiredCodeIsRefused() {
		service.requestReset(OWNER);
		String code = codeFromMail();
		resets.byUser.get(OWNER).setExpiresAt(new Date(System.currentTimeMillis() - 1000));
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_INVALID_CODE,
				service.resetPassword(OWNER, code, NEW_PASSWORD).getCode());
		assertNull(resets.findByUserName(OWNER));
	}

	@Test
	void resetWithoutARequestIsRefused() {
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_INVALID_CODE,
				service.resetPassword(OWNER, "123456", NEW_PASSWORD).getCode());
	}

	@Test
	void noMailSetUpOrMailFailureSaysUnavailable() {
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_UNAVAILABLE_CODE,
				serviceWith(null).requestReset(OWNER).getCode());

		mail.fail = true;
		assertEquals(HighwayHelperConstants.HH_PASSWORD_RESET_UNAVAILABLE_CODE, service.requestReset(OWNER).getCode());
		assertNull(resets.findByUserName(OWNER), "a code that was never emailed is not kept");
	}

	@Test
	void codeRules() {
		for (int i = 0; i < 50; i++) {
			assertTrue(PasswordResetRules.newCode().matches("\\d{6}"));
		}
		Date now = new Date();
		PasswordResetDBObject r = new PasswordResetDBObject();
		r.setCodeHash(encoder.encode("042913"));
		r.setCreatedAt(now);
		r.setExpiresAt(PasswordResetRules.expiryFrom(now));
		assertEquals(CodeCheck.OK, PasswordResetRules.check(r, " 042913 ", now, encoder));
		assertEquals(CodeCheck.WRONG_CODE, PasswordResetRules.check(r, "42913", now, encoder));
		assertEquals(CodeCheck.EXPIRED, PasswordResetRules.check(r, "042913", r.getExpiresAt(), encoder));
		r.setAttempts(PasswordResetRules.MAX_ATTEMPTS);
		assertEquals(CodeCheck.TOO_MANY_ATTEMPTS, PasswordResetRules.check(r, "042913", now, encoder));
		assertEquals(CodeCheck.NO_REQUEST, PasswordResetRules.check(null, "042913", now, encoder));

		assertTrue(PasswordResetRules.tooSoonToResend(r, new Date(now.getTime() + 59_000)));
		assertFalse(PasswordResetRules.tooSoonToResend(r, new Date(now.getTime() + 60_000)));
		assertTrue(PasswordResetRules.emailBody(null, "123456").startsWith("Hi there,"));
	}
}
