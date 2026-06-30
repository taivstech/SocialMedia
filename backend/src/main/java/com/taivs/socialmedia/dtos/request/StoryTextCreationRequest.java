package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taivs.socialmedia.enums.VisibilityPost;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoryTextCreationRequest {

    @NotBlank(message = "Text is required")
    private String text;

    /**
     * Optional background color in hex, e.g. "#4f46e5"
     */
    @JsonProperty("background")
    private String background;

    @Builder.Default
    private VisibilityPost visibility = VisibilityPost.PUBLIC;
}

