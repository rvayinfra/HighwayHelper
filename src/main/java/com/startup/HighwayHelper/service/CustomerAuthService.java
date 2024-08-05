package com.startup.HighwayHelper.service;

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.startup.HighwayHelper.response.LoginResponse;
import com.startup.HighwayHelper.security.config.Customer;
import com.startup.HighwayHelper.security.config.CustomerAuthenticationToken;
import com.startup.HighwayHelper.security.config.CustomerDetailsAuthenticationProvider;
import com.startup.HighwayHelper.utils.CustomerJWTUtils;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class CustomerAuthService {

	@Autowired
	CustomerDetailsAuthenticationProvider authProvider;
	
	@Autowired
	CustomerJWTUtils customerJwtUtils;
	
	public Object processLogin(String userId,String deviceId) {

		try {
				
			CustomerAuthenticationToken token = new CustomerAuthenticationToken(userId,deviceId);
			
			CustomerAuthenticationToken updatedToken = (CustomerAuthenticationToken) authProvider.authenticate(token);
			
			if(updatedToken.isAuthenticated()) {
				
				//Create JWT Token and send it back
				ObjectMapper mapper = new ObjectMapper();
				Customer customer = new Customer();
				customer.setUserId(userId);
				customer.setDeviceId(deviceId);
				String userDetails = mapper.writeValueAsString(customer);
				List<String> scopesList = updatedToken.getAuthorities().stream().map( (authority) -> authority.getAuthority()).collect(Collectors.toList());
				
				LoginResponse response = new LoginResponse();
				response.setToken(customerJwtUtils.createJWTToken(updatedToken.getPrincipal().toString(), userDetails, scopesList));
				
				return ResponseEntity.ok(response);
			}
			else {
				LoginResponse response = new LoginResponse(HighwayHelperConstants.HH_LOGIN_INVALID_CODE , HighwayHelperConstants.HH_LOGIN_INVALID_MESSAGE);
				return ResponseEntity.badRequest().body(response);
			}
		} catch (Exception e) {
			
			log.error("Exception occured in User validation, Exception " + e.getMessage());
			LoginResponse response = new LoginResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE , HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
			return ResponseEntity.badRequest().body(response);
		}

	}
}
