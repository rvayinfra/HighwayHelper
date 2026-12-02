package com.startup.HighwayHelper.request;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.mongo.model.TimeSlot;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

@Data
@JsonRootName("OperatingHoursRequest")
public class OperatingHoursRequest {

	@NotEmpty(message = "At least one operating hours slot is required")
	private List<@Valid TimeSlot> operatingHours;
}
