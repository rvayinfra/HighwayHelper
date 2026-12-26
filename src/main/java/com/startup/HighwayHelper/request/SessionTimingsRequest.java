package com.startup.HighwayHelper.request;

import java.time.DayOfWeek;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.mongo.model.SessionTiming;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

/** Menu Timings screen: the sessions (fixed and custom) and the weekly off days. */
@Data
@JsonRootName("SessionTimingsRequest")
public class SessionTimingsRequest {

	@NotEmpty(message = "At least one session timing is required")
	private List<@Valid SessionTiming> sessionTimings;

	// Days closed all day, e.g. ["MONDAY"]; [] for none, null keeps the current days
	private List<DayOfWeek> weeklyOff;
}
