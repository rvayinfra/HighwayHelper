package com.startup.HighwayHelper.request;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.mongo.model.TimeSlot;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Replaces the settings of one menu category. Example:
 * {"CategorySettingRequest": {"category": "Biryani", "enabled": true,
 *  "availableHours": [{"open": "12:00", "close": "15:30"}]}}
 */
@Data
@JsonRootName("CategorySettingRequest")
public class CategorySettingRequest {

	@NotBlank(message = "category should not be null or empty")
	private String category;

	// false hides the whole category from customers; null means true
	private Boolean enabled;

	// Optional override of the items' availability hours; null or empty removes the override
	private List<@Valid TimeSlot> availableHours;
}
