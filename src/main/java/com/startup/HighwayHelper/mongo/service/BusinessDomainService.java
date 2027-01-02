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
import com.startup.HighwayHelper.mongo.model.Address;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.CategorySetting;
import com.startup.HighwayHelper.response.Category;
import com.startup.HighwayHelper.response.MenuItemList;
import com.startup.HighwayHelper.mongo.model.Location;
import com.startup.HighwayHelper.mongo.model.MealSession;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.SessionTiming;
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
	
	
	/**
	 * Businesses inside the polygon, with isOpenNow, temporarilyClosed and menu
	 * availability worked out at the given time (the customer's time, or now).
	 */
	/** Businesses inside the polygon, as stored (see transformForArrival). */
	public List<BusinessDBObject> findBusinessObjectsWithinShape(List<Location> edges) throws HHDomainException {
		List<BusinessDBObject> list = new ArrayList<>();
		businessTemplate.findBusinessesWithinShape(edges).forEach(list::add);
		return list;
	}

	/** The restaurant's location (the stored point is longitude, latitude). */
	public static Location locationOf(BusinessDBObject business) {
		List<Double> position = business.getAddress().getPoint().getCoordinates().getValues();
		return new Location(position.get(1), position.get(0));
	}

	/**
	 * A restaurant for the customer list, judged for ordering ahead. isOpenNow is worked
	 * out now (someone must be there to accept the order); everything else at the
	 * customer's arrival (now + travelSeconds; now when unknown). It can be ordered from
	 * when it is open now, reached within MAX_ARRIVAL_AHEAD_MINUTES, open on arrival and
	 * serves at least one item then, each for ARRIVAL_SERVE_BUFFER_MINUTES after.
	 */
	public BusinessDTO transformForArrival(BusinessDBObject business, ZonedDateTime now, Long travelSeconds) {
		BusinessDTO dto = transformToBusinessDTO(business, now);
		long seconds = travelSeconds == null ? 0 : Math.max(0, travelSeconds);
		ZonedDateTime arrival = now.plusSeconds(seconds);
		int buffer = HighwayHelperConstants.ARRIVAL_SERVE_BUFFER_MINUTES;
		boolean openOnArrival = MenuSessionUtils.isOpenOnArrival(business, arrival, buffer);
		if (travelSeconds != null) {
			dto.setEstimatedArrivalTime(Date.from(arrival.toInstant()));
			dto.setTravelMinutes((seconds + 59) / 60);
		}
		dto.setIsOpenAtArrival(openOnArrival);
		dto.setOrderBy(orderBy(business, arrival, seconds));
		dto.setServableOnArrival(Boolean.TRUE.equals(dto.getIsOpenNow())
				&& seconds <= HighwayHelperConstants.MAX_ARRIVAL_AHEAD_MINUTES * 60L
				&& MenuSessionUtils.canServeOnArrival(business, arrival, buffer));
		return dto;
	}

	/** Latest time to order so the customer arrives at least the buffer before closing; null if closed on arrival. */
	public static Date orderBy(BusinessDBObject business, ZonedDateTime arrival, long travelSeconds) {
		ZonedDateTime closes = MenuSessionUtils.openUntil(business, arrival);
		return closes == null ? null
				: Date.from(closes.minusMinutes(HighwayHelperConstants.ARRIVAL_SERVE_BUFFER_MINUTES)
						.minusSeconds(travelSeconds).truncatedTo(java.time.temporal.ChronoUnit.MINUTES).toInstant());
	}

	public List<BusinessDTO> findBusinessesWithinShape(List<Location> edges, ZonedDateTime time)
			throws HHDomainException {

		try {

			List<BusinessDTO> businessList = new ArrayList<>();
			businessTemplate.findBusinessesWithinShape(edges).forEach((businessDBObj) -> {
				businessList.add(transformToBusinessDTO(businessDBObj, time));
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

	/** Only the item's isAvailable flag; false when the item or business was not found. */
	public boolean updateMenuItemAvailability(String businessId, String menuItemId, boolean isAvailable)
			throws HHDomainException {
		return businessTemplate.updateMenuItemAvailability(businessId, menuItemId, isAvailable).getMatchedCount() > 0;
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
		businessObj.setTemporarilyClosed(Boolean.FALSE);
		// The controller has already checked and completed the sessions (all fixed ones included)
		if (!CollectionUtils.isEmpty(onBoardBusinessReq.getSessionTimings())) {
			businessObj.setSessionTimings(onBoardBusinessReq.getSessionTimings());
		}
		if (!CollectionUtils.isEmpty(onBoardBusinessReq.getWeeklyOff())) {
			businessObj.setWeeklyOff(onBoardBusinessReq.getWeeklyOff());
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
		return transformToBusinessDTO(businessDBObject, ZonedDateTime.now(OperatingHoursUtils.BUSINESS_ZONE));
	}

	/** isOpenNow, temporarilyClosed and menu availability are worked out at the given time. */
	public BusinessDTO transformToBusinessDTO(BusinessDBObject businessDBObject, ZonedDateTime time) {

		BusinessDTO businessDTO = new BusinessDTO();
		businessDTO.setId(businessDBObject.getId());
		businessDTO.setType(businessDBObject.getType());
		businessDTO.setName(businessDBObject.getName());
		// Copy the address: the DTO replaces the point with location, the DB object must keep its point
		Address source = businessDBObject.getAddress();
		Address address = new Address();
		address.setLine1(source.getLine1());
		address.setLine2(source.getLine2());
		address.setLandmark(source.getLandmark());
		address.setPincode(source.getPincode());
		address.setDistrict(source.getDistrict());
		address.setState(source.getState());
		address.setCountry(source.getCountry());
		List<Double> position = source.getPoint().getCoordinates().getValues();
		address.setLocation(new Location(position.get(1), position.get(0)));
		businessDTO.setAddress(address);
		businessDTO.setPhoneNo(businessDBObject.getPhoneNo());
		businessDTO.setOwnerInfo(businessDBObject.getOwnerInfo());
		businessDTO.setCreatedDate(businessDBObject.getCreatedDate());
		businessDTO.setUpdatedDate(businessDBObject.getUpdatedDate());
		businessDTO.setApprovalStatus(businessDBObject.getApprovalStatus());
		businessDTO.setCertificates(businessDBObject.getCertificates());
		businessDTO.setApprovalData(businessDBObject.getApprovalData());
		businessDTO.setImages(businessDBObject.getImages());
		businessDTO.setRating(businessDBObject.getRating());
		businessDTO.setSecondLevelApprovalStatus(businessDBObject.getSecondLevelApprovalStatus());
		boolean temporarilyClosed = OperatingHoursUtils.isTemporarilyClosedAt(businessDBObject.getTemporarilyClosed(),
				businessDBObject.getReopenAt(), time);
		businessDTO.setTemporarilyClosed(temporarilyClosed);
		businessDTO.setReopenAt(temporarilyClosed ? businessDBObject.getReopenAt() : null);
		businessDTO.setIsOpenNow(OperatingHoursUtils.isOpenAt(businessDBObject, time));
		businessDTO.setSessionTimings(MenuSessionUtils.effectiveTimings(businessDBObject));
		businessDTO.setWeeklyOff(MenuSessionUtils.weeklyOff(businessDBObject));
		businessDTO.setHasAvailableMenuItems(hasAvailableMenuItems(businessDBObject, time));
		return businessDTO;

	}

	/** True if a customer could order at least one item at the time (same rule as the customer menu). */
	private boolean hasAvailableMenuItems(BusinessDBObject business, ZonedDateTime time) {
		return !CollectionUtils.isEmpty(business.getMenuItems()) && business.getMenuItems().stream()
				.anyMatch(item -> MenuSessionUtils.isItemAvailableAt(business, item, time));
	}

	/**
	 * Menu for the restaurant app: every item, grouped by category, with each
	 * category's settings (enabled, override hours) so they can be edited.
	 */
	public MenuItemList buildRestaurantMenu(BusinessDBObject business, ZonedDateTime time) {
		MenuItemList menu = menuHeader(business, time);
		menu.setCategories(groupByCategory(business, business.getMenuItems(), true));
		return menu;
	}

	/**
	 * Menu for the customer app: only items a customer can order at the time (restaurant
	 * open, item available, category enabled, inside the category's or item's hours).
	 * Empty categories are left out.
	 */
	public MenuItemList buildCustomerMenu(BusinessDBObject business, ZonedDateTime time) {
		MenuItemList menu = menuHeader(business, time);
		List<MenuItem> items = !menu.getIsOpenNow() || CollectionUtils.isEmpty(business.getMenuItems())
				? List.of()
				: business.getMenuItems().stream()
						.filter(item -> MenuSessionUtils.isItemAvailableAt(business, item, time)).toList();
		menu.setCategories(groupByCategory(business, items, false));
		return menu;
	}

	/**
	 * Customer menu for ordering ahead: the header (isOpenNow, activeSessions,
	 * nextSession) is worked out now; the items listed are the ones served when the
	 * customer arrives (now + travelSeconds) and for the buffer after. Empty when the
	 * restaurant is closed now, closed on arrival, or reached later than the limit.
	 */
	public MenuItemList buildCustomerMenuForArrival(BusinessDBObject business, ZonedDateTime now, long travelSeconds) {
		MenuItemList menu = menuHeader(business, now);
		ZonedDateTime arrival = now.plusSeconds(Math.max(0, travelSeconds));
		int buffer = HighwayHelperConstants.ARRIVAL_SERVE_BUFFER_MINUTES;
		boolean openOnArrival = MenuSessionUtils.isOpenOnArrival(business, arrival, buffer);
		menu.setEstimatedArrivalTime(Date.from(arrival.toInstant()));
		menu.setTravelMinutes((Math.max(0, travelSeconds) + 59) / 60);
		menu.setIsOpenAtArrival(openOnArrival);
		menu.setSessionsAtArrival(MenuSessionUtils.activeSessions(business, arrival));
		menu.setOrderBy(orderBy(business, arrival, travelSeconds));
		boolean canOrder = menu.getIsOpenNow() && openOnArrival
				&& travelSeconds <= HighwayHelperConstants.MAX_ARRIVAL_AHEAD_MINUTES * 60L;
		List<MenuItem> items = !canOrder || CollectionUtils.isEmpty(business.getMenuItems()) ? List.of()
				: business.getMenuItems().stream()
						.filter(item -> MenuSessionUtils.isItemServableOnArrival(business, item, arrival, buffer))
						.toList();
		menu.setCategories(groupByCategory(business, items, false));
		return menu;
	}

	private MenuItemList menuHeader(BusinessDBObject business, ZonedDateTime time) {
		MenuItemList menu = new MenuItemList();
		menu.setIsOpenNow(OperatingHoursUtils.isOpenAt(business, time));
		menu.setActiveSessions(MenuSessionUtils.activeSessions(business, time));
		menu.setNextSession(MenuSessionUtils.nextSession(business, time));
		ZonedDateTime nextStart = MenuSessionUtils.nextSessionStart(business, time);
		menu.setNextSessionStartsAt(nextStart == null ? null : Date.from(nextStart.toInstant()));
		menu.setSessionTimings(MenuSessionUtils.effectiveTimings(business));
		menu.setWeeklyOff(MenuSessionUtils.weeklyOff(business));
		return menu;
	}

	private List<Category> groupByCategory(BusinessDBObject business, List<MenuItem> items, boolean restaurantView) {
		List<Category> categories = new ArrayList<>();
		if (CollectionUtils.isEmpty(items)) {
			return categories;
		}
		// Keeps the order in which categories first appear in the menu
		Map<String, List<MenuItem>> grouped = items.stream()
				.collect(Collectors.groupingBy(MenuItem::getCategory, java.util.LinkedHashMap::new, Collectors.toList()));
		for (var entry : grouped.entrySet()) {
			Category category = new Category();
			category.setName(entry.getKey());
			category.setItemList(entry.getValue());
			CategorySetting setting = MenuSessionUtils.categorySetting(business, entry.getKey());
			if (setting != null && !CollectionUtils.isEmpty(setting.getAvailableHours())) {
				category.setAvailableHours(setting.getAvailableHours());
			}
			if (restaurantView) {
				category.setEnabled(setting == null || !Boolean.FALSE.equals(setting.getEnabled()));
			}
			categories.add(category);
		}
		return categories;
	}

	/** True if any menu item of the business is in the category (case ignored). */
	public boolean hasCategory(BusinessDBObject business, String category) {
		return business.getMenuItems() != null && business.getMenuItems().stream()
				.anyMatch(item -> item.getCategory() != null && item.getCategory().equalsIgnoreCase(category));
	}

	/** Replaces the settings of one category (matched ignoring case). */
	public void updateCategorySetting(BusinessDBObject business, CategorySetting setting, String userName)
			throws HHDomainException {
		List<CategorySetting> settings = business.getCategorySettings() == null ? new ArrayList<>()
				: new ArrayList<>(business.getCategorySettings());
		settings.removeIf(s -> s == null || s.getName() == null || s.getName().equalsIgnoreCase(setting.getName()));
		// A category with default settings needs no entry
		boolean isDefault = !Boolean.FALSE.equals(setting.getEnabled())
				&& CollectionUtils.isEmpty(setting.getAvailableHours());
		if (!isDefault) {
			settings.add(setting);
		}
		Map<String, Object> updateMap = new HashMap<>();
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.CATEGORYSETTINGS, settings);
		addModifiedInfo(updateMap, userName);
		businessTemplate.updateBusinessFieldsbyId(business.getId(), updateMap);
	}

	public MenuItem addMenuItem(@Valid MenuItemRequest menuItemRequest, BusinessDBObject businessDBObjet)
			throws HHDomainException {
		MenuItem menuItemObj = transformToMenuItem(menuItemRequest, businessDBObjet.getName());
		try {
			List<MenuItem> dbMenuItem = businessDBObjet.getMenuItems();
			if (dbMenuItem == null) {
				// Keep the new list on the business, so the next item of addMenuItemList
				// adds to it instead of starting again (only the last item was saved)
				dbMenuItem = new ArrayList<>();
				businessDBObjet.setMenuItems(dbMenuItem);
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
		List<String> sessions = MenuSessionUtils.normaliseAvailability(menuItemRequest.getSessionAvailability());
		menuItem.setSessionAvailability(sessions != null ? sessions : new ArrayList<>(List.of(MealSession.ALL_DAY.name())));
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
		if (businessRequest.getAddress() != null) {
			// Clients send location (lat/long), never the GeoJSON point, so merge the given
			// fields into the stored address and rebuild the point from the location
			Address merged = mergeAddress(businessDBObjet.getAddress(), businessRequest.getAddress());
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.ADDRESS, merged);
			if (StringUtils.hasText(merged.getState())) {
				updateMap.put(BusinessDBObject.BusinessDBObjectPaths.REGION, merged.getState());
			}
		}
		if (updateMap.isEmpty()) {
			return businessDBObjet.getId();
		}
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.UPDATEDDATE, new Date());
		try {
			businessTemplate.updateBusinessFieldsbyId(businessDBObjet.getId(), updateMap);
		} catch (HHDomainException e) {
			// TODO Auto-generated catch block
			throw e;
		}
		return businessDBObjet.getId();
	}

	/** Copies the non-blank fields of the update onto the stored address. */
	private Address mergeAddress(Address current, Address update) {
		Address merged = current == null ? new Address() : current;
		if (StringUtils.hasText(update.getLine1())) {
			merged.setLine1(update.getLine1());
		}
		if (update.getLine2() != null) {
			merged.setLine2(update.getLine2());
		}
		if (update.getLandmark() != null) {
			merged.setLandmark(update.getLandmark());
		}
		if (StringUtils.hasText(update.getPincode())) {
			merged.setPincode(update.getPincode());
		}
		if (StringUtils.hasText(update.getDistrict())) {
			merged.setDistrict(update.getDistrict());
		}
		if (StringUtils.hasText(update.getState())) {
			merged.setState(update.getState());
		}
		if (StringUtils.hasText(update.getCountry())) {
			merged.setCountry(update.getCountry());
		}
		Location location = update.getLocation();
		if (location != null && (location.getLatitude() != 0 || location.getLongitude() != 0)) {
			merged.setPoint(new Point(
					new Position(Arrays.asList(location.getLongitude(), location.getLatitude()))));
		} else if (update.getPoint() != null) {
			merged.setPoint(update.getPoint());
		}
		// location is transient; the point is what gets stored
		merged.setLocation(null);
		return merged;
	}

	/** Saves Menu Timings; weeklyOff null keeps the current days. */
	public void updateSessionTimings(BusinessDBObject businessDBObj, List<SessionTiming> sessionTimings,
			List<java.time.DayOfWeek> weeklyOff, String userName) throws HHDomainException {
		Map<String, Object> updateMap = new HashMap<>();
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.SESSIONTIMINGS, sessionTimings);
		if (weeklyOff != null) {
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.WEEKLYOFF, weeklyOff);
		}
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
