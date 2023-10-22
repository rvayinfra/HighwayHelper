package com.startup.HighwayHelper.response;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UploadCertificateResponse {

	private String fileName;
	
	private String status;
	
}
