package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.request.ConversationRequest;
import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.ConversationResponse;
import com.taivs.socialmedia.services.ConversationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/conversations")
@RequiredArgsConstructor
@Slf4j
public class ConversationController {

    private final ConversationService conversationService;

    /**
     * Get my conversations
     * GET /api/conversations
     */
    @GetMapping
    public ApiResponse<List<ConversationResponse>> getMyConversations() {
        log.info("Get my conversations request");
        
        return ApiResponse.<List<ConversationResponse>>builder()
                .result(conversationService.getMyConversations())
                .build();
    }

    /**
     * Create conversation (DIRECT or GROUP)
     * POST /api/conversations
     */
    @PostMapping
    public ApiResponse<ConversationResponse> createConversation(@Valid @RequestBody ConversationRequest request) {
        log.info("Create conversation request: type={}", request.getType());
        
        return ApiResponse.<ConversationResponse>builder()
                .result(conversationService.createConversation(request))
                .message("Conversation created successfully")
                .build();
    }
}

