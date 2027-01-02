package com.startup.HighwayHelper.controller;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.UserSignUpException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.CategorySetting;
import com.startup.HighwayHelper.mongo.model.Document;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.mongo.service.UserDomainService;
import com.startup.HighwayHelper.request.CategorySettingRequest;
import com.startup.HighwayHelper.request.MenuItemListReuest;
import com.startup.HighwayHelper.request.MenuItemRequest;
import com.startup.HighwayHelper.request.SessionTimingsRequest;
import com.startup.HighwayHelper.request.TemporaryCloseRequest;
import com.startup.HighwayHelper.response.Category;
import com.startup.HighwayHelper.response.MenuItemList;
import com.startup.HighwayHelper.response.MenuItemUpdateResponse;
import com.startup.HighwayHelper.response.MenuTimingsResponse;
import com.startup.HighwayHelper.response.MenuListResonse;
import com.startup.HighwayHelper.response.OnBoardBusinessResponse;
import com.startup.HighwayHelper.response.UploadCertificateResponse;
import com.startup.HighwayHelper.s3bucket.AwsS3Utils;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.JWTUtils;
import com.startup.HighwayHelper.utils.MenuItemRules;
import com.startup.HighwayHelper.utils.MenuSessionUtils;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;
import com.startup.HighwayHelper.utils.ServiceHelperUtils;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@RestController
@Slf4j
@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER','SCOPE_RESTAURANT_OWNER','SCOPE_RESTAURANT_MANAGER')")
public class BusinessController {

	@Autowired
	BusinessDomainService businessDomainService;
	
	@Autowired
	UserDomainService userDomainService;

	@Autowired
	AwsS3Utils awsS3Utils;
	
	@Autowired
	JWTUtils jwtUtils;
	
	@Autowired
	ServiceHelperUtils serviceHelper;

	@PostMapping(path = "/addMenuItem/{businessId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public MenuItemUpdateResponse addMenuItem(@PathVariable String businessId,
			@RequestBody @Valid MenuItemRequest menuItemRequest) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to addMenuItem for business: " + businessId + " with name: "
				+ menuItemRequest.getName());
		MenuItem menuItem = null;
		try {
			Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + user);

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			} else if (businessDBObjet.getApprovalStatus() != null
					&& businessDBObjet.getApprovalStatus().equals(HighwayHelperConstants.APPROVED)) {
				
				//If the user in request is Restrunt owner he should be able edit only his Business.
				if(!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
					
					return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
							HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
				}

				String sessionError = MenuSessionUtils.validateItemSessions(businessDBObjet,
						MenuSessionUtils.normaliseAvailability(menuItemRequest.getSessionAvailability()), null);
				if (sessionError != null) {
					return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_ITEM_SESSION_CODE, businessId,
							null, sessionError);
				}

				menuItem = businessDomainService.addMenuItem(menuItemRequest, businessDBObjet);

				log.debug("MenuItem added successfully for business: " + businessId + " with name: "
						+ menuItemRequest.getName());

				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_CODE,
						businessId, menuItem.getId(),
						HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_MESSAGE);

			} else {
				// Approval status is pending or not available
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_RESTRAUNT_APPROVAL_PENDING_CODE, businessId,
						null, HighwayHelperConstants.HH_RESTRAUNT_APPROVAL_PENDING_MESSAGE);
			}

		} catch (HHDomainException e) {
			log.error("Exception occured while onBoardBusiness for business: " + businessId + " with name: "
					+ menuItemRequest.getName() + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

	}
	
	@PostMapping(path = "/addMenuItemList/{businessId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public MenuItemUpdateResponse addMenuItemList(@PathVariable String businessId,
			@RequestBody @Valid MenuItemListReuest menuItemListRequest) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to addMenuItem list for business: " + businessId );
		MenuItem menuItem = null;
		try {
			Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + user);

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			} else if (businessDBObjet.getApprovalStatus() != null
					&& businessDBObjet.getApprovalStatus().equals(HighwayHelperConstants.APPROVED)) {
				
				//If the user in request is Restrunt owner he should be able edit only his Business.
				if(!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
					
					return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
							HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
				}
				
				if(!CollectionUtils.isEmpty(menuItemListRequest.getMenuList())) {

				// Check every item first, so a bad item adds nothing
				for (MenuItemRequest menuItemRequest : menuItemListRequest.getMenuList()) {
					String fieldError = MenuItemRules.requestError(menuItemRequest);
					if (fieldError != null) {
						return new MenuItemUpdateResponse(HighwayHelperConstants.HH_DETAILS_VALIDATIONS_CODE, businessId,
								null, fieldError);
					}
					String sessionError = MenuSessionUtils.validateItemSessions(businessDBObjet,
							MenuSessionUtils.normaliseAvailability(menuItemRequest.getSessionAvailability()), null);
					if (sessionError != null) {
						return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_ITEM_SESSION_CODE,
								businessId, null, menuItemRequest.getName() + ": " + sessionError);
					}
				}

				for (MenuItemRequest menuItemRequest : menuItemListRequest.getMenuList()) {
				try {
					menuItem = businessDomainService.addMenuItem(menuItemRequest, businessDBObjet);

					log.debug("MenuItem added successfully for business: " + businessId + " with name: "
							+ menuItemRequest.getName());
					}catch (HHDomainException e) {
						log.error("Exception occured while onBoardBusiness for business: " + businessId + " with name: "
								+ menuItemRequest.getName() + "with message " + e.getMessage());
						throw new HHDomainException(e.getCode(), e.getMessage());
					}
				}
					
				}

				if (menuItem == null) {
					return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
							"menuList should contain at least one menu item");
				}
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_CODE,
						businessId, menuItem.getId(),
						HighwayHelperConstants.HH_MENU_ITEMS_ADDED_SUCCESSFUL_MESSAGE);

			} else {
				// Approval status is pending or not available
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_RESTRAUNT_APPROVAL_PENDING_CODE, businessId,
						null, HighwayHelperConstants.HH_RESTRAUNT_APPROVAL_PENDING_MESSAGE);
			}

		} catch (HHDomainException e) {
			log.error("Exception occured while adding menuList for business: " + businessId + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

	}

	@PostMapping(path = "/updateMenuItem/{businessId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public MenuItemUpdateResponse updateMenuItem(@PathVariable String businessId,
			@RequestBody @Valid MenuItemRequest menuItemRequest) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to updateMenuItem for business: " + businessId + " with id: "
				+ menuItemRequest.getId());
		MenuItem menuItem = null;
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User: " + user);
			if (businessId == null) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId, null,
						HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
			}

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			
			//If the user in request is Restrunt owner he should be able edit only his Business.
			if(!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
				
				return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			
			List<MenuItem> menuItemList = businessDBObjet.getMenuItems();
			if (!menuItemList.stream().anyMatch(i -> i.getId().equalsIgnoreCase(menuItemRequest.getId()))) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_MENUITEM_ID_CODE, businessId, null,
						HighwayHelperConstants.HH_INVALID_MENUITEM_MESSAGE);
			} else {
				Optional<MenuItem> dBmenuItem = menuItemList.stream()
						.filter(i -> i.getId().equalsIgnoreCase(menuItemRequest.getId())).findFirst();
				String sessionError = MenuSessionUtils.validateItemSessions(businessDBObjet,
						MenuSessionUtils.normaliseAvailability(menuItemRequest.getSessionAvailability()),
						dBmenuItem.get().getSessionAvailability());
				if (sessionError != null) {
					return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_ITEM_SESSION_CODE, businessId,
							null, sessionError);
				}
				MenuItem updatedMenuItem = updateFromMenuItemRequest(dBmenuItem.get(), menuItemRequest);
				menuItem = businessDomainService.updateMenuItem(updatedMenuItem, businessDBObjet);

				log.debug("MenuItem updated successfully for business: " + businessId + " with name: "
						+ menuItemRequest.getName());

				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_MENU_UPDATE_SUCCESSFUL_CODE,
						businessId, menuItem.getId(),
						HighwayHelperConstants.HH_MENU_UPDATE_SUCCESSFUL_MESSAGE);

			}

		} catch (HHDomainException e) {
			log.error("Exception occured while onBoardBusiness for business: " + businessId + " with name: "
					+ menuItemRequest.getName() + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

	}
	
	
	@Operation(summary = "Marks one menu item available or unavailable. Changes only isAvailable (nothing else on the item), so it never overwrites a price or description saved at the same time. Code 73 on success, 19 for an unknown item.")
	@PatchMapping(path = "/updateMenuItemAvailability/{businessId}/{menuItemId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public MenuItemUpdateResponse updateMenuItemAvailability(@PathVariable String businessId,
			@PathVariable String menuItemId, @RequestParam("isAvailable") boolean isAvailable) throws HHDomainException {
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		BusinessDBObject business = businessDomainService.findBusinessbyId(businessId);
		if (business == null) {
			return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId, null,
					HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
		}
		if (!isUserOwnerOfBusiness(authentication, business)) {
			return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
					HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
		}
		if (!businessDomainService.updateMenuItemAvailability(businessId, menuItemId, isAvailable)) {
			return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_MENUITEM_ID_CODE, businessId,
					menuItemId, HighwayHelperConstants.HH_INVALID_MENUITEM_MESSAGE);
		}
		log.info("Menu item " + menuItemId + " of business " + businessId + " marked "
				+ (isAvailable ? "available" : "unavailable") + " by " + authentication.getName());
		return new MenuItemUpdateResponse(HighwayHelperConstants.HH_MENU_ITEM_AVAILABILITY_UPDATED_CODE, businessId,
				menuItemId, isAvailable ? "Menu item is now available." : "Menu item is now unavailable.");
	}

	@DeleteMapping(path = "/deleteMenuItem/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public MenuItemUpdateResponse deleteMenuItem(@PathVariable String businessId,
			@RequestParam("menuId") String menuId) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to delete MenuItem for business: " + businessId + " with id: "
				+ menuId);
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + user);
			if (businessId == null) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId, null,
						HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
			}

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			
			//If the user in request is Restrunt owner he should be delete edit only his Business item.
			if(!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
				
				return new MenuItemUpdateResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			
			List<MenuItem> menuItemList = businessDBObjet.getMenuItems() == null ? new ArrayList<>()
					: businessDBObjet.getMenuItems();
			Optional<MenuItem> dBmenuItem = menuItemList.stream()
					.filter(i -> i.getId() != null && i.getId().equalsIgnoreCase(menuId)).findFirst();
			if (dBmenuItem.isEmpty()) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_MENUITEM_ID_CODE, businessId, null,
						HighwayHelperConstants.HH_INVALID_MENUITEM_MESSAGE);
			}
			MenuItem dbMenuItem = dBmenuItem.get();

			//Delete menu item entry from Database first, images are cleaned up after
			businessDomainService.deleteMenuItem(dbMenuItem, businessDBObjet);

			// Image keys are the folder pattern followed by the image file name (same as upload)
			if (!CollectionUtils.isEmpty(dbMenuItem.getImages())) {
				String folder = HighwayHelperConstants.BUSINESS_MENUITEM_IMAGES_FILEPATH_PATTERN.formatted(businessId,
						dbMenuItem.getId());
				List<String> filePaths = dbMenuItem.getImages().stream().map(image -> folder.concat(image.getId()))
						.toList();
				if (!awsS3Utils.deleteFilesOnS3Bucket(filePaths)) {
					log.warn("Menu item " + menuId + " deleted but its images could not be removed from S3: " + filePaths);
				}
			}

			log.debug("MenuItem deleted successfully for business: " + businessId + " with name: "
					+ dbMenuItem.getName());

			return new MenuItemUpdateResponse(HighwayHelperConstants.HH_MENU_ITEM_DELETED_CODE, businessId,
					dbMenuItem.getId(), HighwayHelperConstants.HH_MENU_ITEM_DELETED_MESSAGE);

		} catch (HHDomainException e) {
			log.error("Exception occured while onBoardBusiness for business: " + businessId + " with menu id: "
					+ menuId + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

	}
	
	/**
	 * Restaurant app menu: every item and category with its settings, for editing.
	 * Customers should call /customer/getMenuList/{businessId}; until the customer app
	 * switches, a customer calling this API still gets the customer menu.
	 */
	@PreAuthorize("isAuthenticated()")
	@GetMapping(path = "/getMenuList/{businessId}")
	public MenuListResonse getMenuList(@PathVariable String businessId) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to get MenuItemList for business: " + businessId);
		MenuItemList menuItemList;
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			log.info("logged in User" + authentication.getName());

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null) {
				return new MenuListResonse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, new ArrayList<>(),
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

			ZonedDateTime now = ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE);
			if (jwtUtils.isCustomer()) {
				// Deprecated for customers: kept so the current customer app keeps working
				menuItemList = businessDomainService.buildCustomerMenu(businessDBObjet, now);
			} else if (!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
				// Restaurant owner/manager can see only their own business, admins any
				return new MenuListResonse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			} else {
				menuItemList = businessDomainService.buildRestaurantMenu(businessDBObjet, now);
			}
			log.debug("get MenuItemList successfully for business: " + businessId);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting MenuItemList for business: " + businessId + "with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
		return new MenuListResonse(HighwayHelperConstants.HH_MENU_RETRIEVED_SUCCESSFUL_CODE, businessId,
				menuItemList, HighwayHelperConstants.HH_MENU_RETRIEVED_SUCCESSFUL_MESSAGE);

	}

	@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER')")
	@Operation(summary = "Sets a restaurant's star rating (0 to 5, one decimal) shown to customers. Admin only until customer ratings exist")
	@PutMapping(path = "/business/rating/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public com.startup.HighwayHelper.response.Response updateRating(@PathVariable String businessId,
			@RequestParam double rating) throws HHDomainException {

		if (Double.isNaN(rating) || rating < 0 || rating > 5) {
			return new com.startup.HighwayHelper.response.Response(HighwayHelperConstants.HH_INVALID_RATING_CODE,
					HighwayHelperConstants.HH_INVALID_RATING_MESSAGE);
		}
		if (businessDomainService.findBusinessbyId(businessId) == null) {
			return new com.startup.HighwayHelper.response.Response(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE,
					HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
		}
		java.util.Map<String, Object> updateMap = new java.util.HashMap<>();
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.RATING, Math.round(rating * 10) / 10.0);
		businessDomainService.updateBusinessFieldsbyId(businessId, updateMap);
		return new com.startup.HighwayHelper.response.Response(HighwayHelperConstants.HH_RATING_UPDATED_CODE,
				HighwayHelperConstants.HH_RATING_UPDATED_MESSAGE);
	}

	@Operation(summary = "Replaces the settings of one menu category: enabled=false hides all its items from customers; availableHours (daily HH:mm slots inside the turned-on menu sessions) overrides the items' own session availability. Send availableHours empty or null to remove the override.")
	@PutMapping(path = "/business/categorySettings/{businessId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public OnBoardBusinessResponse updateCategorySetting(@PathVariable String businessId,
			@RequestBody @Valid CategorySettingRequest request) throws HHDomainException {

		log.debug("Received a request to update category " + request.getCategory() + " for business: " + businessId);
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

		if (businessDBObjet == null) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
					HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
		}
		if (!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId,
					HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
		}
		String category = request.getCategory().trim();
		if (!businessDomainService.hasCategory(businessDBObjet, category)) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_CATEGORY_CODE, businessId,
					HighwayHelperConstants.HH_INVALID_CATEGORY_MESSAGE + category);
		}
		String hoursError = MenuSessionUtils.validateCategoryHours(category, request.getAvailableHours(),
				MenuSessionUtils.effectiveTimings(businessDBObjet));
		if (hoursError != null) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_CATEGORY_CODE, businessId,
					hoursError);
		}

		businessDomainService.updateCategorySetting(businessDBObjet,
				new CategorySetting(category, request.getEnabled() == null ? Boolean.TRUE : request.getEnabled(),
						CollectionUtils.isEmpty(request.getAvailableHours()) ? null : request.getAvailableHours()),
				authentication.getName());
		log.debug("Category " + category + " updated for business: " + businessId);
		return new OnBoardBusinessResponse(HighwayHelperConstants.HH_CATEGORY_UPDATED_CODE, businessId,
				HighwayHelperConstants.HH_CATEGORY_UPDATED_MESSAGE);
	}

	@PostMapping(path = "/uploadImages/{itemId}/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> uploadPDFs(@PathVariable String itemId, @PathVariable String id,
			@RequestParam Map<String, MultipartFile> fileMap) throws IOException, HHDomainException {

		List<UploadCertificateResponse> response = new ArrayList<>();
		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.WRAP_ROOT_VALUE, false);
		try {

			Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(id);

			if (businessDBObjet == null) {
				return ResponseEntity.ok("Business unit not found");
			}
			
			//If the user in request is Restrunt owner he should be able edit only his Business.
			if(!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
				
				return ResponseEntity.ok(HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			
			}
			List<MenuItem> menuItemList=new ArrayList<>();
			if (CollectionUtils.isEmpty(businessDBObjet.getMenuItems())
					|| businessDBObjet.getMenuItems().stream().noneMatch(i -> itemId.equals(i.getId()))) {
				return ResponseEntity.ok("MenuItem not found");
			}
			menuItemList=businessDBObjet.getMenuItems();
			String filePath = HighwayHelperConstants.BUSINESS_MENUITEM_IMAGES_FILEPATH_PATTERN.formatted(id, itemId);
			for (int i = 0; i < menuItemList.size(); i++) {
			    MenuItem menuItem = menuItemList.get(i);
				if (itemId.equals(menuItem.getId())) {
					System.out.println("itemId: "+itemId+" menuItem id: "+menuItem.getId());
					List<Document> dbimagesList = menuItem.getImages() == null ? new ArrayList<>()
							: menuItem.getImages();
					fileMap.entrySet().stream().forEach((entry) -> {
						String fileName = serviceHelper.replaceExtension(entry.getValue().getOriginalFilename());
						InputStream inputStream;
						try {
							inputStream = serviceHelper.convertToWebPStream(entry.getValue());
						} catch (Exception e) {
							log.error("Exception occured in reading the input stream from the file attached : " + e);
							response.add(new UploadCertificateResponse(entry.getKey(),
									HighwayHelperConstants.HH_FILE_UPLOAD_FAILED));
							return; // only skips this interation
						}
						if (dbimagesList.stream().anyMatch(image -> image.getId().equalsIgnoreCase(fileName))) {
							log.error("Exception due to duplicate file upload ");
							response.add(new UploadCertificateResponse(entry.getKey(),
									HighwayHelperConstants.HH_FILE_UPLOAD_FAILED));
							return;
						}
						awsS3Utils.uploadToS3Bucket(filePath.concat(fileName), inputStream);
						Document document = getDocument(entry.getKey(), fileName);
						response.add(new UploadCertificateResponse(entry.getKey(),
								HighwayHelperConstants.HH_FILE_UPLOADED_SUCCESSFULLY));
						dbimagesList.add(document);
					});
					menuItem.setImages(dbimagesList);
					menuItem = businessDomainService.updateMenuItem(menuItem, businessDBObjet);
					return ResponseEntity.ok().body(mapper.writeValueAsString(response));
				}

			}

		} catch (HHDomainException e) {
			log.error("Exception occured while uploadDocument for id " + id + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

		
		return ResponseEntity.ok().body(mapper.writeValueAsString(response));
	}

	
	@Operation(summary = "Menu Timings of a restaurant: its sessions (Breakfast, Lunch, Evening Snacks, Dinner, Late Night and any custom ones, each with enabled on/off) and weekly off days. Defaults are returned until the restaurant saves its own.")
	@GetMapping(path = "/business/sessionTimings/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public MenuTimingsResponse getSessionTimings(@PathVariable String businessId) throws HHDomainException {

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);
		if (businessDBObjet == null) {
			return new MenuTimingsResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
					HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
		}
		if (!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
			return new MenuTimingsResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId,
					HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
		}
		MenuTimingsResponse response = new MenuTimingsResponse(HighwayHelperConstants.HH_SESSION_TIMINGS_RETRIEVED_CODE,
				businessId, HighwayHelperConstants.HH_SESSION_TIMINGS_RETRIEVED_MESSAGE);
		response.setSessionTimings(MenuSessionUtils.effectiveTimings(businessDBObjet));
		response.setWeeklyOff(MenuSessionUtils.weeklyOff(businessDBObjet));
		return response;
	}

	@Operation(summary = "Saves Menu Timings. The restaurant is open only while a turned-on session runs. Fixed sessions not sent keep their current values; custom sessions not sent are deleted (refused while menu items use them). A new custom session needs name, open and close; its key is made from the name. Turned-on sessions must not overlap and at least one must be on. weeklyOff: null keeps the current days, [] means none. Category hours must stay within the turned-on sessions.")
	@PutMapping(path = "/business/sessionTimings/{businessId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public MenuTimingsResponse updateSessionTimings(@PathVariable String businessId,
			@RequestBody @Valid SessionTimingsRequest request) throws HHDomainException {

		log.debug("Received a request to update menu timings for business: " + businessId);
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

		if (businessDBObjet == null) {
			return new MenuTimingsResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
					HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
		}
		// Restaurant owner/manager can edit only their own business, admins can edit any
		if (!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
			return new MenuTimingsResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId,
					HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
		}
		MenuSessionUtils.TimingsCheck check = MenuSessionUtils.checkTimings(request.getSessionTimings(),
				MenuSessionUtils.effectiveTimings(businessDBObjet));
		String sessionError = check.error();
		if (sessionError == null) {
			sessionError = MenuSessionUtils.validateWeeklyOff(request.getWeeklyOff());
		}
		if (sessionError == null) {
			sessionError = MenuSessionUtils.validateRemovedSessions(check.timings(), businessDBObjet.getMenuItems());
		}
		if (sessionError == null && businessDBObjet.getCategorySettings() != null) {
			// Category override hours must still fit the turned-on sessions
			for (CategorySetting setting : businessDBObjet.getCategorySettings()) {
				String categoryError = setting == null ? null
						: MenuSessionUtils.validateCategoryHours(setting.getName(), setting.getAvailableHours(),
								check.timings());
				if (categoryError != null) {
					sessionError = categoryError + ". Update that category's hours first.";
					break;
				}
			}
		}
		if (sessionError != null) {
			return new MenuTimingsResponse(HighwayHelperConstants.HH_INVALID_SESSION_TIMINGS_CODE, businessId,
					sessionError);
		}

		businessDomainService.updateSessionTimings(businessDBObjet, check.timings(), request.getWeeklyOff(),
				authentication.getName());
		log.debug("Menu timings updated for business: " + businessId);
		MenuTimingsResponse response = new MenuTimingsResponse(HighwayHelperConstants.HH_SESSION_TIMINGS_UPDATED_CODE,
				businessId, HighwayHelperConstants.HH_SESSION_TIMINGS_UPDATED_MESSAGE);
		response.setSessionTimings(check.timings());
		response.setWeeklyOff(request.getWeeklyOff() != null ? request.getWeeklyOff()
				: MenuSessionUtils.weeklyOff(businessDBObjet));
		return response;
	}

	@PutMapping(path = "/business/temporarilyClosed/{businessId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public OnBoardBusinessResponse updateTemporaryClose(@PathVariable String businessId,
			@RequestBody @Valid TemporaryCloseRequest request) throws HHDomainException {

		log.debug("Received a request to update temporary close for business: " + businessId + " closed: "
				+ request.getClosed());
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

		if (businessDBObjet == null) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
					HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
		}
		if (!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId,
					HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
		}
		if (request.getClosed() && request.getReopenAt() != null
				&& !request.getReopenAt().toInstant().isAfter(Instant.now())) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId,
					"reopenAt should be a future time");
		}

		businessDomainService.updateTemporaryClose(businessDBObjet, request.getClosed(), request.getReopenAt(),
				authentication.getName());
		log.debug("Temporary close updated for business: " + businessId);
		return new OnBoardBusinessResponse(HighwayHelperConstants.HH_TEMPORARY_CLOSE_UPDATED_CODE, businessId,
				HighwayHelperConstants.HH_TEMPORARY_CLOSE_UPDATED_MESSAGE);
	}

	private MenuItem updateFromMenuItemRequest(MenuItem menuItem, MenuItemRequest menuItemRequest) {
		menuItem.setId(menuItemRequest.getId());
		menuItem.setCategory(menuItemRequest.getCategory());
		menuItem.setName(menuItemRequest.getName());
		menuItem.setDescription(menuItemRequest.getDescription());
		menuItem.setIngredients(menuItemRequest.getIngredients());
		menuItem.setMenutype(MenuItem.MenuType.valueOf(menuItemRequest.getMenutype()));
		menuItem.setIsAvailable(menuItemRequest.getIsAvailable());
		menuItem.setQuantity(menuItemRequest.getQuantity());
		menuItem.setPrice(menuItemRequest.getPrice());
		menuItem.setIsHalfPlateEnabled(menuItemRequest.getIsHalfPlateEnabled());
		menuItem.setHalfPlateDescription(menuItemRequest.getHalfPlateDescription());
		menuItem.setHalfPlatePrice(menuItemRequest.getHalfPlatePrice());
		menuItem.setHalfPlateQuantity(menuItemRequest.getHalfPlateQuantity());
		// Missing sessions on update keep the current value
		List<String> sessions = MenuSessionUtils.normaliseAvailability(menuItemRequest.getSessionAvailability());
		if (sessions != null) {
			menuItem.setSessionAvailability(sessions);
		}
		return menuItem;
	}

	private Document getDocument(String key, String fileName) {
		Document document = new Document();
		document.setId(fileName);
		document.setName(key);
		document.setType("webp");
		return document;
	}

	private Boolean isUserOwnerOfBusiness(Authentication authentication, BusinessDBObject businessDBObject) {

		Boolean isOwner = Boolean.FALSE;
		String userBusinessId=null;
		try {
			UserDBObject user=userDomainService.findByUserName(authentication.getName());
			userBusinessId=user.getBusinessId();
		} catch (HHDomainException e) {
			e.printStackTrace();
		} 

		if (jwtUtils.isAdminOrSuperUser() || (jwtUtils.isRestrauntOwnerOrRestrauntManager()
				&& businessDBObject.getId() != null && businessDBObject.getId().equals(userBusinessId))) {

			isOwner = Boolean.TRUE;
		}

		return isOwner;
	}

}
