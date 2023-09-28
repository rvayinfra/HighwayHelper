package com.startup.HighwayHelper.controller;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.startup.HighwayHelper.exception.HHDomainException;
import com.startup.HighwayHelper.exception.UserSignUpException;
import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.Certificate;
import com.startup.HighwayHelper.mongo.service.BusinessDomainService;
import com.startup.HighwayHelper.request.OnBoardBusinessRequest;
import com.startup.HighwayHelper.response.OnBoardBusinessResponse;
import com.startup.HighwayHelper.utils.HighwayHelperConstants;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

/***
 * Responsible to onboard business etc..
 *
 */
@RestController
@Slf4j
@PreAuthorize("hasAuthority('SCOPE_ADMIN')")
public class AdminController {

	@Autowired
	BusinessDomainService businessDomainService;

	@Autowired
	GridFsTemplate gridFsTemplate;

	@PostMapping(path = "/onBoardBusiness", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public OnBoardBusinessResponse onboardBusiness(@RequestBody @Valid OnBoardBusinessRequest onBoardBusinessRequest)
			throws UserSignUpException, HHDomainException {

		log.debug("Received a valid request for Business onboard with name: " + onBoardBusinessRequest.getName());
		BusinessDBObject businessDBObjet = null;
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

	@PostMapping("/uploadDocs/{id}")
	public ResponseEntity<String> uploadPDFs(@PathVariable String id, @RequestParam Map<String, MultipartFile> fileMap)
			throws IOException, HHDomainException {

		List<Certificate> DBCertificateList = new ArrayList<>();

		try {
			BusinessDBObject businessDBObjet = businessDomainService.findBusinessbyId(id);

			if (businessDBObjet == null) {
				return ResponseEntity.ok("Business unit not found");
			}

			DBCertificateList = businessDBObjet.getCertificates();

			if (DBCertificateList == null) {
				DBCertificateList = new ArrayList<>();
			}

			for (Map.Entry<String, MultipartFile> entry : fileMap.entrySet()) {
				String fileName = UUID.randomUUID().toString() + "_" + entry.getValue().getOriginalFilename();
				InputStream inputStream = entry.getValue().getInputStream();
				gridFsTemplate.store(inputStream, fileName, entry.getValue().getContentType());
				Certificate certificate = getCertificate(entry.getKey(), fileName);

				if (DBCertificateList != null && !DBCertificateList.isEmpty()) {
					Certificate certNeedtoremove = null;
					for (Certificate DBCertificate : DBCertificateList) {
						if (DBCertificate.getType().equals(certificate.getType())) {
							certNeedtoremove = DBCertificate;
							gridFsTemplate
									.delete(new Query(Criteria.where("filename").is(DBCertificate.getFileName())));

						}

					}
					if (certNeedtoremove != null)
						DBCertificateList.remove(certNeedtoremove);

					//					DBCertificateList.removeIf(i -> i.getType().equals(certificate.getType()));
				}

				DBCertificateList.add(certificate);
			}

			Map<String, Object> updateMap = new HashMap<>();

			updateMap.put("certificates", DBCertificateList);

			businessDomainService.updateBusinessFieldsbyId(id, updateMap);

		} catch (HHDomainException e) {
			log.error("Exception occured while uploadDocument for id " + id + "with message " + e.getMessage());
			throw new HHDomainException(e.getCode(), e.getMessage());
		}
		return ResponseEntity.ok(DBCertificateList.toString());
	}

	private Certificate getCertificate(String key, String fileName) {
		Certificate certificate = new Certificate();
		String[] parts = key.split("_");
		if (parts.length > 2) {
			certificate.setType(parts[1]);
			certificate.setNumber(parts[parts.length - 1]);
		} else {
			certificate.setNumber(parts[parts.length - 1]);
		}
		certificate.setFileName(fileName);
		return certificate;
	}

}
