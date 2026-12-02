package com.startup.HighwayHelper.request;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.mongo.model.Address;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
import com.startup.HighwayHelper.mongo.model.TimeSlot;
import com.startup.HighwayHelper.mongo.model.UserInfo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@JsonRootName(value = "OnBoardBusinessRequest")
public class OnBoardBusinessRequest {
	
	private String id;

	private String type;
	
	@NotBlank(message ="The businessName should not be null or empty")
	@NotNull(message ="The businessName should not be null or empty")
	private String name;

	private Address address;
	
	@NotBlank(message ="The phoneNo should not be null or empty")
	@NotNull(message ="The phoneNo should not be null or empty")
	@Pattern(regexp = "^[6-9]\\d{9}$" , message = "phoneNo supplied is not valid")
	private String phoneNo;
	
	@Valid
	private UserInfo ownerInfo;

	// Required at onboarding (checked in the controller, as this request is also used by updateBusiness)
	private List<@Valid TimeSlot> operatingHours;

	// Optional at onboarding; default session timings apply when not given
	private List<@Valid SessionTiming> sessionTimings;

}
