package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.BrevoEmailClient;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.taivs.socialmedia.config.EmailConfig;

import lombok.extern.slf4j.Slf4j;


@Component
@Slf4j
public class BrevoEmailClientImpl implements BrevoEmailClient {

    private final RestClient restClient;
    private final EmailConfig emailConfig;
    private final String apiKey;

    public BrevoEmailClientImpl(
            EmailConfig emailConfig,
            @Value("${brevo.api-key:}") String apiKey) {
        this.emailConfig = emailConfig;
        this.apiKey = apiKey;
        this.restClient = RestClient.builder()
                .baseUrl("https://api.brevo.com/v3")
                .build();
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public void sendHtmlEmail(String toEmail, String subject, String htmlContent) {
        if (!isConfigured()) {
            throw new IllegalStateException("Brevo API key is not configured. Set brevo.api-key (or BREVO_API_KEY env var).");
        }

        Map<String, Object> payload = Map.of(
                "sender", Map.of(
                        "name", emailConfig.getFromName(),
                        "email", emailConfig.getFrom()),
                "to", List.of(Map.of("email", toEmail)),
                "subject", subject,
                "htmlContent", htmlContent
        );

        restClient.post()
                .uri("/smtp/email")
                .contentType(MediaType.APPLICATION_JSON)
                .header("api-key", apiKey)
                .body(payload)
                .retrieve()
                .toBodilessEntity();

        log.info("Brevo API: Email sent successfully to: {}", toEmail);
    }
}




