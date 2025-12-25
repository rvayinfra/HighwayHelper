package com.startup.HighwayHelper.request;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonRootName;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@JsonRootName("MenuItemListRequest")
public class MenuItemListReuest {
	
	@Size(min = 1, max = 50, message = "Menu list must contain between 1 and 50 items")
	private List<@Valid MenuItemRequest> menuList;

}
