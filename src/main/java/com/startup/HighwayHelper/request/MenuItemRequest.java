package com.startup.HighwayHelper.request;

import com.fasterxml.jackson.annotation.JsonRootName;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
@JsonRootName("MenuItemRequest")
public class MenuItemRequest {

	private Long id;
	
	@NotBlank(message ="The name should not be null or empty")
	@NotNull(message ="The name should not be null or empty")
	private String name;
	
    private String description;
    
    private String ingredients;
    
    @NotNull(message ="The menutype should not be null or empty")
//    @Pattern(regexp = "^veg$|^nonveg$", message = "allowed input: veg or nonveg")
    private String menutype;  // veg or non-veg
    
    @NotBlank(message ="The category should not be null or empty")
	@NotNull(message ="The category should not be null or empty")
    private String category;
    
	private String subcategory;
	
	private String quantity;
	
	private Boolean isHalfPlateEnabled;
	
	private String halfPlateQuantity;
	
	private String halfPlateDescription;
	
	private double halfPlatePrice;
	
	@DecimalMax("5000.0") @DecimalMin("1.0") 
    private double price;
	
    private String itemType;
    
    private Boolean isAvailable;  
	
}
