package com.startup.HighwayHelper.validator;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.Date;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PastDateStringValidator implements ConstraintValidator<PastDateString, String>{

	private String datePattern;
	
	@Override
	public void initialize(PastDateString pastDateString) {
		
		this.datePattern = pastDateString.pattern();
	
	}
	
	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {

		if(value == null) {
			//Passing the validation if the value is not supplied. 
			//Should check this scenario with @NonNull or @NonBlank
			return true;
		}

		try {
			SimpleDateFormat dateFormat = new SimpleDateFormat(datePattern);
			Date output = dateFormat.parse(value);	
			return output.before(Date.from(Instant.now()));
		} catch (Exception ignore) {
			//Either the received date is not in expected format or either a future dob
			return false;
		}
	}

}
