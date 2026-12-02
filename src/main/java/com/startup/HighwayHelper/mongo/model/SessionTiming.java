package com.startup.HighwayHelper.mongo.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Business level timing of a meal session in 24h "HH:mm" format, applied every day.
 * If close is earlier than open, the session runs past midnight (e.g. 18:30 - 01:00).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionTiming {

	private static final String HH_MM_REGEX = "^([01]\\d|2[0-3]):[0-5]\\d$";

	@NotNull(message = "The session should not be null")
	private MealSession session;

	@NotNull(message = "The open time should not be null")
	@Pattern(regexp = HH_MM_REGEX, message = "open time should be in HH:mm format")
	private String open;

	@NotNull(message = "The close time should not be null")
	@Pattern(regexp = HH_MM_REGEX, message = "close time should be in HH:mm format")
	private String close;
}
