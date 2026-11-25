package com.startup.HighwayHelper.utils;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ServiceHelperUtils {

	public InputStream convertToWebPStream(MultipartFile inputFile) {
	    try {
	        if (inputFile == null || inputFile.isEmpty()) {
	            throw new IllegalArgumentException("Invalid image file");
	        }

	        // 1️⃣ Read image
	        BufferedImage original = ImageIO.read(inputFile.getInputStream());
	        if (original == null) {
	            throw new IllegalArgumentException("Unsupported image format");
	        }

	        // 2️⃣ Resize to safe dimensions (IMPORTANT)
	        int maxWidth = 1280;
	        int maxHeight = 1280;

	        BufferedImage resized = resize(original, maxWidth, maxHeight);

	        // Help GC early
	        original.flush();

	        // 3️⃣ Get WebP writer
	        Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType("image/webp");
	        if (!writers.hasNext()) {
	            throw new IllegalStateException("No WebP writer found");
	        }
	        ImageWriter writer = writers.next();

	        ImageWriteParam writeParam = writer.getDefaultWriteParam();
	        if (writeParam.canWriteCompressed()) {
	            writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
	            String[] compressionTypes = writeParam.getCompressionTypes();
	            if (compressionTypes != null && compressionTypes.length > 0) {
	                writeParam.setCompressionType(compressionTypes[0]); // REQUIRED
	            }
	            writeParam.setCompressionQuality(0.6f);
	        }

	        // 4️⃣ Write WebP
	        ByteArrayOutputStream baos = new ByteArrayOutputStream(64 * 1024);
	        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
	            writer.setOutput(ios);
	            writer.write(null, new IIOImage(resized, null, null), writeParam);
	        } finally {
	            writer.dispose();
	            resized.flush();
	        }

	        return new ByteArrayInputStream(baos.toByteArray());

	    } catch (Exception e) {
	        throw new RuntimeException("Failed to convert image to WebP", e);
	    }
	}

	private BufferedImage resize(BufferedImage original, int maxWidth, int maxHeight) {
	    int width = original.getWidth();
	    int height = original.getHeight();

	    double scale = Math.min(
	            (double) maxWidth / width,
	            (double) maxHeight / height
	    );

	    if (scale >= 1.0) {
	        return original; // no resize needed
	    }

	    int newWidth = (int) (width * scale);
	    int newHeight = (int) (height * scale);

	    BufferedImage resized = new BufferedImage(
	            newWidth,
	            newHeight,
	            BufferedImage.TYPE_INT_RGB
	    );

	    Graphics2D g2d = resized.createGraphics();
	    g2d.setRenderingHint(
	            RenderingHints.KEY_INTERPOLATION,
	            RenderingHints.VALUE_INTERPOLATION_BILINEAR
	    );
	    g2d.drawImage(original, 0, 0, newWidth, newHeight, null);
	    g2d.dispose();

	    return resized;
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
