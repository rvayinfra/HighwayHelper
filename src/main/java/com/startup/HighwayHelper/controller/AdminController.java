package com.startup.HighwayHelper.controller;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.amazonaws.util.IOUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.mongodb.client.result.UpdateResult;
import com.startup.HighwayHelper.dto.BusinessDTO;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.HHInternalException;
import com.startup.HighwayHelper.exception.UserSignUpException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.Certificate;
import com.startup.HighwayHelper.mongo.model.Document;
import com.startup.HighwayHelper.mongo.model.MenuItem;
import com.startup.HighwayHelper.mongo.model.UserDBObject;
import com.startup.HighwayHelper.mongo.model.UserInfo;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.mongo.service.OrderDomainService;
import com.startup.HighwayHelper.mongo.service.UserDomainService;
import com.startup.HighwayHelper.request.ApprovalRequest;
import com.startup.HighwayHelper.request.OnBoardBusinessRequest;
import com.startup.HighwayHelper.request.UserSignUpRequest;
import com.startup.HighwayHelper.response.ApprovalCheckResponse;
import com.startup.HighwayHelper.response.BusinessListResponse;
import com.startup.HighwayHelper.response.BusinessResponse;
import com.startup.HighwayHelper.response.BusinessUserListResponse;
import com.startup.HighwayHelper.response.OnBoardBusinessResponse;
import com.startup.HighwayHelper.response.Response;
import com.startup.HighwayHelper.response.UploadCertificateListResponse;
import com.startup.HighwayHelper.response.UploadCertificateResponse;
import com.startup.HighwayHelper.response.UserSignUpResponse;
import com.startup.HighwayHelper.s3bucket.AwsS3Utils;
import com.startup.HighwayHelper.utils.BusinessTypes;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import com.startup.HighwayHelper.utils.JWTUtils;
import com.startup.HighwayHelper.utils.MasterDataConstants;
import com.startup.HighwayHelper.utils.CertificateRules;
import com.startup.HighwayHelper.utils.MenuItemRules;
import com.startup.HighwayHelper.utils.MenuSessionUtils;
import com.startup.HighwayHelper.utils.Roles;
import com.startup.HighwayHelper.utils.ServiceHelperUtils;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

/***
 * Responsible to onboard business etc..
 *
 */
@RestController
@Slf4j
@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER','SCOPE_RESTAURANT_MANAGER','SCOPE_RESTAURANT_OWNER')")
public class AdminController {

	@Autowired
	BusinessDomainService businessDomainService;

	@Autowired
	private UserDomainService userDomainService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	AwsS3Utils awsS3Utils;
	
	@Autowired
	ServiceHelperUtils serviceHelper;

	@Autowired
	OrderDomainService orderDomainService;

	@Autowired
	JWTUtils jwtUtils;

	@GetMapping(path = "/getCertificatesNames")
	public List<String> getCertificatesNames() {

		return HighwayHelperConstants.FILES_REQUIRED_BY_BUSINESS;
	}

	@PostMapping(path = "/onBoardBusiness", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public OnBoardBusinessResponse onboardBusiness(@RequestBody @Valid OnBoardBusinessRequest onBoardBusinessRequest)
			throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request for Business onboard with name: " + onBoardBusinessRequest.getName());
		BusinessDBObject businessDBObjet = null;
		// Sessions are optional at onboarding: the defaults apply, and any sent are merged
		// into them (fixed sessions not sent keep their default times)
		String sessionError = MenuSessionUtils.validateWeeklyOff(onBoardBusinessRequest.getWeeklyOff());
		if (sessionError == null && !CollectionUtils.isEmpty(onBoardBusinessRequest.getSessionTimings())) {
			MenuSessionUtils.TimingsCheck check = MenuSessionUtils.checkTimings(
					onBoardBusinessRequest.getSessionTimings(), HighwayHelperConstants.DEFAULT_SESSION_TIMINGS);
			sessionError = check.error();
			if (sessionError == null) {
				onBoardBusinessRequest.setSessionTimings(check.timings());
			}
		}
		if (sessionError != null) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_SESSION_TIMINGS_CODE, null,
					sessionError);
		}
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + authentication.getName());

			businessDBObjet = businessDomainService.saveBusiness(onBoardBusinessRequest, user);

			log.debug("Restraunt saved successfully, Name :" + onBoardBusinessRequest);

		} catch (HHDomainException e) {
			log.error("Exception occured while onBoardBusiness for " + onBoardBusinessRequest.getName()
			+ "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
		return new OnBoardBusinessResponse(HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_SUCCESSFUL_CODE,
				businessDBObjet.getId(), HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_SUCCESSFUL_MESSAGE);

	}

	@PutMapping(path = "/updateBusiness", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public OnBoardBusinessResponse updateBusiness(@RequestBody @Valid OnBoardBusinessRequest onBoardBusinessRequest)
			throws UserSignUpException, HHDomainException {
		String businessId = onBoardBusinessRequest.getId();
		log.debug("Received a valid request for Business update with id: " + businessId);
		BusinessDBObject businessDBObjet = null;
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + user);
			if (businessId == null) {
				return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
						HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
			}

			businessDBObjet = businessDomainService.findBusinessbyId(businessId);
			if (businessDBObjet == null) {
				return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
						HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
			}
			businessDomainService.updatefromBusinessRequest(businessDBObjet, onBoardBusinessRequest);

			log.debug("Restraunt updated successfully, id :" + businessId);

		} catch (HHDomainException e) {
			log.error("Exception occured while onBoardBusiness for " + onBoardBusinessRequest.getName()
			+ "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
		return new OnBoardBusinessResponse(HighwayHelperConstants.HH_RESTRAUNT_UPDATE_SUCCESSFUL_CODE,
				businessDBObjet.getId(), HighwayHelperConstants.HH_RESTRAUNT_UPDATE_SUCCESSFUL_MESSAGE);

	}

	/***
	 * Soft deletes a restaurant (hidden everywhere, data and order history kept) and
	 * deletes its owner/manager accounts. Refused while paid orders are in progress.
	 */
	@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER')")
	@DeleteMapping(path = "/deleteBusiness/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public OnBoardBusinessResponse deleteBusiness(@PathVariable String businessId) throws HHDomainException {

		String user = SecurityContextHolder.getContext().getAuthentication().getName();
		log.info("Received a request to delete business: " + businessId + " by " + user);

		BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);
		if (businessDBObjet == null) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
					HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
		}

		long activeOrders = orderDomainService.countActiveOrdersByBusinessId(businessId);
		if (activeOrders > 0) {
			return new OnBoardBusinessResponse(HighwayHelperConstants.HH_BUSINESS_HAS_ACTIVE_ORDERS_CODE, businessId,
					HighwayHelperConstants.HH_BUSINESS_HAS_ACTIVE_ORDERS_MESSAGE + " Active orders: " + activeOrders);
		}

		// Business first: once hidden, its users can no longer act on it even if user deletion fails
		businessDomainService.softDeleteBusiness(businessId, user);
		long deletedUsers = userDomainService.deleteRestaurantUsersOfBusiness(businessId,
				businessDBObjet.getBusinessUsers());

		log.info("Business " + businessId + " soft deleted by " + user + ", restaurant users deleted: " + deletedUsers);
		return new OnBoardBusinessResponse(HighwayHelperConstants.HH_BUSINESS_DELETED_CODE, businessId,
				HighwayHelperConstants.HH_BUSINESS_DELETED_MESSAGE + " Users deleted: " + deletedUsers);
	}

	/***
	 * Deletes a restaurant owner/manager account and removes it from the business.
	 * Admins can delete any restaurant user; a restaurant owner can delete other users
	 * of their own restaurant (not themselves).
	 */
	@PreAuthorize("hasAnyAuthority('SCOPE_ADMIN','SCOPE_SUPERUSER','SCOPE_RESTAURANT_OWNER')")
	@DeleteMapping(path = "/deleteBusinessUser/{userId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public UserSignUpResponse deleteBusinessUser(@PathVariable String userId) throws HHDomainException {

		String requester = SecurityContextHolder.getContext().getAuthentication().getName();
		log.info("Received a request to delete business user: " + userId + " by " + requester);

		UserDBObject target;
		try {
			target = userDomainService.findUserById(userId);
		} catch (HHDomainException e) {
			return new UserSignUpResponse(HighwayHelperConstants.USERNAME_NOT_FOUND_CODE,
					HighwayHelperConstants.USERNAME_NOT_FOUND_MESSAGE);
		}

		List<String> targetRoles = target.getRoles() == null ? List.of() : target.getRoles();
		boolean isRestaurantUser = targetRoles.contains(Roles.RESTAURANT_OWNER.name())
				|| targetRoles.contains(Roles.RESTAURANT_MANAGER.name());
		boolean isPrivileged = targetRoles.contains(Roles.ADMIN.name()) || targetRoles.contains(Roles.SUPERUSER.name());
		if (!isRestaurantUser || isPrivileged) {
			// Admins and super users are not managed through this API
			return new UserSignUpResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
					"Only restaurant owner/manager accounts can be deleted with this API");
		}

		if (!jwtUtils.isAdminOrSuperUser()) {
			// Restaurant owner: only other users of their own restaurant
			UserDBObject owner = userDomainService.findByUserName(requester);
			if (owner.getId().equals(target.getId())) {
				return new UserSignUpResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE,
						"You cannot delete your own account");
			}
			if (owner.getBusinessId() == null || !owner.getBusinessId().equals(target.getBusinessId())) {
				return new UserSignUpResponse(HighwayHelperConstants.HH_NO_ENOUGH_AUTHENTICATION_ERROR_CODE,
						HighwayHelperConstants.HH_NO_ENOUGH_AUTHENTICATION_ERROR_MESSAGE);
			}
		}

		businessDomainService.removeBusinessUser(target.getId());
		userDomainService.deleteUserById(target.getId());

		log.info("Business user " + userId + " deleted by " + requester);
		return new UserSignUpResponse(HighwayHelperConstants.HH_BUSINESS_USER_DELETED_CODE,
				HighwayHelperConstants.HH_BUSINESS_USER_DELETED_MESSAGE);
	}

	@PostMapping(path = "/addBusinessUser", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public UserSignUpResponse addBusinessUser(@RequestBody @Valid UserSignUpRequest userSignUpRequest)
			throws UserSignUpException, HHDomainException {

		log.debug("Received a request for addBusinessUser Signup with name: " + userSignUpRequest.getUserName());

		try {

			// Update the password to encrypted the password
			userSignUpRequest.setPassword(passwordEncoder.encode(userSignUpRequest.getPassword()));
			String reason = validateUserRequest(userSignUpRequest);
			if (reason != null) {
				throw new UserSignUpException(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, reason);
			}

			// The business is checked before the user is saved, so no unlinked users are created
			String businessId = userSignUpRequest.getBusinessId();
			if (StringUtils.hasText(businessId)) {
				BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);
				if (businessDBObjet == null) {
					throw new UserSignUpException(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE,
							HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
				}
				// Linking depends on businessId only; normalise the free-text business type
				userSignUpRequest.setBusinessType(BusinessTypes.RESTURANT.name());
			}

			UserDBObject userDBObject = userDomainService.saveUser(userSignUpRequest);
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			log.info("logged in User" + authentication.getName());
			if (StringUtils.hasText(businessId)) {
				log.info("Attaching business user: " + userSignUpRequest.getUserName() + " to business " + businessId);
				businessDomainService.addBusinessUser(businessId, userDBObject.getId());
			}

			log.info("Business User saved successfully, User :" + userSignUpRequest);

		} catch (HHDomainException e) {

			if (e.getCode().equals(HighwayHelperConstants.USERNAME_ALREADY_EXISTS_CODE)) {
				throw new UserSignUpException(e.getCode(), e.getMessage());
			} else {
				throw new HHDomainException(e.getCode(), e.getMessage());
			}

		}
		return new UserSignUpResponse(HighwayHelperConstants.HH_USER_SIGNUP_SUCCESSFUL_CODE,
				HighwayHelperConstants.HH_USER_SIGNUP_SUCCESSFUL_MESSAGE);

	}

	private String validateUserRequest(@Valid UserSignUpRequest userSignUpRequest) {
		List<String> roleList = getRoles();

		List<String> roles = userSignUpRequest.getRoles();
		if (roles != null && !roles.isEmpty() && !roles.stream().allMatch(roleList::contains)) {
			return "Invalid Roles";
		}
		boolean isRestaurantRole = roles != null && (roles.contains(Roles.RESTAURANT_OWNER.name())
				|| roles.contains(Roles.RESTAURANT_MANAGER.name()));
		boolean isRestaurantType = userSignUpRequest.getBusinessType() != null
				&& userSignUpRequest.getBusinessType().toUpperCase().startsWith("RES");
		// Restaurant owners/managers must always be attached to a restaurant
		if ((isRestaurantRole || isRestaurantType) && !StringUtils.hasText(userSignUpRequest.getBusinessId())) {
			return "RestaurantId Not Provided";
		}

		return null;
	}

	@PostMapping(path = "/approvalCheck/{businessId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public ApprovalCheckResponse getApprovalData(@PathVariable String businessId,
			@RequestBody @Valid ApprovalRequest approvalRequest) throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to updateMenuItem for business: " + businessId);
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + user);
			if (businessId == null) {
				return new ApprovalCheckResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
						HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
			}

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null || approvalRequest == null || approvalRequest.getApprovalData().isEmpty()) {
				return new ApprovalCheckResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, businessId,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE);
			}
			businessDomainService.updateApprovalData(approvalRequest.getApprovalData(), businessDBObjet);
		} catch (HHDomainException e) {
			log.error("Exception occured while getting MenuItemList for business: " + businessId + "with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
		return new ApprovalCheckResponse(HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_SUCCESSFUL_CODE, businessId,
				HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_APPROVALCHECK_RESPONSE_MESSAGE);
	}

	@PostMapping(path = "/approveBusinessOnboard/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public OnBoardBusinessResponse approveBusinessOnboard(@PathVariable String businessId) throws HHDomainException {

		log.debug("Received a valid request for approve Business onboard for id : " + businessId);
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + authentication.getName());

			// Check whether the business is eligible to be approve
			String ineligibilityReason = getBusinessIneligibilityReason(businessId);
			if (ineligibilityReason == null) {

				Map<String, Object> updateMap = new HashMap<>();
				updateMap.put(BusinessDBObject.BusinessDBObjectPaths.APPROVALSTATUS, HighwayHelperConstants.APPROVED);
				UserInfo userinfo = new UserInfo();
				userinfo.setEmailId(user);
				updateMap.put(BusinessDBObject.BusinessDBObjectPaths.APPROVEDBY, userinfo);
				updateMap.put(BusinessDBObject.BusinessDBObjectPaths.APPROVEDDATE, new Date());
				// Re-approved after a rejection: the second level has to be done again
				BusinessDBObject current = businessDomainService.findBusinessbyId(businessId);
				if (current != null
						&& HighwayHelperConstants.REJECTED.equalsIgnoreCase(current.getSecondLevelApprovalStatus())) {
					updateMap.put(BusinessDBObject.BusinessDBObjectPaths.SECONDLEVELAPPROVALSTATUS, null);
				}
				// Saving the new collection to DB

				UpdateResult result = businessDomainService.updateBusinessFieldsbyId(businessId, updateMap);

				if (result.getMatchedCount() == 0) {

					// Invalid Business id
					return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
							HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
				} else if (result.getModifiedCount() == 1) {
					log.debug("Restraunt approved successfully, Id :" + businessId);
					return new OnBoardBusinessResponse(HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_APPROVED_CODE,
							businessId, HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_APPROVED_MESSAGE);
				} else {
					return new OnBoardBusinessResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, businessId,
							HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
				}
			} else {
				return new OnBoardBusinessResponse(HighwayHelperConstants.HH_BUSINESS_INELIGBLE_FOR_APPROVAL_CODE,
						businessId, ineligibilityReason);
			}

		} catch (HHDomainException e) {
			log.error("Exception occured while approving onBoardBusiness for " + businessId + "with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
	}

	@PostMapping(path = "/rejectBusinessOnboard/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public OnBoardBusinessResponse rejectBusinessOnboard(@PathVariable String businessId) throws HHDomainException {

		log.debug("Received a valid request for reject Business onboard for id : " + businessId);
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + authentication.getName());

			if (businessDomainService.findBusinessbyId(businessId) == null) {
				return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
						HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
			}

			Map<String, Object> updateMap = new HashMap<>();
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.APPROVALSTATUS, HighwayHelperConstants.REJECTED);
			UserInfo userinfo = new UserInfo();
			userinfo.setEmailId(user);
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.APPROVEDBY, userinfo);
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.APPROVEDDATE, new Date());
			// A rejected business can't stay second-level approved: reject both levels together
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.SECONDLEVELAPPROVALSTATUS, HighwayHelperConstants.REJECTED);
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.SECONDLEVELAPPROVEDBY, null);
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.SECONDLEVELAPPROVEDDATE, null);
			// Saving the new collection to DB

			UpdateResult result = businessDomainService.updateBusinessFieldsbyId(businessId, updateMap);

			if (result.getMatchedCount() == 0) {

				// Invalid Business id
				return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
						HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
			} else if (result.getModifiedCount() == 1) {
				log.debug("Restraunt rejected successfully, Id :" + businessId);
				return new OnBoardBusinessResponse(HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_REJECTED_CODE,
						businessId, HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_REJECTED_MESSAGE);
			} else {
				return new OnBoardBusinessResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, businessId,
						HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
			}
		} catch (HHDomainException e) {
			log.error("Exception occured while approving onBoardBusiness for " + businessId + "with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
	}

	@PostMapping(path = "/secondLevelCheck/{businessId}", produces = MediaType.APPLICATION_JSON_VALUE)
	public OnBoardBusinessResponse secondLevelCheck(@PathVariable String businessId) throws HHDomainException {

		log.debug("Received a valid request for approve Business onboard for id : " + businessId);
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + authentication.getName());

			// Check whether the business is eligible to be approve
			if (isBusinessEligibleForSecondLevelApproval(businessId)) {

				Map<String, Object> updateMap = new HashMap<>();
				updateMap.put(BusinessDBObject.BusinessDBObjectPaths.SECONDLEVELAPPROVALSTATUS,
						HighwayHelperConstants.APPROVED);
				UserInfo userinfo = new UserInfo();
				userinfo.setEmailId(user);
				updateMap.put(BusinessDBObject.BusinessDBObjectPaths.SECONDLEVELAPPROVEDBY, userinfo);
				updateMap.put(BusinessDBObject.BusinessDBObjectPaths.SECONDLEVELAPPROVEDDATE, new Date());
				// Saving the new collection to DB

				UpdateResult result = businessDomainService.updateBusinessFieldsbyId(businessId, updateMap);

				if (result.getMatchedCount() == 0) {

					// Invalid Business id
					return new OnBoardBusinessResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, businessId,
							HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE);
				} else if (result.getModifiedCount() == 1) {
					log.debug("Restraunt SecondLevel check completed successfully, Id :" + businessId);
					return new OnBoardBusinessResponse(
							HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_SECOND_LEVEL_APPROVED_CODE, businessId,
							HighwayHelperConstants.HH_RESTRAUNT_ONBOARD_SECOND_LEVEL_APPROVED_MESSAGE);
				} else {
					return new OnBoardBusinessResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, businessId,
							HighwayHelperConstants.INTERNAL_ERROR_MESSAGE);
				}
			} else {
				return new OnBoardBusinessResponse(
						HighwayHelperConstants.HH_BUSINESS_INELIGBLE_FOR_SECONDLEVELAPPROVAL_CODE, businessId,
						secondLevelRefusalMessage(businessId));
			}

		} catch (HHDomainException e) {
			log.error("Exception occured while approving onBoardBusiness for " + businessId + "with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
	}

	@PostMapping(path = "/uploadCertificates/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
	public UploadCertificateListResponse uploadPDFs(@PathVariable String id,
			@RequestParam Map<String, MultipartFile> fileMap) throws IOException, HHDomainException {
		List<UploadCertificateResponse> response = new ArrayList<>();
		try {

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(id);

			if (businessDBObjet == null) {
				return new UploadCertificateListResponse(HighwayHelperConstants.HH_INVALID_BUSINESS_ID_CODE, null);
			}

			List<Certificate> dbCertificateList = businessDBObjet.getCertificates() == null ? new ArrayList<>()
					: businessDBObjet.getCertificates();

			String filePath = HighwayHelperConstants.BUSINESS_CERTIFCATES_FILEPATH_PATTERN.formatted(id);

			// Updating an existing document or pushing a new document which is not present
			// in our records
			// Update the document if it exists or else create a new entry
			fileMap.entrySet().stream().forEach((entry) -> {

				Certificate matchedCertifcate = getCertificateObject(entry.getKey(), dbCertificateList);

				if (matchedCertifcate != null) {

					// Existing file update so passing same file name which updates the file
					try {
						awsS3Utils.uploadToS3Bucket(filePath.concat(matchedCertifcate.getFileName()),
								entry.getValue().getInputStream());
						response.add(new UploadCertificateResponse(entry.getKey(),
								HighwayHelperConstants.HH_FILE_UPLOADED_SUCCESSFULLY));
					} catch (IOException e) {
						log.error("Exception occured in reading the input stream from the file attached : " + e);
						response.add(new UploadCertificateResponse(entry.getKey(),
								HighwayHelperConstants.HH_FILE_UPLOAD_FAILED));
						return; // only skips this interation
					}

					// No db update is needed as same file is updated
				} else {
					// Creating a new file
					String fileName = UUID.randomUUID().toString() + "_" + entry.getValue().getOriginalFilename();
					InputStream inputStream;
					try {
						inputStream = entry.getValue().getInputStream();
					} catch (IOException e) {
						log.error("Exception occured in reading the input stream from the file attached : " + e);
						response.add(new UploadCertificateResponse(entry.getKey(),
								HighwayHelperConstants.HH_FILE_UPLOAD_FAILED));
						return; // only skips this interation
					}
					awsS3Utils.uploadToS3Bucket(filePath.concat(fileName), inputStream);
					response.add(new UploadCertificateResponse(entry.getKey(),
							HighwayHelperConstants.HH_FILE_UPLOADED_SUCCESSFULLY));
					Certificate certificate = getCertificate(entry.getKey(), fileName);
					dbCertificateList.add(certificate);

				}
			});

			Map<String, Object> updateMap = new HashMap<>();
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.CERTIFICATES, dbCertificateList);
			// Saving the new collection to DB
			businessDomainService.updateBusinessFieldsbyId(id, updateMap);

		} catch (HHDomainException e) {
			log.error("Exception occured while uploadDocument for id " + id + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
		// ObjectMapper mapper = new ObjectMapper();
		// mapper.configure(SerializationFeature.WRAP_ROOT_VALUE, false);
		return new UploadCertificateListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, response);

	}

	@GetMapping(path = "/downloadCertificate")
	public Object downloadCertificate(@RequestParam(name = "certificateName") String certificateName,
			@RequestParam(name = "businessId") String id) throws HHDomainException, IOException {

		log.debug("Received a valid request to fetch certificate : " + certificateName + " for Business id : " + id);
		try {

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(id);

			if (businessDBObjet == null) {
				return ResponseEntity.ok("Business unit not found");
			}

			List<Certificate> dbCertificateList = businessDBObjet.getCertificates() == null ? new ArrayList<>()
					: businessDBObjet.getCertificates();

			Certificate certificate = getCertificateObjectforDownload(certificateName, dbCertificateList);

			if (certificate == null) {
				return ResponseEntity.ok("Requested file not found");
			} else {

				String filePath = HighwayHelperConstants.BUSINESS_CERTIFCATES_FILEPATH_PATTERN.formatted(id);
				ByteArrayInputStream is = awsS3Utils
						.downloadFileFromS3Bucket(filePath.concat(certificate.getFileName()));

				return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
						.header(HttpHeaders.CONTENT_DISPOSITION,
								ContentDisposition.attachment().filename(certificate.getFileName()).build().toString())
						.body(IOUtils.toByteArray(is));
			}

		} catch (HHDomainException e) {
			log.error("Exception occured while downloading certificate " + certificateName + "with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
	}

	@GetMapping(path = "/downloadmenuImages")
	public ResponseEntity<Object> downloadImage(@RequestParam(name = "menuId") String menuId,
			@RequestParam(name = "businessId") String id) throws HHDomainException, IOException {

		log.debug("Received a request to fetch images for menu: " + menuId + " for Business id : " + id);

		try {
			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(id);

			if (businessDBObjet == null) {
				return ResponseEntity.ok("Business unit not found");
			}

			List<MenuItem> menuItems = businessDBObjet.getMenuItems();
			if (CollectionUtils.isEmpty(menuItems)) {
				return ResponseEntity.ok("MenuItems not found");
			}

			MenuItem menuItem = menuItems.stream().filter(item -> item.getId().equals(menuId)).findAny().orElse(null);

			if (menuItem == null) {
				return ResponseEntity.ok("MenuItem not found");
			}

			if (CollectionUtils.isEmpty(menuItem.getImages())) {
				return ResponseEntity.ok("MenuItem Images not found");
			}
			Set<Document> imageSet = menuItem.getImages().stream().collect(Collectors.toSet());
			String filePath = HighwayHelperConstants.BUSINESS_MENUITEM_IMAGES_FILEPATH_PATTERN.formatted(id,
					menuItem.getId());

			ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
			try (ZipOutputStream zipOutputStream = new ZipOutputStream(byteArrayOutputStream)) {
				for (Document image : imageSet) {
					ByteArrayInputStream is = awsS3Utils.downloadFileFromS3Bucket(filePath.concat(image.getId()));
					if (is != null) {
						ZipEntry zipEntry = new ZipEntry(image.getId());
						zipOutputStream.putNextEntry(zipEntry);
						IOUtils.copy(is, zipOutputStream);
						zipOutputStream.closeEntry();
					}
				}
			}

			byte[] zipBytes = byteArrayOutputStream.toByteArray();

			return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
					.header(HttpHeaders.CONTENT_DISPOSITION,
							ContentDisposition.attachment().filename("images.zip").build().toString())
					.body(zipBytes);

		} catch (HHDomainException e) {
			log.error("Exception occurred while downloading images for menu " + menuId + " with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
	}

	@GetMapping(path = "/getBusinessList")
	public BusinessListResponse getBusinessListByTypeandRegion(
			@RequestParam(name = "type", defaultValue = "RESTRAUNT") String type,
			@RequestParam(name = "region") String region) throws HHDomainException {
		List<BusinessDTO> businessDTOList = new ArrayList<>();
		try {
			businessDTOList = businessDomainService.findBusinessbyTypeAndRegion(type, region);

			// Populate the eligibility for 2nd level approval if the approved status is not
			// approved.
			businessDTOList.forEach(business -> {

				// Setting the eligibility for second level approval to false by default and
				// overriding it based on condition later
				// Sending this only if the second level status is approved
				if(!(business.getSecondLevelApprovalStatus() != null && 
						business.getSecondLevelApprovalStatus().equalsIgnoreCase(HighwayHelperConstants.APPROVED))) {

					business.setEligibleForSecondLevelApproval(Boolean.FALSE);

					if (business.getApprovalStatus() != null
							&& (business.getApprovalStatus().equalsIgnoreCase(HighwayHelperConstants.APPROVED))) {

						// Check the eligibility for 2nd level approval
						if (isBusinessEligibleForSecondLevelApproval(business.getId())) {
							business.setEligibleForSecondLevelApproval(Boolean.TRUE);
						}
					}
				}

			});

			return new BusinessListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, businessDTOList);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting businessList for region " + region + "with message "
					+ e.getMessage());
			return new BusinessListResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, businessDTOList);
		}

	}

	@GetMapping(path = "/getBusinessListbyFields")
	public BusinessListResponse getListOfBusiness(@RequestParam(name = "name", required = false) String name,
			@RequestParam(name = "type", defaultValue = "RESTRAUNT") String type,
			@RequestParam(name = "pincode", required = false) String pincode,
			@RequestParam(name = "district", required = false) String district,
			@RequestParam(name = "state", required = false) String state,
			@RequestParam(name = "country", required = false) String country,
			@RequestParam(name = "region") String region) throws HHDomainException {
		List<BusinessDTO> businessDTOList = new ArrayList<>();
		try {

			businessDTOList = businessDomainService.findBusinessbyCrtieria(name, type, pincode, district, state,
					country, region);

			// Populate the eligibility for 2nd level approval if the approved status is
			// approved(Which means first stage approved).
			businessDTOList.forEach(business -> {

				if(!(business.getSecondLevelApprovalStatus() != null && 
						business.getSecondLevelApprovalStatus().equalsIgnoreCase(HighwayHelperConstants.APPROVED))) {
					// Setting the eligibility for second level approval to false by default and
					// overriding it based on condition later
					business.setEligibleForSecondLevelApproval(Boolean.FALSE);

					if (business.getApprovalStatus() != null
							&& (business.getApprovalStatus().equalsIgnoreCase(HighwayHelperConstants.APPROVED))) {

						// Check the eligibility for 2nd level approval
						if (isBusinessEligibleForSecondLevelApproval(business.getId())) {
							business.setEligibleForSecondLevelApproval(Boolean.TRUE);
						}
					}
				}
			});

			return new BusinessListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, businessDTOList);
		} catch (HHDomainException e) {
			log.error("Exception occured while fetching the business with names " + name + "with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
	}

	@GetMapping(path = "/getBusiness/{businessId}")
	public BusinessResponse getBusinessDTO(@PathVariable String businessId)
			throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request to get getBusinessDTO for business: " + businessId);
		try {
			var authentication = SecurityContextHolder.getContext().getAuthentication();

			String user = authentication.getName();

			log.info("logged in User" + user);

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(businessId);

			if (businessDBObjet == null) {
				return new BusinessResponse(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, null,
						HighwayHelperConstants.INVALID_DATA_ERROR_MESSAGE, null);
			}
			BusinessDTO businessDTO = businessDomainService.transformToBusinessDTO(businessDBObjet);

			if(!(businessDTO.getSecondLevelApprovalStatus() != null && 
					businessDTO.getSecondLevelApprovalStatus().equalsIgnoreCase(HighwayHelperConstants.APPROVED))) {

				// Setting the eligibility for second level approval to false by default and
				// overriding it based on condition later
				businessDTO.setEligibleForSecondLevelApproval(Boolean.FALSE);

				if (businessDTO.getApprovalStatus() != null
						&& (businessDTO.getApprovalStatus().equalsIgnoreCase(HighwayHelperConstants.APPROVED))) {

					// Check the eligibility for 2nd level approval
					if (isBusinessEligibleForSecondLevelApproval(businessDTO.getId())) {
						businessDTO.setEligibleForSecondLevelApproval(Boolean.TRUE);
					}
				}
			}

			List<UserDBObject> userList = new ArrayList<>();
			if (!CollectionUtils.isEmpty(businessDBObjet.getBusinessUsers())) {
				userList = userDomainService.findUsersByIds(businessDBObjet.getBusinessUsers());
				userList.forEach(userDB -> userDB.setPassword(null));
			}
			return new BusinessResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, businessDTO,
					HighwayHelperConstants.HH_HTTP_SUCCESS_MESSAGE, userList);

		} catch (HHDomainException e) {
			log.error("Exception occured while fetching the business with id " + businessId + "with message "
					+ e.getMessage());
			return new BusinessResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, null,
					HighwayHelperConstants.INTERNAL_ERROR_MESSAGE, null);
		}
	}

	@GetMapping(path = "/getBusinessUsersList")
	public BusinessUserListResponse getBusinessUsersList() throws HHDomainException {
		List<UserDBObject> businessUsersList = new ArrayList<>();
		try {
			List<String> roles = Arrays.asList(Roles.RESTAURANT_MANAGER.name(), Roles.RESTAURANT_OWNER.name());
			businessUsersList = userDomainService.findUserByRoles(roles);
			businessUsersList.forEach(user -> user.setPassword(null));
			return new BusinessUserListResponse(HighwayHelperConstants.HH_HTTP_SUCCESS_CODE, businessUsersList);

		} catch (HHDomainException e) {
			log.error("Exception occured while getting businessUserList with message " + e.getMessage());
			return new BusinessUserListResponse(HighwayHelperConstants.INTERNAL_ERROR_CODE, businessUsersList);
		}

	}

	@GetMapping(path = "/masterDataSync", produces = MediaType.APPLICATION_JSON_VALUE)
	public String getConstants() throws HHDomainException, HHInternalException {
		JSONObject respObject = new JSONObject();
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		String userName = authentication.getName();
		log.info("logged in User" + authentication.getName() + "with authorities" + authentication.getAuthorities());
		List<String> scopesList = authentication.getAuthorities().stream().map((authority) -> authority.getAuthority())
				.collect(Collectors.toList());
		List<String> roles = getRoles();
		if (scopesList.contains("SCOPE_ADMIN")) {
			roles.removeIf(i -> i.equals("SUPERUSER"));
		}
		if (scopesList.contains("SCOPE_RESTAURANT_MANAGER") || scopesList.contains("SCOPE_RESTAURANT_OWNER")) {
			roles.removeIf(i -> i.equals("SUPERUSER") || i.equals("ADMIN"));
			try {
				UserDBObject user = userDomainService.findByUserName(userName);

				// User.businessId is the source of truth (same as login/JWT); businessUsers is the fallback
				String businessId = null;
				if (StringUtils.hasText(user.getBusinessId())) {
					BusinessDBObject business = businessDomainService.findBusinessbyId(user.getBusinessId());
					if (business != null) {
						businessId = business.getId();
						// Self-heal: make sure the user also appears in the business's user list
						if (business.getBusinessUsers() == null || !business.getBusinessUsers().contains(user.getId())) {
							log.warn("Re-linking user " + userName + " to business " + businessId);
							businessDomainService.addBusinessUser(businessId, user.getId());
						}
					}
				}
				if (businessId == null) {
					BusinessDTO businessDTO = businessDomainService.findBusinessbyBusinessUser(user.getId());
					businessId = businessDTO != null ? businessDTO.getId() : null;
				}
				if (businessId == null) {
					log.error("Business user " + userName + " is not linked to any business");
					throw new HHInternalException(HighwayHelperConstants.HH_USER_NOT_LINKED_TO_BUSINESS_CODE,
							HighwayHelperConstants.HH_USER_NOT_LINKED_TO_BUSINESS_MESSAGE);
				}
				respObject.put("businessId", businessId);
			} catch (HHDomainException e) {
				log.error("Exception occured while fetching the business for user " + userName + "with message "
						+ e.getMessage());
				throw new HHDomainException(e.getCode(), e.getMessage());
			}
		}

		respObject.put("MENU_TYPES", MasterDataConstants.getMenuTypes());
		respObject.put("FILES_REQUIRED_BY_BUSINESS", MasterDataConstants.getFilesRequiredByBusiness());
		respObject.put("ApprovalItemMap", MasterDataConstants.getApprovalitemmap());
		respObject.put("SecondLevelCheckItemMap", MasterDataConstants.getSecondLevelItemMap());
		// Default Menu Timings, used until a restaurant saves its own sessions
		respObject.put("DEFAULT_SESSION_TIMINGS", MasterDataConstants.getDefaultSessionTimings());
		List<String> regionList = getRegions();
		respObject.put("regions", regionList);
		respObject.put("SCOPES", scopesList);
		respObject.put("ROLES", roles);
		return respObject.toString();
	}

	@PostMapping(path = "/addBusinessImages/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> addBusinessImages(@PathVariable String id,
			@RequestParam Map<String, MultipartFile> fileMap) throws IOException, HHDomainException {

		List<UploadCertificateResponse> response = new ArrayList<>();
		try {

			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(id);

			if (businessDBObjet == null) {
				return ResponseEntity.ok("Business unit not found");
			}

			String filePath = HighwayHelperConstants.BUSINESS_IMAGES_FILEPATH_PATTERN.formatted(id);

			List<Document> dbimagesList = businessDBObjet.getImages() == null ? new ArrayList<>()
					: businessDBObjet.getImages();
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

			Map<String, Object> updateMap = new HashMap<>();
			updateMap.put(BusinessDBObject.BusinessDBObjectPaths.IMAGES, dbimagesList);
			// Saving the new collection to DB
			businessDomainService.updateBusinessFieldsbyId(id, updateMap);

		} catch (HHDomainException e) {
			log.error("Exception occured while uploadDocument for id " + id + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}

		ObjectMapper mapper = new ObjectMapper();
		mapper.configure(SerializationFeature.WRAP_ROOT_VALUE, false);
		return ResponseEntity.ok().body(mapper.writeValueAsString(response));
	}

	@Operation(summary = "Deletes the image based on the image id and business id. Should be used to delete the restraunt images i.e Restraunt Interior and Exterior images. Supplying valid id is responsibility of calling entity.")
	@DeleteMapping(path = "/images/businessImages", produces = MediaType.APPLICATION_JSON_VALUE)
	public Response deleteRestrauntImages(@RequestParam(name = "imageId") String imageId,
			@RequestParam(name = "businessId") String id) throws HHDomainException, IOException {

		// Considering the image id and business id is always valid and needs no further
		// checks
		// If the business id or image id is wrong we send send null as response.
		log.debug("Received a request to delete restraunt Images : " + imageId + " for Business id : " + id);

		String filePath = HighwayHelperConstants.BUSINESS_IMAGES_FILEPATH_PATTERN.formatted(id);

		Response response = new Response();

		BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(id);
		if (businessDBObjet == null || CollectionUtils.isEmpty(businessDBObjet.getImages())
				|| businessDBObjet.getImages().stream().noneMatch(x -> imageId.equals(x.getId()))) {
			response.setCode(HighwayHelperConstants.INVALID_DATA_ERROR_CODE);
			response.setMessage("Image not found");
			return response;
		}

		// Remove the entry from the database first, so the image stops being served even
		// if the S3 delete fails
		businessDBObjet.getImages().removeIf(x -> imageId.equals(x.getId()));
		Map<String, Object> updateMap = new HashMap<>();
		updateMap.put(BusinessDBObject.BusinessDBObjectPaths.IMAGES, businessDBObjet.getImages());
		businessDomainService.updateBusinessFieldsbyId(id, updateMap);

		// The S3 key is the folder followed by the image id (same as upload)
		if (!awsS3Utils.deleteSpecificFileOnS3Bucket(filePath.concat(imageId))) {
			log.warn("Business image " + imageId + " removed from business " + id + " but not from S3");
		}

		response.setCode(HighwayHelperConstants.HH_IMAGE_DELETED_SUCCESSFULLY_CODE);
		response.setMessage(HighwayHelperConstants.HH_IMAGE_DELETED_SUCCESSFULLY_MESSAGE);
		return response;

	}

	@Operation(summary = "Deletes the image based on the menu id, image id and business id. Should be used to fetch the menu images i.e individual images of dishes.Supplying valid id is responsibility of calling entity.")
	@DeleteMapping(path = "/images/menuImages")
	public Object deleteMenuImages(@RequestParam(name = "menuId") String menuId,@RequestParam(name = "imageId") String imageId,
			@RequestParam(name = "businessId") String id) throws HHDomainException, IOException {

		//Considering the image id and business id is always valid and needs no further checks
		//If the business id or image id is wrong we send send null as response.
		log.debug("Received a request to delete menu Images for menu id :  " + menuId + " for Business id : " + id);

		String filePath = HighwayHelperConstants.BUSINESS_MENUITEM_IMAGES_FILEPATH_PATTERN.formatted(id,menuId);

		Response response = new Response();

		BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(id);
		MenuItem menuItem = businessDBObjet == null || businessDBObjet.getMenuItems() == null ? null
				: businessDBObjet.getMenuItems().stream().filter(item -> menuId.equals(item.getId())).findFirst()
						.orElse(null);
		if (menuItem == null || CollectionUtils.isEmpty(menuItem.getImages())
				|| menuItem.getImages().stream().noneMatch(x -> imageId.equals(x.getId()))) {
			response.setCode(HighwayHelperConstants.INVALID_DATA_ERROR_CODE);
			response.setMessage("Image not found");
			return response;
		}

		// Remove the entry from the database first, so the image stops being served even
		// if the S3 delete fails
		menuItem.getImages().removeIf(x -> imageId.equals(x.getId()));
		businessDomainService.updateMenuItem(menuItem, businessDBObjet);

		// The S3 key is the folder followed by the image id (same as upload)
		if (!awsS3Utils.deleteSpecificFileOnS3Bucket(filePath.concat(imageId))) {
			log.warn("Menu image " + imageId + " removed from menu item " + menuId + " but not from S3");
		}

		response.setCode(HighwayHelperConstants.HH_IMAGE_DELETED_SUCCESSFULLY_CODE);
		response.setMessage(HighwayHelperConstants.HH_IMAGE_DELETED_SUCCESSFULLY_MESSAGE);
		return response;
	}

	@GetMapping(path = "/downloadBusinessImages")
	public ResponseEntity<Object> downloadBusinessImages(@RequestParam(name = "businessId") String id)
			throws HHDomainException, IOException {

		log.debug("Received a request to fetch images for Business id : " + id);

		try {
			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(id);

			if (businessDBObjet == null) {
				return ResponseEntity.ok("Business unit not found");
			}

			String filePath = HighwayHelperConstants.BUSINESS_IMAGES_FILEPATH_PATTERN.formatted(id);

			ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
			try (ZipOutputStream zipOutputStream = new ZipOutputStream(byteArrayOutputStream)) {
				if (!CollectionUtils.isEmpty(businessDBObjet.getImages())) {
					Set<Document> imageSet = businessDBObjet.getImages().stream().collect(Collectors.toSet());

					for (Document image : imageSet) {
						ByteArrayInputStream is = awsS3Utils.downloadFileFromS3Bucket(filePath.concat(image.getId()));
						if (is != null) {
							ZipEntry zipEntry = new ZipEntry(image.getId());
							zipOutputStream.putNextEntry(zipEntry);
							IOUtils.copy(is, zipOutputStream);
							zipOutputStream.closeEntry();
						}
					}
				}
			}

			byte[] zipBytes = byteArrayOutputStream.toByteArray();

			return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
					.header(HttpHeaders.CONTENT_DISPOSITION,
							ContentDisposition.attachment().filename("images.zip").build().toString())
					.body(zipBytes);

		} catch (HHDomainException e) {
			log.error("Exception occurred while downloading images for business " + id + " with message "
					+ e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
	}

	// File is expected to be {CertificateType}_{CertificateNumber}
	private Certificate getCertificate(String key, String fileName) {
		Certificate certificate = new Certificate();
		String[] parts = key.split("_");
		if (parts.length > 1) {
			certificate.setType(parts[0]);
			certificate.setNumber(parts[parts.length - 1]);
		} else {
			certificate.setNumber(parts[parts.length - 1]);
		}
		certificate.setFileName(fileName);
		return certificate;
	}

	private Certificate getCertificateObject(String fileName, List<Certificate> list) {

		// Getting type from the file
		String type = fileName.split("_")[0];
		String certId = fileName.split("_")[1];
		Certificate removable = null;
		for (Certificate certificate : list) {
			if (certificate.getType().equals(type) && certificate.getNumber().equals(certId)) {
				return certificate;
			} else if (certificate.getType().equals(type)) {
				removable = certificate;
			}
		}
		if (removable != null) {
			list.remove(removable);
		}
		return null;
	}

	private Certificate getCertificateObjectforDownload(String fileName, List<Certificate> list) {
		for (Certificate certificate : list) {
			if (certificate.getFileName().equals(fileName))
				return certificate;
		}
		return null;
	}

	private List<String> getRegions() {
		List<String> regionsList = new ArrayList<>();
		try {
			regionsList = businessDomainService.getDistinctRegions();
		} catch (HHDomainException e) {
			e.printStackTrace();
		}
		return regionsList;
	}

	private List<String> getRoles() {
		return Arrays.stream(Roles.values()).map(e -> e.name()).collect(Collectors.toList());
	}
	
	private String getBusinessIneligibilityReason(String businessId) {
	    BusinessDBObject business;

	    try {
	        business = businessDomainService.findBusinessbyId(businessId);
	    } catch (HHDomainException e) {
	        return "Business not found for Approval";
	    }
	    if (business == null) {
	        return "Business not found for Approval";
	    }

	    // Check approval data
	    if (CollectionUtils.isEmpty(business.getApprovalData())) {
	        return "Approval data is missing for Approval";
	    }

	    Map<String, Object> approvalData = business.getApprovalData();

//	    if (!"YES".equals(approvalData.get("kitchenHygiene"))) {
//	        return "Kitchen hygiene is not at required standard for Approval";
//	    }
	    
	    Object kitchenHygiene = approvalData.get("kitchenHygiene");
	    if ("Average".equals(kitchenHygiene) || "Poor".equals(kitchenHygiene)) {
	        return "Restaurant kitchenHygiene is not at required standard for Approval";
	    }

	    Object cleanliness = approvalData.get("restaurantCleanliness");
	    if ("Average".equals(cleanliness) || "Poor".equals(cleanliness)) {
	        return "Restaurant cleanliness is not at required standard for Approval";
	    }

	    // Check certificates: a Food License plus at least one more
	    String certificateProblem = CertificateRules.approvalProblem(business.getCertificates());
	    if (certificateProblem != null) {
	        return certificateProblem;
	    }

	    // All checks passed
	    return null;
	}


	/** Why second level approval is refused: level 1 not approved, or the items that are incomplete. */
	private String secondLevelRefusalMessage(String businessId) {
		try {
			BusinessDBObject business = businessDomainService.findBusinessbyId(businessId);
			if (business == null) {
				return HighwayHelperConstants.HH_INVALID_BUSINESS_MESSAGE;
			}
			if (!HighwayHelperConstants.APPROVED.equalsIgnoreCase(business.getApprovalStatus())) {
				return "First level approval is not done for this restaurant.";
			}
			List<String> problems = MenuItemRules.approvalProblems(business.getMenuItems());
			if (!problems.isEmpty()) {
				return "Menu items are incomplete: " + String.join("; ", problems) + ".";
			}
		} catch (HHDomainException e) {
			log.error("Could not read business " + businessId + ": " + e.getMessage());
		}
		return HighwayHelperConstants.HH_BUSINESS_INELIGBLE_FOR_SECONDLEVELAPPROVAL_MESSAGE;
	}

	private Boolean isBusinessEligibleForSecondLevelApproval(String businessId) {

		Boolean isEligible = Boolean.TRUE;

		BusinessDBObject business;
		try {
			business = businessDomainService.findBusinessbyId(businessId);
		} catch (HHDomainException e) {

			// Return false as the business does not exist in the database
			return Boolean.FALSE;
		}
		if (business == null) {
			return Boolean.FALSE;
		}

		// Second level only after the first level is approved (never for rejected businesses)
		if (!HighwayHelperConstants.APPROVED.equalsIgnoreCase(business.getApprovalStatus())) {
			return Boolean.FALSE;
		}

		// Checks
		if (business.getMenuItems() == null || business.getMenuItems().isEmpty()) {

			isEligible = Boolean.FALSE;
		} else {

			// Same fields as adding an item (MenuItemRules)
			isEligible = MenuItemRules.approvalProblems(business.getMenuItems()).isEmpty();
		}

		return isEligible;
	}

	private Document getDocument(String key, String fileName) {
		Document document = new Document();
		document.setId(fileName);
		document.setName(key);
		document.setType("jpeg");
		return document;
	}
}
