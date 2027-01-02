package com.startup.HighwayHelper.security;

import java.util.Date;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.PasswordResetDBObject;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.mongo.service.UserDomainService;
import com.startup.HighwayHelper.mongo.template.PasswordResetTemplate;
import com.startup.HighwayHelper.response.Response;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.PasswordResetRules;
import com.startup.HighwayHelper.utils.PasswordResetRules.CodeCheck;

import lombok.extern.slf4j.Slf4j;

/**
 * Forgot and reset password of business users (restaurant owners and managers, admins,
 * super users), who log in with their email address. A 6 digit code is emailed to it.
 * The forgot password answer is the same whether or not the account exists, so the API
 * cannot be used to find out who has an account.
 */
@Service
@Slf4j
public class PasswordResetService {

	@Autowired
	UserDomainService userDomainService;

	@Autowired
	PasswordResetTemplate passwordResetTemplate;

	@Autowired
	PasswordEncoder passwordEncoder;

	// Present only when spring.mail.host is set in application.properties
	@Autowired
	ObjectProvider<JavaMailSender> mailSender;

	@Value("${highwayhelper.mail.from:${spring.mail.username:}}")
	String fromAddress;

	public Response requestReset(String username) {
		JavaMailSender sender = mailSender.getIfAvailable();
		if (sender == null) {
			log.error("Forgot password asked, but email is not set up: add spring.mail.* to application.properties");
			return new Response(HighwayHelperConstants.HH_PASSWORD_RESET_UNAVAILABLE_CODE,
					HighwayHelperConstants.HH_PASSWORD_RESET_UNAVAILABLE_MESSAGE);
		}
		Response sent = new Response(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_SENT_CODE,
				HighwayHelperConstants.HH_PASSWORD_RESET_CODE_SENT_MESSAGE);

		String userName = username.trim();
		UserDBObject user = findUser(userName);
		if (user == null) {
			log.info("Forgot password for an unknown user name; nothing sent");
			return sent;
		}
		Date now = new Date();
		if (PasswordResetRules.tooSoonToResend(passwordResetTemplate.findByUserName(userName), now)) {
			log.info("Forgot password asked again within a minute for user " + user.getId() + "; not sent again");
			return sent;
		}

		String code = PasswordResetRules.newCode();
		PasswordResetDBObject reset = new PasswordResetDBObject();
		reset.setUserId(user.getId());
		reset.setUserName(userName);
		reset.setCodeHash(passwordEncoder.encode(code));
		reset.setCreatedAt(now);
		reset.setExpiresAt(PasswordResetRules.expiryFrom(now));
		reset.setAttempts(0);
		passwordResetTemplate.replace(reset);

		try {
			SimpleMailMessage mail = new SimpleMailMessage();
			if (fromAddress != null && !fromAddress.isBlank()) {
				mail.setFrom(fromAddress);
			}
			mail.setTo(userName);
			mail.setSubject("HighwayHelper password reset code");
			mail.setText(PasswordResetRules.emailBody(user.getFirstName(), code));
			sender.send(mail);
			log.info("Password reset code emailed to user " + user.getId());
			return sent;
		} catch (Exception e) {
			log.error("Could not email the password reset code to user " + user.getId() + ": " + e.getMessage());
			passwordResetTemplate.deleteByUserName(userName);
			return new Response(HighwayHelperConstants.HH_PASSWORD_RESET_UNAVAILABLE_CODE,
					HighwayHelperConstants.HH_PASSWORD_RESET_UNAVAILABLE_MESSAGE);
		}
	}

	public Response resetPassword(String username, String code, String newPassword) {
		String userName = username.trim();
		PasswordResetDBObject reset = passwordResetTemplate.findByUserName(userName);
		CodeCheck check = PasswordResetRules.check(reset, code, new Date(), passwordEncoder);

		if (check == CodeCheck.WRONG_CODE) {
			passwordResetTemplate.incrementAttempts(reset.getId());
		}
		if (check == CodeCheck.EXPIRED || check == CodeCheck.TOO_MANY_ATTEMPTS) {
			passwordResetTemplate.deleteByUserName(userName);
		}
		if (check != CodeCheck.OK) {
			return new Response(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_INVALID_CODE,
					HighwayHelperConstants.HH_PASSWORD_RESET_CODE_INVALID_MESSAGE);
		}

		UserDBObject user = findUser(userName);
		if (user == null || !user.getId().equals(reset.getUserId())) {
			passwordResetTemplate.deleteByUserName(userName);
			return new Response(HighwayHelperConstants.HH_PASSWORD_RESET_CODE_INVALID_CODE,
					HighwayHelperConstants.HH_PASSWORD_RESET_CODE_INVALID_MESSAGE);
		}
		try {
			user.setPassword(passwordEncoder.encode(newPassword));
			userDomainService.updateUser(user);
		} catch (HHDomainException e) {
			log.error("Could not save the new password of user " + user.getId() + ": " + e.getMessage());
			return new Response(e.getCode(), e.getMessage());
		}
		passwordResetTemplate.deleteByUserName(userName);
		log.info("Password reset with an emailed code for user " + user.getId());
		return new Response(HighwayHelperConstants.HH_PASSWORD_RESET_SUCCESSFUL_CODE,
				HighwayHelperConstants.HH_PASSWORD_RESET_SUCCESSFUL_MESSAGE);
	}

	private UserDBObject findUser(String userName) {
		try {
			return userDomainService.findByUserName(userName);
		} catch (HHDomainException e) {
			return null;
		}
	}
}
