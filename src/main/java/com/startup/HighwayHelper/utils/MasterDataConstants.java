package com.startup.HighwayHelper.utils;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.startup.HighwayHelper.mongo.model.MenuItem.MenuType;

public class MasterDataConstants {
	
	public static final List<String> MENU_TYPES = Arrays.asList(MenuType.VEG.toString(),MenuType.NON_VEG.toString());
    public static final List<String> FILES_REQUIRED_BY_BUSINESS = Arrays.asList(
            "FoodLicenseCertificate", "GSTCertificate",
            "TradeLicenseCertificate", "WaterLicenseCertificate", "PestControlCertificate");

    public static final Map<String, List<String>> ApprovalItemMap = new HashMap<>();
    public static final Map<String, List<String>> SecondLevelItemMap = new HashMap<>();

    static {
        ApprovalItemMap.put("feedbackPoints", Arrays.asList("Excellent", "VeryGood", "Good", "Average", "Poor"));
        ApprovalItemMap.put("carParkingCapacity", Arrays.asList("1-5", "6-10", "10-15", "15Above"));
        ApprovalItemMap.put("seatCapacity", Arrays.asList("1-5", "6-10", "10-15", "15Above"));
        ApprovalItemMap.put("kitchenHygiene", Arrays.asList("VegetableCleanliness", "UtensilsCleanliness"));
        ApprovalItemMap.put("feedbackItemsList", Arrays.asList("restRoomCapacity", "restaurantCleanliness", "ambiance"));
        ApprovalItemMap.put("checkList", Arrays.asList("AC", "PurifiedWater"));
    }
    
    static {
    	SecondLevelItemMap.put("checkList", Arrays.asList("Category Checked", "Spellings Checked", "Items Images Relevance Checked", "Image Quality Checked"));
    	SecondLevelItemMap.put("mandatoryList", Arrays.asList("Item Name", "Price", "Quantity", "Description of the Item (Ingredients)"));      
    }

	public static List<String> getMenuTypes() {
		return MENU_TYPES;
	}

	public static List<String> getFilesRequiredByBusiness() {
		return FILES_REQUIRED_BY_BUSINESS;
	}

	public static Map<String, List<String>> getApprovalitemmap() {
		return ApprovalItemMap;
	}
	
	public static Map<String, List<String>> getSecondLevelItemMap() {
		return SecondLevelItemMap;
	}

	/**
	 * The default menu sessions (Menu Timings screen before the restaurant saves its own),
	 * as plain maps so the JSON has exactly these fields.
	 */
	public static List<Map<String, Object>> getDefaultSessionTimings() {
		return HighwayHelperConstants.DEFAULT_SESSION_TIMINGS.stream().map(t -> {
			Map<String, Object> m = new java.util.LinkedHashMap<>();
			m.put("session", t.getSession());
			m.put("name", t.getName());
			m.put("open", t.getOpen());
			m.put("close", t.getClose());
			m.put("enabled", t.isOn());
			m.put("custom", Boolean.FALSE);
			return m;
		}).toList();
	}

	
    
    
}
