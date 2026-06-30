package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageAttachment {
    
    @NotBlank(message = "Attachment type is required")
    private String type; // POST_LINK, IMAGE, FILE, VIDEO
    
    private String url;
    
    @JsonProperty("reference_id")
    private UUID referenceId; // For POST_LINK, etc.
    
    @JsonProperty("post_url")
    private String postUrl; // For POST_LINK
    
    @JsonProperty("post_id")
    private String postId; // For POST_LINK (String for JSON compatibility)
}
