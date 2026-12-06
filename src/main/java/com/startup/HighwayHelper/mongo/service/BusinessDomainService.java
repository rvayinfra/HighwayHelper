package com.startup.HighwayHelper.mongo.service;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import com.mongodb.client.model.geojson.Point;
import com.mongodb.client.model.geojson.Position;
import com.mongodb.client.result.UpdateResult;
import com.startup.HighwayHelper.dto.BusinessDTO;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.Location;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
import com.startup.HighwayHelper.mongo.model.TimeSlot;
import com.startup.HighwayHelper.mongo.model.UserInfo;
import com.startup.HighwayHelper.mongo.template.BusinessTemplate;
import com.startup.HighwayHelper.request.MenuItemRequest;
import com.startup.HighwayHelper.request.OnBoardBusinessRequest;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.MenuSessionUtils;
import com.startup.HighwayHelper.utils.OperatingHoursUtils;
import jakarta.validation.Valid;

@Service
public class BusinessDomainService {

	@Autowired
	BusinessTemplate businessTemplate;

	public BusinessDBObject saveBusiness(OnBoardBusinessRequest signUpRequest, String user) throws HHDomainException {

		try {

			return businessTemplate.save(transformToBusinessDBObject(signUpRequest, user));

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public BusinessDBObject findBusinessbyId(String businessDBObjectId) throws HHDomainException {

		try {

			return businessTemplate.findbyId(businessDBObjectId);

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	public List<String> getDistinctRegions() throws HHDomainException {

		try {

			return businessTemplate.findDistinctRegions();

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public List<BusinessDTO> findBusinessbyTypeAndRegion(String type, String region) throws HHDomainException {

		List<BusinessDTO> businessDTOList = new ArrayList<>();
		try {

			List<BusinessDBObject> businessDBList = businessTemplate.findAllByTypeAndRegion(type, region);

			businessDTOList = transformToBusinessDTOList(businessDBList);

		} catch (HHDomainException e) {

			throw e;
		}
		return businessDTOList;
	}

	public List<BusinessDTO> findBusinessbyCrtieria(String name, String type, String pincode, String district,
			String state, String country, String region) throws HHDomainException {

		try {

			List<BusinessDTO> businessList = new ArrayList<>();
			businessTemplate.findbyCriteria(name, type, pincode, district, state, country, region)
					.forEach((businessDBObj) -> {
						businessList.add(transformToBusinessDTO(businessDBObj));
					});
			return businessList;

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public List<BusinessDTO> findNearByBusinessesByLocation(double longitude, double latitude)
			throws HHDomainException {

		try {

			List<BusinessDTO> businessList = new ArrayList<>();
			businessTemplate.findNearByBusinessesByLocation(longitude, latitude).forEach((businessDBObj) -> {
				businessList.add(transformToBusinessDTO(businessDBObj));
			});
			return businessList;

		} catch (HHDomainException e) {

			throw e;
		}
	}
	
	
	public List<BusinessDTO> findBusinessesWithinShape(List<Location> edges)
			throws HHDomainException {

		try {

			List<BusinessDTO> businessList = new ArrayList<>();
			businessTemplate.findBusinessesWithinShape(edges).forEach((businessDBObj) -> {
				businessList.add(transformToBusinessDTO(businessDBObj));
			});
			return businessList;

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public BusinessDTO findBusinessbyBusinessUser(String businessUserId) throws HHDomainException {

		try {

			BusinessDBObject businessDBObj = businessTemplate.findbyBusinessUser(businessUserId);

			return businessDBObj == null ? null : transformToBusinessDTO(businessDBObj);

		} catch (HHDomainException e) {

			throw e;
		}
	}

	public void addBusinessUser(String businessId, String userId) throws HHDomainException {
		businessTemplate.addBusinessUser(businessId, userId);
	}

	public void removeBusinessUser(String userId) throws HHDomainException {
		businessTemplate.removeBusinessUser(userId);
	}

	public boolean softDeleteBusiness(String businessId, String deletedByUserName) throws HHDomainException {
		return businessTemplate.softDelete(businessId, deletedByUserName).getModifiedCount() > 0;
	}

	public UpdateResult updateBusinessFieldsbyId(String businessDBObjectId, Map<String, Object> updateMap)
			throws HHDomainException {

		try {

			return businessTemplate.updateBusinessFieldsbyId(businessDBObjectId, updateMap);

		} catch (HHDomainException e) {

			throw e;
		}
	}

	private BusinessDBObject transformToBusinessDBObject(OnBoardBusinessRequest onBoardBusinessReq, String userName) {

		BusinessDBObject businessObj = new BusinessDBObject();
		businessObj.setType(onBoardBusinessReq.getType());
		businessObj.setName(onBoardBusinessReq.getName());
		businessObj.setAddress(onBoardBusinessReq.getAddress());
		businessObj.getAddress().setPoint(
				new Point(new Position(Arrays.asList(onBoardBusinessReq.getAddress().getLocation().getLongitude(),
						onBoardBusinessReq.getAddress().getLocation().getLatitude()))));
		businessObj.setRegion(onBoardBusinessReq.getAddress().getState());
		businessObj.setPhoneNo(onBoardBusinessReq.getPhoneNo());
		businessObj.setOwnerInfo(onBoardBusinessReq.getOwnerInfo());
		businessObj.setOperatingHours(onBoardBusinessReq.getOperatingHours());
		businessObj.setTemporarilyClosed(Boolean.FALSE);
		if (!CollectionUtils.isEmpty(onBoardBusinessReq.getSessionTimings())) {
			businessObj.setSessionTimings(onBoardBusinessReq.getSessionTimings());
		}
		businessObj.setCreatedDate(new Date());
		UserInfo createdbyUser = new UserInfo();
		createdbyUser.setName(userName);
		businessObj.setCreatedByUser(createdbyUser);
		businessObj.setApprovalStatus(HighwayHelperConstants.PENDING);
		return businessObj;

	}

	private List<BusinessDTO> transformToBusinessDTOList(List<BusinessDBObject> businessDBObjectList) {
		List<BusinessDTO> businessDTOList = new ArrayList<>();
		if (!CollectionUtils.isEmpty(businessDBObjectList)) {
			businessDTOList = businessDBObjectList.stream().map(busineessObj -> transformToBusinessDTO(busineessObj))
					.collect(Collectors.toList());
		}
		return businessDTOList;
	}

	public BusinessDTO transformToBusinessDTO(BusinessDBObject businessDBObject) {

		BusinessDTO businessDTO = new BusinessDTO();
		businessDTO.setId(businessDBObject.getId());
		businessDTO.setType(businessDBObject.getType());
		businessDTO.setName(businessDBObject.getName());
		businessDTO.setAddress(businessDBObject.getAddress());
		List<Double> position = businessDBObject.getAddress().getPoint().getCoordinates().getValues();
		businessDTO.getAddress().setLocation(new Location(position.get(1),position.get(0)));
		businessDTO.getAddress().setPoint(null);
		businessDTO.setPhoneNo(businessDBObject.getPhoneNo());
		businessDTO.setOwnerInfo(businessDBObject.getOwnerInfo());
		businessDTO.setCreatedDate(businessDBObject.getCreatedDate());
		businessDTO.setUpdatedDate(businessDBObject.getUpdatedDate());
		businessDTO.setApprovalStatus(businessDBObject.getApprovalStatus());
		businessDTO.setCertificates(businessDBObject.getCertificates());
		businessDTO.setApprovalData(businessDBObject.getApprovalData());
		businessDTO.setImages(businessDBObject.getImages());
		businessDTO.setSecondLevelApprovalStatus(businessDBObject.getSecondLevelApprovalStatus());
		businessDTO.setOperatingHours(businessDBObject.getOperatingHours());
		boolean temporarilyClosed = OperatingHoursUtils.isTemporarilyClosedAt(businessDBObject.getTemporarilyClosed(),
				businessDBObject.getReopenAt(), ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE));
		businessDTO.setTemporarilyClosed(temporarilyClosed);
		businessDTO.setReopenAt(temporarilyClosed ? businessDBObject.getReopenAt() : null);
		businessDTO.setIsOpenNow(OperatingHoursUtils.isOpenNow(businessDBObject));
		businessDTO.setSessionTimings(MenuSessionUtils.effectiveTimings(businessDBObject));
		return businessDTO;

	}

	public MenuItem addMenuItem(@Valid MenuItemRequest menuItemRequest, BusinessDBObject businessDBObjet)
			throws HHDomainException {
		MenuItem menuItemObj = transformToMenuItem(menuItemRequest, businessDBObjet.getName());
		try {
			List<MenuItem> dbMenuItem = businessDBObjet.getMenuItems();
			if (CollectionUtils.isEmpty(dbMenuItem)) {
				dbMenuItem = new ArrayList<>();
			}
			if (menuItemObj.getId() == null) {
				// Next number after the highest existing one, so ids stay unique after deletes
				String prefix = businessDBObjet.getId() + "_";
				int next = dbMenuItem.stream().map(MenuItem::getId)
						.filter(id -> id != null && id.startsWith(prefix))
						.map(id -> id.substring(prefix.length()))
						.filter(n -> n.matches("\\d+"))
						.mapToInt(Integer::parseInt).max().orElse(0) + 1;
				menuItemObj.setId(prefix + Math.max(next, dbMenuItem.size() + 1));
			}
			Optional<MenuItem> menuitem = dbMenuItem.stream()
					.filter(item -> (item.getName().equalsIgnoreCase(menuItemObj.getName())
							&& item.getCategory().equalsIgnoreCase(menuItemObj.getCategory())))
					.findFirst();
			if (menuitem.isPresent()) {
				dbMenuItem.remove(menuitem.get());
			}
			dbMenuItem.add(menuItemObj);
			Map<String, Object> updateMap = new HashMap<>();
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.MENUITEMS, dbMenuItem);
			// Saving the new collection to DB

			businessTemplate.updateBusinessFieldsbyId(businessDBObjet.getId(), updateMap);
		} catch (HHDomainException e) {
			throw e;
		}

		return menuItemObj;
	}

	private MenuItem transformToMenuItem(MenuItemRequest menuItemRequest, String bName) {
		MenuItem menuItem = new MenuItem();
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
		// Missing sessions on create means the item is served all day
		List<MealSession> sessions = MenuSessionUtils.normaliseAvailability(menuItemRequest.getSessionAvailability());
		menuItem.setSessionAvailability(sessions != null ? sessions : new ArrayList<>(List.of(MealSession.ALL_DAY)));
		return menuItem;
	}

	public MenuItem updateMenuItem(MenuItem menuItem, BusinessDBObject businessDBObj) throws HHDomainException {
		Map<String, Object> updateMap = new HashMap<>();
		List<MenuItem> dbMenuItems = businessDBObj.getMenuItems();
		Optional<MenuItem> menuitem = dbMenuItems.stream()
				.filter(item -> (item.getId().equals(menuItem.getId())|| (item.getName().equalsIgnoreCase(menuItem.getName())
						&& item.getCategory().equalsIgnoreCase(menuItem.getCategory()))))
				.findFirst();
		if (menuitem.isPresent()) {
			dbMenuItems.remove(menuitem.get());
		}
		dbMenuItems.add(menuItem);
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.MENUITEMS, dbMenuItems);
		// Saving the new collection to DB

		try {
			businessTemplate.updateBusinessFieldsbyId(businessDBObj.getId(), updateMap);
		} catch (HHDomainException e) {
			// TODO Auto-generated catch block
			throw e;
		}
		return menuItem;
	}
	
	public void deleteMenuItem(MenuItem menuItem, BusinessDBObject businessDBObj) throws HHDomainException {
		Map<String, Object> updateMap = new HashMap<>();
		List<MenuItem> dbMenuItems = businessDBObj.getMenuItems();
		// Remove by id (name + category is not unique once items are edited)
		dbMenuItems.removeIf(item -> item.getId() != null && item.getId().equals(menuItem.getId()));
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.MENUITEMS, dbMenuItems);
		// Saving the new collection to DB

		try {
			businessTemplate.updateBusinessFieldsbyId(businessDBObj.getId(), updateMap);
		} catch (HHDomainException e) {
			// TODO Auto-generated catch block
			throw e;
		}
	}
	
	

	public UpdateResult updateApprovalData(Map<String, Object> approvalData, BusinessDBObject businessDBObj)
			throws HHDomainException {
		Map<String, Object> updateMap = new HashMap<>();

		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.APPROVALDATA, approvalData);
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.APPROVEDDATE, new Date());

		try {
			return businessTemplate.updateBusinessFieldsbyId(businessDBObj.getId(), updateMap);
		} catch (HHDomainException e) {
			throw e;

		}
	}

	public String updatefromBusinessRequest(BusinessDBObject businessDBObjet, OnBoardBusinessRequest businessRequest)
			throws HHDomainException {
		Map<String, Object> updateMap = new HashMap<>();
		if (StringUtils.hasText(businessRequest.getName())) {
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.NAME, businessRequest.getName());
		}
		if (StringUtils.hasText(businessRequest.getType())) {
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.TYPE, businessRequest.getType());
		}
		if (StringUtils.hasText(businessRequest.getPhoneNo())) {
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.PHONENO, businessRequest.getPhoneNo());
		}
		if (businessRequest.getOwnerInfo() != null && businessRequest.getOwnerInfo().getName() != null) {
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.OWNERINFO, businessRequest.getOwnerInfo());
		}
		if (businessRequest.getAddress() != null && businessRequest.getAddress().getPoint() != null) {
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.ADDRESS, businessRequest.getAddress());
		}
		try {
			businessTemplate.updateBusinessFieldsbyId(businessDBObjet.getId(), updateMap);
		} catch (HHDomainException e) {
			// TODO Auto-generated catch block
			throw e;
		}
		return businessDBObjet.getId();
	}

	public void updateOperatingHours(BusinessDBObject businessDBObj, List<TimeSlot> operatingHours, String userName)
			throws HHDomainException {
		Map<String, Object> updateMap = new HashMap<>();
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.OPERATINGHOURS, operatingHours);
		addModifiedInfo(updateMap, userName);
		businessTemplate.updateBusinessFieldsbyId(businessDBObj.getId(), updateMap);
	}

	public void updateSessionTimings(BusinessDBObject businessDBObj, List<SessionTiming> sessionTimings,
			String userName) throws HHDomainException {
		Map<String, Object> updateMap = new HashMap<>();
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.SESSIONTIMINGS, sessionTimings);
		addModifiedInfo(updateMap, userName);
		businessTemplate.updateBusinessFieldsbyId(businessDBObj.getId(), updateMap);
	}

	public void updateTemporaryClose(BusinessDBObject businessDBObj, boolean closed, Date reopenAt, String userName)
			throws HHDomainException {
		Map<String, Object> updateMap = new HashMap<>();
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.TEMPORARILYCLOSED, closed);
		// reopenAt only applies while closed
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.REOPENAT, closed ? reopenAt : null);
		addModifiedInfo(updateMap, userName);
		businessTemplate.updateBusinessFieldsbyId(businessDBObj.getId(), updateMap);
	}

	private void addModifiedInfo(Map<String, Object> updateMap, String userName) {
		UserInfo modifiedBy = new UserInfo();
		modifiedBy.setName(userName);
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.MODIFIEDBYUSER, modifiedBy);
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.UPDATEDDATE, new Date());
	}

}
