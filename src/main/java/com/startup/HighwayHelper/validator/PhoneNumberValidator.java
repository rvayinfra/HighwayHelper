package com.startup.HighwayHelper.validator;

import java.math.BigInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PhoneNumberValidator implements ConstraintValidator<PhoneNumber, BigInteger>{

	
	public static final String HH_MOBILE_NUMBER_REGEX_PATTERN = "^[0-9]{10}$";
	
	
	@Override
    public void initialize(PhoneNumber phoneNumber) {
    }
	
	@Override
	public boolean isValid(BigInteger value, ConstraintValidatorContext context) {
		
		if(value == null) {
			//Passing the validation if the value is not supplied. 
			//Should check this scenario with @NonNull or @NonBlank
			return true;
		}
		
		Pattern pattern = Pattern.compile(HH_MOBILE_NUMBER_REGEX_PATTERN);
        Matcher matcher = pattern.matcher(value.toString());
		return matcher.matches();
	}

}
