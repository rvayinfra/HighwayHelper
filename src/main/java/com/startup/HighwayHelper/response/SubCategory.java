package com.startup.HighwayHelper.response;

import java.util.List;

import com.startup.HighwayHelper.mongo.model.MenuItem;

import lombok.Data;

@Data
public class SubCategory {

	private String name;
	private List<MenuItem> itemList;
}
