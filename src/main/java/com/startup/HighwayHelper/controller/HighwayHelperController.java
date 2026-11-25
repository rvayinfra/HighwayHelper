package com.startup.HighwayHelper.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.startup.HighwayHelper.maps.GDMService;

@RestController
public class HighwayHelperController {
	
	@Autowired
	private PasswordEncoder passwordEncoder;
	
	@Autowired
	private GDMService gmservice;

	@GetMapping(path = "/ping")
	public String ping() {
		String pass=passwordEncoder.encode("Rvay@54321");
		
		System.out.println(pass);
	
		return "pong";
	}
	
}
