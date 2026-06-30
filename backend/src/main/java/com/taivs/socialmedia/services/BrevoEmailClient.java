package com.taivs.socialmedia.services;

import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import com.taivs.socialmedia.config.EmailConfig;

public interface BrevoEmailClient {
    public boolean isConfigured();
    public void sendHtmlEmail(String toEmail, String subject, String htmlContent);
}
