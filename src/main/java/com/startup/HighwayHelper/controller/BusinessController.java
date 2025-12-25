package com.startup.HighwayHelper.controller;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.luciad.imageio.webp.WebPWriteParam;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.UserSignUpException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.Document;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.mongo.service.UserDomainService;
import com.startup.HighwayHelper.request.MenuItemListReuest;
import com.startup.HighwayHelper.request.MenuItemRequest;
import com.startup.HighwayHelper.response.Category;
import com.startup.HighwayHelper.response.MenuItemList;
import com.startup.HighwayHelper.response.MenuItemUpdateResponse;
import com.startup.HighwayHelper.response.MenuListResonse;
import com.startup.HighwayHelper.response.SubCategory;
import com.startup.HighwayHelper.response.UploadCertificateResponse;
import com.startup.HighwayHelper.s3bucket.AwsS3Utils;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.JWTUtils;
import com.startup.HighwayHelper.utils.ServiceHelperUtils;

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

				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_CODE,
						businessId, menuItem.getId(),
						HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_MESSAGE);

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
				MenuItem updatedMenuItem = updateFromMenuItemRequest(dBmenuItem.get(), menuItemRequest);
				menuItem = businessDomainService.updateMenuItem(updatedMenuItem, businessDBObjet);

				log.debug("MenuItem added successfully for business: " + businessId + " with name: "
						+ menuItemRequest.getName());

				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_CODE,
						businessId, menuItem.getId(),
						HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_MESSAGE);

			}

		} catch (HHDomainException e) {
			log.error("Exception occured while onBoardBusiness for business: " + businessId + " with name: "
					+ menuItemRequest.getName() + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

	}
	
	
	@DeleteMapping(path = "/deleteMenuItem/{businessId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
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
			
			List<MenuItem> menuItemList = businessDBObjet.getMenuItems();
			if (!menuItemList.stream().anyMatch(i -> i.getId().equalsIgnoreCase(menuId))) {
				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_INVALID_MENUITEM_ID_CODE, businessId, null,
						HighwayHelperConstants.HH_INVALID_MENUITEM_MESSAGE);
			} else {
				Optional<MenuItem> dBmenuItem = menuItemList.stream()
						.filter(i -> i.getId().equalsIgnoreCase(menuId)).findFirst();

				MenuItem dbMenuItem = dBmenuItem.get();
				
				
				List<String> filePaths = new ArrayList<>();
				dbMenuItem.getImages().forEach( (image) -> {
					
					filePaths.add(HighwayHelperConstants.BUSINESS_MENUITEM_IMAGES_FILEPATH_PATTERN.formatted(businessId, dbMenuItem.getId()));
				});
				//Deleting all the images in the S3 Bucket
				awsS3Utils.deleteFilesOnS3Bucket(filePaths);
				
				//Delete menu item entry from Database
				businessDomainService.deleteMenuItem(dbMenuItem, businessDBObjet);

				log.debug("MenuItem delted successfully for business: " + businessId + " with name: "
						+ dbMenuItem.getName());

				return new MenuItemUpdateResponse(HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_CODE,
						businessId, dbMenuItem.getId(),
						HighwayHelperConstants.HH_RESTRAUNT_MENU_ADDED_SUCCESSFUL_MESSAGE);

			}

		} catch (HHDomainException e) {
			log.error("Exception occured while onBoardBusiness for business: " + businessId + " with menu id: "
					+ menuId + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

	}

	@GetMapping(path = "/getMenuList/{businessId}")
	public MenuListResonse getMenuList(@PathVariable String businessId) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to get MenuItemList for business: " + businessId);
		MenuItemList menuItemList = new MenuItemList();
		List<MenuItem> menuItems = new ArrayList<>();
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			log.info("logged in User" + authentication.getName());

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null) {
				return new MenuListResonse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, menuItems,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			
			//If the user in request is Restrunt owner he should be able edit only his Business.
			if(!isUserOwnerOfBusiness(authentication, businessDBObjet)) {
				
				return new MenuListResonse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId, null,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}

			menuItems = businessDBObjet.getMenuItems();
			List<Category> categoryList = new ArrayList<>();
			if (!CollectionUtils.isEmpty(menuItems)) {
				Map<String, List<MenuItem>> categorygroup = menuItems.stream()
						.collect(Collectors.groupingBy(MenuItem::getCategory));
				for (var entry : categorygroup.entrySet()) {
					Category category = new Category();
					category.setName(entry.getKey());
					List<SubCategory> subcategoryList = new ArrayList<>();
					Map<String, List<MenuItem>> subCategorygroup = entry.getValue().stream()
							.collect(Collectors.groupingBy(MenuItem::getSubcategory));
					for (var subentry : subCategorygroup.entrySet()) {
						SubCategory subCategory = new SubCategory();
						subCategory.setName(subentry.getKey());
						subCategory.setItemList(subentry.getValue());
						subcategoryList.add(subCategory);
					}
					category.setSubcategories(subcategoryList);
					categoryList.add(category);
				}
			}

			menuItemList.setCategories(categoryList);
			// groupedMenu =
			// menuItems.stream().collect(Collectors.groupingBy(MenuItem::getCategory ,
			// Collectors.groupingBy(MenuItem::getSubcategory)));
			log.debug("get MenuItemList successfully for business: " + businessId);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting MenuItemList for business: " + businessId + "with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
		return new MenuListResonse(HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_SUCCESSFUL_CODE, businessId,
				menuItemList, HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_SUCCESSFUL_MESSAGE);

	}

	@PostMapping(path = "/uploadImages/{itemId}/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> uploadPDFs(@PathVariable String itemId, @PathVariable String id,
			@RequestParam Map<String, MultipartFile> fileMap) throws IOException, HHDomainException {

		List<UploadCertificateResponse> response = new ArrayList<>();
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
				}
			}

		} catch (HHDomainException e) {
			log.error("Exception occured while uploadDocument for id " + id + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.WRAP_ROOT_VALUE, false);
		return ResponseEntity.ok().body(mapper.writeValueAsString(response));
	}

	
	private MenuItem updateFromMenuItemRequest(MenuItem menuItem, MenuItemRequest menuItemRequest) {
		menuItem.setId(menuItemRequest.getId());
		menuItem.setCategory(menuItemRequest.getCategory());
		menuItem.setName(menuItemRequest.getName());
		menuItem.setSubcategory(menuItemRequest.getSubcategory());
		menuItem.setDescription(menuItemRequest.getDescription());
		menuItem.setIngredients(menuItemRequest.getIngredients());
		menuItem.setMenutype(MenuItem.MenuType.valueOf(menuItemRequest.getMenutype()));
		menuItem.setIsAvailable(menuItemRequest.getIsAvailable());
		menuItem.setQuantity(menuItemRequest.getQuantity());
		menuItem.setPrice(menuItemRequest.getPrice());
		menuItem.setItemType(menuItemRequest.getItemType());
		menuItem.setIsHalfPlateEnabled(menuItemRequest.getIsHalfPlateEnabled());
		menuItem.setHalfPlateDescription(menuItemRequest.getHalfPlateDescription());
		menuItem.setHalfPlatePrice(menuItemRequest.getHalfPlatePrice());
		menuItem.setHalfPlateQuantity(menuItemRequest.getHalfPlateQuantity());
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

		if (jwtUtils.isAdminOrSuperUser() || (jwtUtils.isRestrauntOwnerOrRestrauntManager() && userBusinessId.equals(businessDBObject.getId()))) {

			isOwner = Boolean.TRUE;
		}

		return isOwner;
	}

}
