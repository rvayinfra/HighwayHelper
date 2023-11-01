package com.startup.HighwayHelper.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.dto.BusinessDTO;
import com.startup.HighwayHelper.mongo.model.MenuItem;

import lombok.AllArgsConstructor;
import lombok.Data;

@JsonRootName("MenuListResonse")
@Data
@AllArgsConstructor
public class MenuListResonse {
	String code;
	String businessId;
	List<MenuItem> menuItemList;
	String message;
}
