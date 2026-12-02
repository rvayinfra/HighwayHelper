package com.startup.HighwayHelper.request;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonRootName;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@JsonRootName("TemporaryCloseRequest")
public class TemporaryCloseRequest {

	// true to close the business now, false to reopen it
	@NotNull(message = "closed should not be null")
	private Boolean closed;

	// Optional, only used when closed is true. The business reopens automatically at
	// this time (ISO-8601, e.g. 2026-12-03T06:00:00+05:30). Null means closed until reopened manually.
	private Date reopenAt;
}
