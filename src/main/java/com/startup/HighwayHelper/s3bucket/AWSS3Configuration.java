package com.startup.HighwayHelper.s3bucket;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;

import lombok.extern.slf4j.Slf4j;

@Configuration
@Slf4j
public class AWSS3Configuration {

	@Value("${aws.s3bucket.accesskey}")
	String accessKey;

	@Value("${aws.s3bucket.secretKey}")
	String secretKey;

	@Value("${aws.s3bucket.region}")
	String region;

	@Bean(name = "amazonS3Client")
	public AmazonS3 s3Bean() {

		try {
			log.debug("Initializing AWS S3 Bucket Client");
			return AmazonS3ClientBuilder.standard()
					.withCredentials(new AWSStaticCredentialsProvider(new BasicAWSCredentials(accessKey, secretKey)))
					.withRegion(region).build();

		} catch (Exception e) {
			throw new RuntimeException("Exception occured in AWS S3 Bucket Client intializing class " + e);
		}
	}
}
