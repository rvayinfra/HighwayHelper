package com.startup.HighwayHelper.utils;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.luciad.imageio.webp.WebPWriteParam;

@Service
public class ServiceHelperUtils {

	public InputStream convertToWebPStream(MultipartFile inputFile) {
        try {
            // Validate input
            if (inputFile == null || inputFile.isEmpty()) {
                throw new IllegalArgumentException("Invalid file type. Only JPG/JPEG is supported.");
            }
            BufferedImage inputImage = ImageIO.read(inputFile.getInputStream());
                // Get the WebP writer
                Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType("image/webp");
                if (!writers.hasNext()) {
                    throw new IllegalStateException("No WebP writer found.");
                }
                ImageWriter writer = writers.next();

                // Create an ImageWriteParam for WebP
                ImageWriteParam writeParam = writer.getDefaultWriteParam();

                // Check if compression is supported
                if (writeParam.canWriteCompressed()) {
                    writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    // Set compression type explicitly (required for some formats)
                    String[] compressionTypes = writeParam.getCompressionTypes();
                    if (compressionTypes != null && compressionTypes.length > 0) {
                        writeParam.setCompressionType(compressionTypes[0]);
                    }
                    writeParam.setCompressionQuality(0.6f); // Set quality (0.0 - 1.0)

                   
                }

                ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
                try (ImageOutputStream ios = ImageIO.createImageOutputStream(outputStream)) {
                    writer.setOutput(ios);

                    // Write the image
                    writer.write(null, new IIOImage(inputImage, null, null), writeParam);
                } finally {
                    writer.dispose(); // Dispose the writer
                }

                // Return the WebP data as InputStream
                return new ByteArrayInputStream(outputStream.toByteArray());
            } catch (Exception e) {
                throw new RuntimeException("Failed to convert image to WebP format", e);
            }
        }
	public String replaceExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            throw new IllegalArgumentException("Invalid file name: " + fileName);
        }
        String newExtension = ".webp";
        // Find the last '.' to get the extension
        int lastDotIndex = fileName.lastIndexOf('.');
        
        // Replace the extension
        return fileName.substring(0, lastDotIndex) + newExtension;
    }
}
