package com.startup.HighwayHelper.response;

import com.fasterxml.jackson.annotation.JsonRootName;
import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("MenuListResonse")
@Data
@AllArgsConstructor
public class MenuListResonse {
	String code;
	String businessId;
	Object menuItemList;
	String message;
}
