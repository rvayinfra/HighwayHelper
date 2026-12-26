package com.startup.HighwayHelper.mongo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Timing of one menu session in 24h "HH:mm" format, applied every day. If close is
 * earlier than open, the session runs past midnight (e.g. 19:00 - 00:00 or 20:00 - 02:00).
 * The restaurant is open only while an enabled session runs.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionTiming {

	private static final String HH_MM_REGEX = "^([01]\\d|2[0-3]):[0-5]\\d$";

	// Key the menu items refer to: BREAKFAST, LUNCH, EVENING_SNACKS, DINNER, LATE_NIGHT,
	// or a custom key. For a new custom session send only name; the key is made from it.
	@Size(max = 40, message = "session should be at most 40 characters")
	private String session;

	// Display name, e.g. "Evening Snacks"; required for a custom session
	@Size(max = 30, message = "Session name should be at most 30 characters")
	private String name;

	@NotNull(message = "The open time should not be null")
	@Pattern(regexp = HH_MM_REGEX, message = "open time should be in HH:mm format")
	private String open;

	@NotNull(message = "The close time should not be null")
	@Pattern(regexp = HH_MM_REGEX, message = "close time should be in HH:mm format")
	private String close;

	// false = turned off (the toggle on Menu Timings); null counts as on
	private Boolean enabled;

	// Set by the server: true for sessions the restaurant added itself
	private Boolean custom;

	public SessionTiming(MealSession session, String open, String close, boolean enabled) {
		this(session.name(), session.getDisplayName(), open, close, enabled, Boolean.FALSE);
	}

	@JsonIgnore
	public boolean isOn() {
		return !Boolean.FALSE.equals(enabled);
	}
}
