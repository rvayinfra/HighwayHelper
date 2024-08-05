package com.startup.HighwayHelper.security.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.CustomerDBObject;
import com.startup.HighwayHelper.mongo.service.CustomerDomainService;

@Component
public class CustomerDetailsAuthenticationProvider implements AuthenticationProvider{

	@Autowired
	CustomerDomainService customerDomainService;

	@Override
	public Authentication authenticate(Authentication authentication) throws AuthenticationException {

		CustomerAuthenticationToken token = (CustomerAuthenticationToken) authentication;

		try {

			CustomerDBObject user = customerDomainService.findCustomerById(token.getPrincipal().toString());
			
			//If the user mobile is not yet validated reject it
			if(!user.isMobileNumberVerified()) {
				return token;
			}
			

			if(user.getDeviceId().equals(token.getCredentials())) {
				//Do nothing received request from already registered device
			}
			else {
				//Update the db with the new device
				//? A condition can be added here based on time of verification etc..
				user.setDeviceId(token.getCredentials().toString());
				customerDomainService.updateCustomer(user);
				return token;
			}
			
			List<GrantedAuthority> authorities = new ArrayList<>();

			if(user.getRoles()!=null){
				user.getRoles().forEach( (role) -> {
					authorities.add(new SimpleGrantedAuthority(role));
				});
			}
			return new CustomerAuthenticationToken(user,token.getPrincipal(),token.getCredentials(),authorities);

		} catch (HHDomainException e) {

			return token;
		}
	}

	@Override
	public boolean supports(Class<?> authentication) {

		return CustomerAuthenticationToken.class.isAssignableFrom(authentication);
	}



}
