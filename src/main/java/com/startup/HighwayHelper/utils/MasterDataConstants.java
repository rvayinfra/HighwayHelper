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

    static {
        ApprovalItemMap.put("feedbackPoints", Arrays.asList("Excellent", "VeryGood", "Good", "Average", "Poor"));
        ApprovalItemMap.put("carParkingCapacity", Arrays.asList("1-5", "6-10", "10-15", "15Above"));
        ApprovalItemMap.put("seatCapacity", Arrays.asList("1-5", "6-10", "10-15", "15Above"));
        ApprovalItemMap.put("kitchenHygiene", Arrays.asList("VegetableCleanliness", "UtensilsCleanliness"));
        ApprovalItemMap.put("feedbackItemsList", Arrays.asList("restRoomCapacity", "restaurantCleanliness", "ambiance"));
        ApprovalItemMap.put("checkList", Arrays.asList("AC", "PurifiedWater"));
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

	
    
    
}
