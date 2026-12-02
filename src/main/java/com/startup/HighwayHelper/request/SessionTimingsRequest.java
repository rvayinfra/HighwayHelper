package com.startup.HighwayHelper.request;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.mongo.model.SessionTiming;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

@Data
@JsonRootName("SessionTimingsRequest")
public class SessionTimingsRequest {

	@NotEmpty(message = "At least one session timing is required")
	private List<@Valid SessionTiming> sessionTimings;
}
