package com.startup.HighwayHelper.response;

import com.fasterxml.jackson.annotation.JsonRootName;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("MenuItemUpdateResponse")
@Data
@AllArgsConstructor
public class MenuItemUpdateResponse {

	String code;
	String businessId;
	String menuItemId;
	String message;
}
