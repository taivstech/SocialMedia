package com.taivs.socialmedia.controllers;

import jakarta.servlet.http.HttpSession;

import org.springframework.web.bind.annotation.*;

import com.taivs.socialmedia.dtos.response.ApiResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/oauth2")
@RequiredArgsConstructor
@Slf4j
public class OAuth2Controller {

    @PostMapping("/set-mode")
    public ApiResponse<String> setOAuth2Mode(
            @RequestParam(defaultValue = "register") String mode,
            HttpSession session) {
        
        if (!"login".equalsIgnoreCase(mode) && !"register".equalsIgnoreCase(mode)) {
            mode = "register";
        }
        
        session.setAttribute("oauth2_mode", mode.toLowerCase());
        log.info("OAuth2 mode set to: {}", mode);
        
        return ApiResponse.<String>builder()
                .message("OAuth2 mode set to: " + mode)
                .result(mode)
                .build();
    }

    @GetMapping("/get-mode")
    public ApiResponse<String> getOAuth2Mode(HttpSession session) {
        String mode = (String) session.getAttribute("oauth2_mode");
        if (mode == null) {
            mode = "register";
        }
        
        return ApiResponse.<String>builder()
                .result(mode)
                .build();
    }
}

