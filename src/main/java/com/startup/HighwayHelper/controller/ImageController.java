package com.startup.HighwayHelper.controller;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.amazonaws.util.IOUtils;
import com.startup.HighwayHelper.exception.HHDomainException;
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

	@Operation(summary = "Returns the image based on the image id and business id. Should be used to fetch the restraunt images i.e Restraunt Interior and Exterior images. Supplying valid id is responsibility of calling entity.")
	@GetMapping(path = "/images/businessImages")
	public Object downloadRestrauntImages(@RequestParam(name = "imageId") String imageId,
			@RequestParam(name = "businessId") String id) throws HHDomainException, IOException {

		//Considering the image id and business id is always valid and needs no further checks
		//If the business id or image id is wrong we send send null as response.
		log.debug("Received a request to download restraunt Images : " + imageId + " for Business id : " + id);

		String filePath = HighwayHelperConstants.BUSINESS_IMAGES_FILEPATH_PATTERN.formatted(id);
		ByteArrayInputStream is = awsS3Utils
				.downloadFileFromS3Bucket(filePath.concat(imageId));

		return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(imageId).build().toString())
				.body(IOUtils.toByteArray(is));


	}

	@Operation(summary = "Returns the image based on the menu id, image id and business id. Should be used to fetch the menu images i.e individual images of dishes.Supplying valid id is responsibility of calling entity.")
	@GetMapping(path = "/images/menuImages")
	public Object downloadCertificate(@RequestParam(name = "menuId") String menuId,@RequestParam(name = "imageId") String imageId,
			@RequestParam(name = "businessId") String id) throws HHDomainException, IOException {

		//Considering the image id and business id is always valid and needs no further checks
		//If the business id or image id is wrong we send send null as response.
		log.debug("Received a request to download menu Images for menu id :  " + menuId + " for Business id : " + id);

		String filePath = HighwayHelperConstants.BUSINESS_MENUITEM_IMAGES_FILEPATH_PATTERN.formatted(id,menuId);
		ByteArrayInputStream is = awsS3Utils
				.downloadFileFromS3Bucket(filePath.concat(imageId));

		return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(imageId).build().toString())
				.body(IOUtils.toByteArray(is));


	}

}
