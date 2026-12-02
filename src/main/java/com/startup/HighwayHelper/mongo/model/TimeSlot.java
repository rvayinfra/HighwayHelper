package com.startup.HighwayHelper.mongo.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A daily operating slot of a business in 24h "HH:mm" format, applied every day.
 * If close is earlier than open, the slot runs past midnight (e.g. 17:00 - 02:00).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TimeSlot {

	private static final String HH_MM_REGEX = "^([01]\\d|2[0-3]):[0-5]\\d$";

	@NotNull(message = "The open time should not be null")
	@Pattern(regexp = HH_MM_REGEX, message = "open time should be in HH:mm format")
	private String open;

	@NotNull(message = "The close time should not be null")
	@Pattern(regexp = HH_MM_REGEX, message = "close time should be in HH:mm format")
	private String close;
}
