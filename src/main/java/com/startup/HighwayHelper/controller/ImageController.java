package com.startup.HighwayHelper.controller;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.amazonaws.util.IOUtils;
import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.Document;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.response.Response;
import com.startup.HighwayHelper.s3bucket.AwsS3Utils;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;

import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;

/***
 * Collection of apis responsible to fetch the images stored in the system. Any authenticated user
 * can access the below api's as the funtionalities of viewing images of restaurant and menu items
 * are common for users and administrators.
 *
 * @author saiteja
 *
 */
@RestController
@Slf4j
@PreAuthorize("isAuthenticated()")
public class ImageController {

	@Autowired
	AwsS3Utils awsS3Utils;

	@Autowired
	BusinessDomainService businessDomainService;

	@Operation(summary = "Returns the image based on the image id and business id. Should be used to fetch the restraunt images i.e Restraunt Interior and Exterior images. Returns 404 when the business (or the image) is deleted or does not exist.")
	@GetMapping(path = "/images/businessImages")
	public Object downloadRestrauntImages(@RequestParam(name = "imageId") String imageId,
			@RequestParam(name = "businessId") String id) throws HHDomainException, IOException {

		log.debug("Received a request to download restraunt Images : " + imageId + " for Business id : " + id);

		// Only serve images still listed on a business that is not deleted; the S3 file
		// may outlive the database entry
		BusinessDBObject business = businessDomainService.findBusinessbyId(id);
		if (business == null || !containsImage(business.getImages(), imageId)) {
			return imageNotFound();
		}

		String filePath = HighwayHelperConstants.BUSINESS_IMAGES_FILEPATH_PATTERN.formatted(id);
		return toImageResponse(awsS3Utils.downloadFileFromS3Bucket(filePath.concat(imageId)), imageId);
	}

	@Operation(summary = "Returns the image based on the menu id, image id and business id. Should be used to fetch the menu images i.e individual images of dishes. Returns 404 when the business, menu item or image is deleted or does not exist.")
	@GetMapping(path = "/images/menuImages")
	public Object downloadCertificate(@RequestParam(name = "menuId") String menuId,@RequestParam(name = "imageId") String imageId,
			@RequestParam(name = "businessId") String id) throws HHDomainException, IOException {

		log.debug("Received a request to download menu Images for menu id :  " + menuId + " for Business id : " + id);

		BusinessDBObject business = businessDomainService.findBusinessbyId(id);
		boolean listed = business != null && business.getMenuItems() != null && business.getMenuItems().stream()
				.anyMatch(item -> menuId.equals(item.getId()) && containsImage(item.getImages(), imageId));
		if (!listed) {
			return imageNotFound();
		}

		String filePath = HighwayHelperConstants.BUSINESS_MENUITEM_IMAGES_FILEPATH_PATTERN.formatted(id,menuId);
		return toImageResponse(awsS3Utils.downloadFileFromS3Bucket(filePath.concat(imageId)), imageId);
	}

	private boolean containsImage(List<Document> images, String imageId) {
		return images != null && images.stream().anyMatch(image -> imageId.equals(image.getId()));
	}

	private ResponseEntity<Object> toImageResponse(ByteArrayInputStream is, String imageId) throws IOException {
		if (is == null) {
			return imageNotFound();
		}
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(imageId).build().toString())
				.body(IOUtils.toByteArray(is));
	}

	private ResponseEntity<Object> imageNotFound() {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
				.body(new Response(HighwayHelperConstants.INVALID_DATA_ERROR_CODE, "Image not found"));
	}

}
