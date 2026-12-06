package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonRootName("RelinkBusinessUsersResponse")
public class RelinkBusinessUsersResponse {

	private String code;
	private int linked;
	private int alreadyLinked;
	private int failed;
	private List<Result> results;

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Result {
		private String userId;
		private String businessId;
		// LINKED, ALREADY_LINKED, NO_BUSINESS_ID or BUSINESS_NOT_FOUND
		private String status;
	}
}
