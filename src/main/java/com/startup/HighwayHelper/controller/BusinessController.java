package com.startup.HighwayHelper.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.UserSignUpException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.request.MenuItemRequest;
import com.startup.HighwayHelper.response.MenuItemUpdateResponse;
import com.startup.HighwayHelper.response.MenuListResonse;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@RestController
@Slf4j
@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER')")
public class BusinessController {
	
	@Autowired
	BusinessDomainService businessDomainService;
	
	@PostMapping(path = "/addMenuItem/{businessId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public MenuItemUpdateResponse addMenuItem(@PathVariable String businessId,  @RequestBody @Valid MenuItemRequest menuItemRequest)
			throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to addMenuItem for business: " + businessId +" with name: "+menuItemRequest.getName());
		MenuItem menuItem = null;
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + user);
			
			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						businessId,null, HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			else if(businessDBObjet.getApprovalStatus() != null && businessDBObjet.getApprovalStatus().equals(HighwayHelperConstants.APPROVED)) {
				
				menuItem = businessDomainService.addMenuItem(menuItemRequest,businessDBObjet);

				log.debug("MenuItem added successfully for business: " + businessId +" with name: "+menuItemRequest.getName());
				
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_CODE,
						businessId,menuItem.getId(), HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_MESSAGE);

			}
			else {
				//Approval status is pending or not available
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_RESTRAUNT_APPROVAL_PENDING_CODE,
						businessId,null, HighwayHelperConstants.HH_RESTRAUNT_APPROVAL_PENDING_MESSAGE);
			}

			
		} catch (HHDomainException e) {
			log.error("Exception occured while onBoardBusiness for business: " + businessId +" with name: "+menuItemRequest.getName()
					+ "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

	}
	
	@GetMapping(path = "/getMenuList/{businessId}")
	public MenuListResonse addMenuItem(@PathVariable String businessId) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to get MenuItemList for business: " + businessId);
		Object groupedMenu = null;
		List<MenuItem> menuItems = null;
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + authentication.getName());

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null) {
				return new MenuListResonse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, menuItems,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

			menuItems = businessDBObjet.getMenuItems();
			
			groupedMenu = menuItems.stream().collect(Collectors.groupingBy(MenuItem::getCategory , Collectors.groupingBy(MenuItem::getSubcategory)));
			log.debug("get MenuItemList successfully for business: " + businessId);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting MenuItemList for business: " + businessId + "with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
		return new MenuListResonse(HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_SUCCESSFUL_CODE, businessId, groupedMenu,
				HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_SUCCESSFUL_MESSAGE);

	}

}
