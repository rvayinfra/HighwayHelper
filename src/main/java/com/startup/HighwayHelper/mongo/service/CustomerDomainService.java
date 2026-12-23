package com.startup.HighwayHelper.mongo.service;

import java.math.BigInteger;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.CustomerDBObject;
import com.startup.HighwayHelper.mongo.template.CustomerTemplate;
import com.startup.HighwayHelper.request.CustomerSignUpRequest;

@Service
public class CustomerDomainService {

	@Autowired
	CustomerTemplate customerTemplate;

	public CustomerDBObject saveCustomer(CustomerSignUpRequest signUpRequest) throws HHDomainException {

		try {

			return customerTemplate.save(transformToCustomerDBObject(signUpRequest));

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public CustomerDBObject updateCustomer(CustomerDBObject CustomerDBObject) throws HHDomainException {

		try {

			return customerTemplate.save(CustomerDBObject);

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public void deleteCustomer(String customerId) throws HHDomainException {
		customerTemplate.deleteById(customerId);
	}

	public CustomerDBObject findCustomerById(String UserId) throws HHDomainException {

		try {
			return	customerTemplate.findbyId(UserId);


		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	
	public CustomerDBObject findByMobileNumber(BigInteger mobileNumber) throws HHDomainException {

		try {

			return customerTemplate.findByMobileNumber(mobileNumber);

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public CustomerDBObject findByDeviceId(String deviceId) throws HHDomainException {

		try {

			return customerTemplate.findbyDeviceId(deviceId);

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public List<CustomerDBObject> findAll() throws HHDomainException {

		try {

			return customerTemplate.findAll();

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	private CustomerDBObject transformToCustomerDBObject(CustomerSignUpRequest signUpRequest) {

		CustomerDBObject customerDBObj = new CustomerDBObject();
		customerDBObj.setDateOfBirth(signUpRequest.getDateOfBirth());
		customerDBObj.setFirstName(signUpRequest.getFirstName());
		customerDBObj.setLastName(signUpRequest.getLastName());
		customerDBObj.setMobileNumber(signUpRequest.getMobileNumber());
		customerDBObj.setRoles(signUpRequest.getRoles());
		customerDBObj.setEmail(signUpRequest.getEmail());
		customerDBObj.setDeviceId(signUpRequest.getDeviceId());
		return customerDBObj;

	}
}
