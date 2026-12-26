package com.startup.HighwayHelper.response;

import java.time.DayOfWeek;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.mongo.model.SessionTiming;

import lombok.Data;
import lombok.NoArgsConstructor;

/** Menu Timings of a restaurant: its sessions (fixed and custom) and weekly off days. */
@Data
@NoArgsConstructor
@JsonRootName("MenuTimingsResponse")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MenuTimingsResponse {

	String code;
	String id;
	String message;
	List<SessionTiming> sessionTimings;
	List<DayOfWeek> weeklyOff;

	public MenuTimingsResponse(String code, String id, String message) {
		this.code = code;
		this.id = id;
		this.message = message;
	}
}
