package com.startup.HighwayHelper.exception;

import org.apache.tomcat.util.http.fileupload.impl.SizeLimitExceededException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import com.startup.HighwayHelper.response.TTErrorResponse;
import com.startup.HighwayHelper.response.UserSignUpResponse;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

@ControllerAdvice
public class TTExceptionController {

	
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	@ExceptionHandler(UserSignUpException.class)
	@ResponseBody
	public UserSignUpResponse userSignUpException(UserSignUpException ex) {
		return new UserSignUpResponse(ex.getCode(), ex.getMessage());
	}
	
	@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
	@ExceptionHandler(HHInternalException.class)
	@ResponseBody
	public TTErrorResponse internalError(HHInternalException ex) {
		return new TTErrorResponse(ex.getCode(), ex.getMessage());
	}
	
	
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	@ExceptionHandler(MethodArgumentNotValidException.class)
	@ResponseBody
	public UserSignUpResponse argumentsInvalidException(MethodArgumentNotValidException ex) {
		var error = ex.getBindingResult().getAllErrors().get(0);
		String message = error.getDefaultMessage();
		// An item inside a list (e.g. menuList[1].description): name the item, "Veg Biryani: The description is required"
		if (error instanceof org.springframework.validation.FieldError fieldError && fieldError.getField().contains("]")) {
			try {
				String item = fieldError.getField().substring(0, fieldError.getField().lastIndexOf(']') + 1);
				Object name = new org.springframework.beans.BeanWrapperImpl(ex.getBindingResult().getTarget())
						.getPropertyValue(item + ".name");
				if (name != null && !name.toString().isBlank()) {
					message = name + ": " + message;
				}
			} catch (Exception e) {
				// No name to add: keep the plain message
			}
		}
		return new UserSignUpResponse(HighwayHelperConstants.HH_DETAILS_VALIDATIONS_CODE, message);
	}
	
	
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	@ExceptionHandler(SizeLimitExceededException.class)
	@ResponseBody
	public TTErrorResponse internalError(SizeLimitExceededException ex) {
		return new TTErrorResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, ex.getMessage());
	}
	
}
 