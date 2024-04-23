package com.startup.HighwayHelper.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UploadCertificateListResponse {
	
	String code;
	private List<UploadCertificateResponse> certList;
}
