package com.startup.HighwayHelper.response;

import java.util.List;

import lombok.Data;

@Data
public class Category {
 private String name;
 private List<SubCategory> subcategories;
}
