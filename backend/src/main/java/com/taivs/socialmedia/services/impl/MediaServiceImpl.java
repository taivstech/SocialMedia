package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.MediaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.core5.util.Timeout;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * MediaService - Direct REST API integration with ImageKit
 * No SDK dependency required - uses Spring RestTemplate
 */
@Service
@Slf4j
public class MediaServiceImpl implements MediaService {

    private final RestTemplate restTemplate;

    @Value("${imagekit.public-key:}")
    private String publicKey;

    @Value("${imagekit.private-key:}")
    private String privateKey;

    @Value("${imagekit.url-endpoint:}")
    private String urlEndpoint;

    private static final String IMAGEKIT_UPLOAD_URL = "https://upload.imagekit.io/api/v1/files/upload";
    private static final String IMAGEKIT_DELETE_URL = "https://api.imagekit.io/v1/files/{fileId}";

    public MediaServiceImpl() {
        // Use Apache HttpClient5 under the hood (more reliable for multipart than HttpURLConnection)
        PoolingHttpClientConnectionManager cm = new PoolingHttpClientConnectionManager();
        cm.setDefaultConnectionConfig(ConnectionConfig.custom()
                .setConnectTimeout(Timeout.ofSeconds(10))
                .setSocketTimeout(Timeout.ofSeconds(60))
                .build());

        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectionRequestTimeout(Timeout.ofSeconds(10))
                .build();

        CloseableHttpClient httpClient = HttpClients.custom()
                .setConnectionManager(cm)
                .setDefaultRequestConfig(requestConfig)
                .build();

        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(httpClient);
        this.restTemplate = new RestTemplate(factory);
    }

    /**
     * Upload file to ImageKit via REST API
     * @return Map with: url, fileId, name
     */
    public Map<String, String> uploadFile(MultipartFile file, String folder) throws IOException {
        // Check if ImageKit is configured
        if (isStubMode()) {
            return uploadStub(file);
        }

        // Retry to reduce intermittent network/proxy/TLS flakiness
        int maxAttempts = 3;
        long[] backoffMs = new long[] { 200, 600, 1500 };

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return doUpload(file, folder);
            } catch (ResourceAccessException | IOException e) {
                boolean last = attempt == maxAttempts;
                log.warn("ImageKit upload attempt {}/{} failed: {}", attempt, maxAttempts, e.getMessage());
                if (last) {
                    throw new IOException("ImageKit upload failed after retries: " + e.getMessage(), e);
                }
                try {
                    Thread.sleep(backoffMs[Math.min(attempt - 1, backoffMs.length - 1)]);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("ImageKit upload interrupted", ie);
                }
            }
        }

        throw new IOException("ImageKit upload failed");
    }

    private Map<String, String> doUpload(MultipartFile file, String folder) throws IOException {
        try {
            // Prepare multipart request
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            headers.setBasicAuth(privateKey, ""); // ImageKit uses private key as username, empty password

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            });
            body.add("fileName", file.getOriginalFilename());
            if (folder != null && !folder.isBlank()) {
                body.add("folder", folder);
            }
            body.add("useUniqueFileName", "true");

            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            // Call ImageKit API
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    IMAGEKIT_UPLOAD_URL,
                    HttpMethod.POST,
                    requestEntity,
                    new ParameterizedTypeReference<>() {}
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> result = response.getBody();
                
                log.info("ImageKit upload successful: {}", result.get("name"));
                
                return Map.of(
                        "url", (String) result.get("url"),
                        "fileId", (String) result.get("fileId"),
                        "name", (String) result.get("name"),
                        "size", String.valueOf(result.get("size"))
                );
            }

            throw new IOException("ImageKit upload failed: " + response.getStatusCode());
            
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("ImageKit upload failed: " + e.getMessage(), e);
        }
    }

    /**
     * Async upload for better performance
     */
    @Async
    public CompletableFuture<Map<String, String>> uploadFileAsync(MultipartFile file, String folder) {
        try {
            return CompletableFuture.completedFuture(uploadFile(file, folder));
        } catch (IOException e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * Delete file from ImageKit
     */
    public void deleteFile(String fileId) {
        if (isStubMode()) {
            log.info("🗑️ STUB delete: {}", fileId);
            return;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBasicAuth(privateKey, "");

            HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

            restTemplate.exchange(
                    IMAGEKIT_DELETE_URL,
                    HttpMethod.DELETE,
                    requestEntity,
                    Void.class,
                    fileId
            );

            log.info("ImageKit file deleted: {}", fileId);
        } catch (Exception e) {
            log.error("Failed to delete file from ImageKit: {}", fileId, e);
        }
    }

    /**
     * Get ImageKit authentication parameters for client-side upload
     */
    public Map<String, Object> getAuthenticationParameters() {
        if (isStubMode()) {
            log.warn("ImageKit not configured - returning empty auth params");
            return Map.of(
                    "publicKey", "",
                    "signature", "",
                    "expire", 0,
                    "token", ""
            );
        }

        // Generate authentication parameters
        long expire = System.currentTimeMillis() / 1000 + 3600; // 1 hour
        String token = UUID.randomUUID().toString();
        String signature = generateSignature(token, expire);

        return Map.of(
                "publicKey", publicKey,
                "signature", signature,
                "expire", expire,
                "token", token
        );
    }

    /**
     * Check if running in stub mode (no credentials configured)
     */
    private boolean isStubMode() {
        boolean isStub = privateKey == null || privateKey.isBlank() 
                || publicKey == null || publicKey.isBlank()
                || urlEndpoint == null || urlEndpoint.isBlank();
        
        if (isStub) {
            log.debug("⚠️ ImageKit credentials not configured - using stub mode");
        }
        
        return isStub;
    }

    /**
     * Generate signature for client-side authentication
     */
    private String generateSignature(String token, long expire) {
        try {
            String message = token + expire;
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA1");
            javax.crypto.spec.SecretKeySpec keySpec = new javax.crypto.spec.SecretKeySpec(
                    privateKey.getBytes(StandardCharsets.UTF_8), "HmacSHA1");
            mac.init(keySpec);
            byte[] hash = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hash);
        } catch (Exception e) {
            log.error("Failed to generate signature", e);
            return "";
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * Stub upload - returns placeholder SVG data URI
     */
    private Map<String, String> uploadStub(MultipartFile file) {
        String uniqueId = UUID.randomUUID().toString().substring(0, 6);
        String fileId = "stub-" + uniqueId;
        String fileName = "stub-" + uniqueId + "-" + file.getOriginalFilename();
        
        // Generate base64 SVG placeholder
        String svg = String.format("""
            <svg xmlns='http://www.w3.org/2000/svg' width='512' height='512'>
              <defs>
                <linearGradient id='g%s' x1='0' y1='0' x2='1' y2='1'>
                  <stop offset='0' stop-color='#6366f1'/>
                  <stop offset='1' stop-color='#a855f7'/>
                </linearGradient>
              </defs>
              <rect width='512' height='512' fill='url(#g%s)'/>
              <text x='50%%' y='50%%' dominant-baseline='middle' text-anchor='middle'
                    font-size='48' font-family='Arial' fill='white'>STUB %s</text>
            </svg>
            """, uniqueId, uniqueId, uniqueId);
        
        String base64 = Base64.getEncoder().encodeToString(svg.getBytes());
        String url = "data:image/svg+xml;base64," + base64;
        
        log.info("📸 STUB upload: {} → {}", file.getOriginalFilename(), fileId);
        
        return Map.of(
                "url", url,
                "fileId", fileId,
                "name", fileName,
                "size", String.valueOf(file.getSize())
        );
    }
}


