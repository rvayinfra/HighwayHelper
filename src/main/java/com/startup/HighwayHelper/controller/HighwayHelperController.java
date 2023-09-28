package com.startup.HighwayHelper.controller;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HighwayHelperController {
	
	@Autowired
	GridFsTemplate gridFsTemplate;

	@GetMapping(path = "/ping")
	public String ping() {
		return "pong";
	}
	
	@GetMapping("/pdf/{fileName:.+}")
    public ResponseEntity<Resource> downloadPDF(@PathVariable String fileName) {
        // Retrieve the PDF file from MongoDB GridFS
        GridFsResource resource = gridFsTemplate.getResource(fileName);

        if (resource != null) {
            try {
                return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(resource.getContentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                    .body(new InputStreamResource(resource.getInputStream()));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        return ResponseEntity.notFound().build();
    }
}
