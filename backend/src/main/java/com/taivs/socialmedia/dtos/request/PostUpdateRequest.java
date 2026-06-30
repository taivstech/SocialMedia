package com.taivs.socialmedia.dtos.request;

import com.taivs.socialmedia.enums.VisibilityPost;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostUpdateRequest {
    private String content;
    private VisibilityPost visibility;
    private List<String> imageFileIds; // New file IDs to add
    private List<String> videoFileIds; // New file IDs to add
    private List<java.util.UUID> removeFileIds; // Existing file IDs to remove
}
