package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.request.MessageRequest;
import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.MessageResponse;
import com.taivs.socialmedia.services.MessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/messages")
@RequiredArgsConstructor
@Slf4j
public class MessageController {

    private final MessageService messageService;

    /**
     * Get messages for a conversation
     * GET /api/messages?conversationId={uuid}
     */
    @GetMapping
    public ApiResponse<List<MessageResponse>> getMessages(@RequestParam UUID conversationId) {
        log.info("Get messages request for conversation: {}", conversationId);
        
        return ApiResponse.<List<MessageResponse>>builder()
                .result(messageService.getMessages(conversationId))
                .build();
    }

    /**
     * Send message
     * POST /api/messages
     */
    @PostMapping
    public ApiResponse<MessageResponse> sendMessage(@Valid @RequestBody MessageRequest request) {
        log.info("Send message request to conversation: {}", request.getConversationId());
        
        return ApiResponse.<MessageResponse>builder()
                .result(messageService.sendMessage(request))
                .message("Message sent successfully")
                .build();
    }

    /**
     * Mark conversation as seen
     * POST /api/messages/{conversationId}/seen
     */
    @PostMapping("/{conversationId}/seen")
    public ApiResponse<Void> markAsSeen(@PathVariable UUID conversationId) {
        log.info("Mark as seen request for conversation: {}", conversationId);
        
        messageService.markAsSeen(conversationId);
        
        return ApiResponse.<Void>builder()
                .message("Marked as seen")
                .build();
    }

    /**
     * Mark individual message as seen
     * POST /api/messages/{messageId}/mark-seen
     */
}

