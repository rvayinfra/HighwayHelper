package com.startup.HighwayHelper.utils;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.shaded.gson.Gson;
import com.startup.HighwayHelper.security.config.User;

@Component
public class JWTUtils {

	@Autowired
	JwtDecoder jwtDecoder;

	@Autowired
	JwtEncoder jwtEncoder;

	@Value("${jwt.validity}")
	int JWT_TOKEN_VALIDITY;

	public String createJWTToken(String username, String userDetails, List<String> scopes) {

		Instant issuedAt = Instant.now();
		Instant expiresAt = issuedAt.plusMillis(JWT_TOKEN_VALIDITY * 1000);

		JwtClaimsSet claims = JwtClaimsSet.builder().subject(username).issuer("HH").claims((map) -> {
			map.put("userDetails", userDetails);
			map.put("scope", scopes);
		}).issuedAt(issuedAt).expiresAt(expiresAt).build();
		JwsHeader jwsHeader = JwsHeader.with(() -> "HS256").build();

		return jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
	}

	public User getUserDetailsFromContext() {

		String userDetails = ((Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal())
				.getClaim("userDetails");
		
		Gson gson = new Gson();
		return gson.fromJson(userDetails, User.class);
	}
	
	/***
	 * Returns true if the user in the session is "Restraunt Owner"
	 * @return
	 */
	public Boolean isRestrauntOwner() {

		return isScopePresent(Roles.RESTAURANT_OWNER.name());

	}
	
	public Boolean isRestrauntOwnerOrRestrauntManager() {

		List<String> requiredScopes = Arrays.asList(Roles.RESTAURANT_OWNER.name(), Roles.RESTAURANT_MANAGER.name());
	    return isAnyScopePresent(requiredScopes);

	}
	
	public Boolean isAdminOrSuperUser() {
		List<String> requiredScopes = Arrays.asList(Roles.ADMIN.name(), Roles.SUPERUSER.name());
	    return isAnyScopePresent(requiredScopes);
	}
	
	/***
	 * Returns true if the user in the session is "Customer"
	 * @return
	 */
	public Boolean isCustomer() {

		return isScopePresent(Roles.CUSTOMER.name());

	}
	
	private Boolean isScopePresent(String scope) {
		
		List<String> scopes = ((Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal())
				.getClaim("scope");
		
		return scopes.contains(scope);
	}
	
	private Boolean isAnyScopePresent(List<String> requiredScopes) {
	    List<String> userScopes = ((Jwt) SecurityContextHolder.getContext()
	                                .getAuthentication()
	                                .getPrincipal())
	                                .getClaim("scope");

	    // Check if any of the required scopes are present in the user's scopes
	    return requiredScopes.stream().anyMatch(userScopes::contains);
	}

}
