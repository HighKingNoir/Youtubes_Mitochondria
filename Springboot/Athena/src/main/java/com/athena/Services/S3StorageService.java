package com.athena.Services;

import com.athena.Exception.SivantisException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
@Slf4j
@Service
@RequiredArgsConstructor
public class S3StorageService {

    private final S3Client s3Client;
    private final String bucketName = "sivantis-images";

    @Value("${s3.endpoint:}")
    private String s3Endpoint;

    private static final List<String> ALLOWED_SUFFIXES = List.of(
            ".ytimg.com",
            ".googleusercontent.com",
            ".ggpht.com",
            ".youtube.com"
    );

    public String downloadAndSaveImage(String imageUrl, String key) throws IOException {
        if (!isValidYouTubeHost(imageUrl)) {
            throw new SivantisException("URL is not a recognized YouTube image domain: " + imageUrl);
        }

        // 1. Infer extension from URL or fallback (e.g., .jpg)
        String extension = getExtensionFromUrl(imageUrl);
        String s3Key = "youtube-images/" + key + extension;

        // 2. Early return if key already exists in S3 (avoids HTTP request entirely)
        if (doesObjectExist(s3Key)) {
            return buildPublicUrl(s3Key);
        }

        // 3. Download from YouTube if not cached in S3
        URI uri = URI.create(imageUrl);
        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();

        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);

        try {
            connection.connect();
            String contentType = connection.getContentType();

            if (contentType == null || !contentType.startsWith("image/")) {
                throw new IllegalArgumentException("URL does not point to a valid image. Content-Type: " + contentType);
            }

            long contentLength = connection.getContentLengthLong();

            try (InputStream inputStream = connection.getInputStream()) {
                PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                        .bucket(bucketName)
                        .key(s3Key)
                        .contentType(contentType)
                        .build();

                if (contentLength > 0) {
                    s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(inputStream, contentLength));
                } else {
                    byte[] imageBytes = inputStream.readAllBytes();
                    s3Client.putObject(putObjectRequest, RequestBody.fromBytes(imageBytes));
                }

                return buildPublicUrl(s3Key);
            }
        } finally {
            connection.disconnect();
        }
    }

    public void deleteFileByUrl(String fileUrl) {
        if (fileUrl == null || fileUrl.trim().isEmpty()) {
            return;
        }

        try {
            // Extract the key from the URL:
            // Input:  "https://mybucket.s3.amazonaws.com/logos/123-abc.jpg"
            // Output: "logos/123-abc.jpg"
            String key = extractKeyFromUrl(fileUrl);

            if (key != null && !key.trim().isEmpty()) {
                DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                        .bucket(bucketName)
                        .key(key)
                        .build();

                s3Client.deleteObject(deleteObjectRequest);
            }
        } catch (Exception e) {
            // Log the error so S3 failures don't break the whole request,
            // or rethrow/handle according to your application's logging strategy.
            log.error("Failed to delete old file from S3: {}", fileUrl, e);
        }
    }

    private String extractKeyFromUrl(String fileUrl) {
        // If the URL is in standard S3 format: https://bucket.s3.region.amazonaws.com/key
        // or https://bucket.s3.amazonaws.com/key
        try {
            java.net.URI uri = new java.net.URI(fileUrl);
            String path = uri.getPath(); // Returns "/logos/123-abc.jpg"
            if (path.startsWith("/")) {
                return path.substring(1); // Strips leading slash -> "logos/123-abc.jpg"
            }
            return path;
        } catch (Exception e) {
            log.warn("Could not parse key from S3 URL: {}", fileUrl);
            return null;
        }
    }

    public String uploadBase64Image(String dataUrl, String folder) {
        if (dataUrl == null || dataUrl.trim().isEmpty()) {
            return null;
        }

        // Standard Data URL format: "data:image/png;base64,iVBORw0KGgoAAAAN..."
        String[] parts = dataUrl.split(",");
        String header = parts[0];
        String base64Data = parts.length > 1 ? parts[1] : parts[0];

        // Determine content-type and file extension
        String extension = ".jpg";
        String contentType = "image/jpeg";

        if (header.contains("image/png")) {
            extension = ".png";
            contentType = "image/png";
        } else if (header.contains("image/jpeg") || header.contains("image/jpg")) {
            extension = ".jpg";
            contentType = "image/jpeg";
        }

        byte[] decodedBytes = Base64.getDecoder().decode(base64Data);

        String key = folder + "/" + UUID.randomUUID() + extension;

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromBytes(decodedBytes));
        return buildPublicUrl(key);
    }

    /**
     * Checks whether an S3 key exists by calling headObject.
     */
    private boolean doesObjectExist(String s3Key) {
        try {
            HeadObjectRequest headObjectRequest = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            s3Client.headObject(headObjectRequest);
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return false;
            }
            throw e;
        }
    }

    public static boolean isValidYouTubeHost(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return false;
        }
        try {
            // Extract host component from the URL string
            String host = URI.create(imageUrl).getHost();
            if (host == null) return false;

            return ALLOWED_SUFFIXES.stream()
                    .anyMatch(suffix -> host.equalsIgnoreCase(suffix.substring(1)) || host.toLowerCase().endsWith(suffix));
        } catch (IllegalArgumentException e) {
            // Triggers if imageUrl is malformed or invalid syntax
            return false;
        }
    }

    private String getExtensionFromUrl(String url) {
        String path = URI.create(url).getPath();
        if (path != null && path.contains(".")) {
            String ext = path.substring(path.lastIndexOf('.'));
            if (ext.matches("^\\.(jpg|jpeg|png|webp|gif)$")) {
                return ext;
            }
        }
        return ".jpg";
    }

    private String buildPublicUrl(String key) {
        String endpoint = s3Endpoint;
        if (endpoint != null && !endpoint.isBlank()) {
            // Dev (MinIO): http://localhost:9000/dev-youtube-images/youtube-images/uuid.jpg
            return String.format("%s/%s/%s", endpoint, bucketName, key);
        } else {
            // Prod (AWS S3): https://prod-youtube-images.s3.us-east-1.amazonaws.com/youtube-images/uuid.jpg
            return String.format("https://%s.s3.%s.amazonaws.com/%s",
                    bucketName,
                    Region.US_EAST_1,
                    key);
        }
    }

}
