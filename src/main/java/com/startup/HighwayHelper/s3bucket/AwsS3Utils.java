package com.startup.HighwayHelper.s3bucket;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.DeleteObjectsRequest;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.S3Object;
import com.amazonaws.services.s3.model.S3ObjectSummary;
import com.amazonaws.services.s3.model.DeleteObjectsRequest.KeyVersion;
import com.amazonaws.services.s3.model.ObjectListing;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import java.io.ByteArrayInputStream;

@Component
@Slf4j
public class AwsS3Utils {

	@Autowired
	AmazonS3 wrAmazonS3Client;

	@Value("${aws.s3bucket.bucketname}")
	private String bucketName;

	/***
	 * This method uploads the given input stream to the bucket provided in the
	 * configuration properties.
	 * 
	 * @param fileName Name of the file including the path to be uploaded to S3
	 *                 Bucket
	 * @param input    The file as InputStream
	 * @return returns true if the upload is successful and false in case of any
	 *         exception while performing the upload
	 */
	public Boolean uploadToS3Bucket(String fileName, InputStream input) {

		try {

			log.debug("Uploading file Name : " + fileName + " to AWS S3 Bucket");
			wrAmazonS3Client.putObject(bucketName, fileName, input, new ObjectMetadata());
			return Boolean.TRUE;

		} catch (Exception e) {
			log.info("Exception Occured while uploading file to AWS S3 Bucket " + e.getMessage());
			return Boolean.FALSE;
		}
	}

	/***
	 * This method fetches the file from AWS S3 Bucket based on the file name
	 * 
	 * @param fileName The name of file including the path to be fetched from AWS S3
	 *                 Bucket
	 * @return file content from AWS S3 Bucket as input stream or null in case of
	 *         any exception
	 */
	public ByteArrayInputStream downloadFileFromS3Bucket(String fileName) {
		S3Object s3object = null;
		try {
			log.debug("Downloading file Name : " + fileName + " from AWS S3 Bucket");
			s3object = wrAmazonS3Client.getObject(bucketName, fileName);
			return new ByteArrayInputStream(IOUtils.toByteArray(s3object.getObjectContent()));
		} catch (Exception ex) {
			log.info("Exception Occured while downloading file from AWS S3 Bucket " + ex.getMessage());
			return null;
		} finally {
			if (s3object != null) {
				try {
					s3object.close();
				} catch (Exception e) {
					log.debug("Exception Occured while closing AWS S3 Object");
				}
			}
		}
	}

	/***
	 * This method deletes a file from AWS S3 Bucket
	 * 
	 * @param fileName The name of file including the path to be deleted from AWS S3
	 *                 Bucket
	 * @return true in case of no error and false if there is any error while
	 *         performing the same
	 */
	public Boolean deleteSpecificFileOnS3Bucket(String fileName) {

		try {
			log.debug("Deleting file Name : " + fileName + " from AWS S3 Bucket");
			wrAmazonS3Client.deleteObject(bucketName, fileName);
			return Boolean.TRUE;
		} catch (Exception e) {
			log.info("Exception Occured while deleting file " + e.getMessage());
			return Boolean.FALSE;
		}
	}

	/***
	 * This method deletes a set of files from S3 Bucket
	 * 
	 * @param files Names of files as a list of strings
	 * @return true in case of no error and false if there is any error while
	 *         performing the same
	 */
	public Boolean deleteFilesOnS3Bucket(List<String> files) {

		try {
			log.debug("Deleting files from AWS S3 Bucket");
			List<KeyVersion> keyVersions = new ArrayList<KeyVersion>(files.size());
			for (String key : files) {
				keyVersions.add(new KeyVersion(key));
			}
			DeleteObjectsRequest dor = new DeleteObjectsRequest(bucketName).withKeys(keyVersions);
			wrAmazonS3Client.deleteObjects(dor);
			return Boolean.TRUE;
		} catch (Exception e) {
			log.info("Exception Occured while deleting file " + e.getMessage());
			return Boolean.FALSE;
		}
	}

	/***
	 * Lists the files under a provided prefix/Root path
	 * 
	 * @param rootPathFolder The root path which is similar to Folder in File System
	 * @return Returns the list of File names
	 */
	public List<String> getListOfFiles(String rootPathFolder) {

		try {

			List<String> list = new ArrayList<>();
			ObjectListing listing = wrAmazonS3Client.listObjects(bucketName, rootPathFolder);
			List<S3ObjectSummary> summaries = listing.getObjectSummaries();

			while (listing.isTruncated()) {
				listing = wrAmazonS3Client.listNextBatchOfObjects(listing);
				summaries.addAll(listing.getObjectSummaries());
			}

			summaries.forEach(summary -> list.add(summary.getKey()));

			return list;
		} catch (Exception ex) {
			log.info("Exception Occured while downloading file from AWS S3 Bucket " + ex.getMessage());
			return new ArrayList<String>();
		}
	}

	/***
	 * Returns the recently modified file as input stream under a provided
	 * prefix/Root path
	 * 
	 * @param rootPathFolder The root path which is similar to Folder in File System
	 * @return Returns the list recent file name
	 */
	public String findRecentlyModifiedFile(String rootPathFolder) {

		try {

			List<String> list = new ArrayList<>();
			ObjectListing listing = wrAmazonS3Client.listObjects(bucketName, rootPathFolder);
			List<S3ObjectSummary> summaries = listing.getObjectSummaries();

			while (listing.isTruncated()) {
				listing = wrAmazonS3Client.listNextBatchOfObjects(listing);
				summaries.addAll(listing.getObjectSummaries());
			}

			summaries.forEach(summary -> list.add(summary.getKey()));

			String fileName = summaries.stream()
					.sorted((file1, file2) -> file2.getLastModified().compareTo(file1.getLastModified())).findFirst()
					.get().getKey();

			return fileName;

		} catch (Exception ex) {
			log.info("Exception Occured while finding recent  file from AWS S3 Bucket " + ex.getMessage());
			return null;
		}
	}

	public Boolean isBucketAvailable() {

		try {
			return wrAmazonS3Client.doesBucketExistV2(bucketName);
		} catch (Exception ex) {
			log.info("Exception Occured while accessing bucket" + ex.getMessage());
			return Boolean.FALSE;
		}

	}

	/***
	 * This method returns whether a particular file is available in the S3 Bucket
	 * or not
	 * 
	 * @param fileName
	 * @return true if the file is present or false in the other case
	 */
	public Boolean isFilePresent(String fileName) {

		try {
			return wrAmazonS3Client.doesObjectExist(bucketName, fileName);
		} catch (Exception ex) {
			log.info("Exception Occured while trying to access the file " + ex.getMessage());
			return Boolean.FALSE;
		}

	}

	/***
	 * 
	 * Moves a file from one location to another location with in the bucket
	 * 
	 * @param source The path of the source document which is to be moved
	 * @param target The path of the target where the document to be moved
	 * @return
	 */
	public Boolean moveFileWithInTheBucket(String source, String target) {

		try {
			wrAmazonS3Client.copyObject(bucketName, source, bucketName, target);
			return deleteSpecificFileOnS3Bucket(source);
		} catch (Exception ex) {
			log.info("Exception Occured while trying to access the file " + ex.getMessage());
			return Boolean.FALSE;
		}
	}
}