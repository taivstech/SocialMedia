package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.request.StoryCreationRequest;
import com.taivs.socialmedia.dtos.request.StoryTextCreationRequest;
import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.StoryResponse;
import com.taivs.socialmedia.services.StoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/stories")
@RequiredArgsConstructor
public class StoryController {

    private final StoryService storyService;

    @PostMapping
    public ApiResponse<StoryResponse> createStory(@RequestBody @Valid StoryCreationRequest request) {
        return ApiResponse.<StoryResponse>builder()
                .result(storyService.createStory(request))
                .message("Story created successfully")
                .build();
    }

    /**
     * Create TEXT story (no file upload required).
     */
    @PostMapping("/text")
    public ApiResponse<StoryResponse> createTextStory(@RequestBody @Valid StoryTextCreationRequest request) {
        return ApiResponse.<StoryResponse>builder()
                .result(storyService.createTextStory(request))
                .message("Story created successfully")
                .build();
    }

    @GetMapping
    public ApiResponse<List<StoryResponse>> getActiveStories() {
        return ApiResponse.<List<StoryResponse>>builder()
                .result(storyService.getActiveStories())
                .build();
    }

    @GetMapping("/{storyId}")
    public ApiResponse<StoryResponse> getStoryById(@PathVariable UUID storyId) {
        return ApiResponse.<StoryResponse>builder()
                .result(storyService.getStoryById(storyId))
                .build();
    }
}
