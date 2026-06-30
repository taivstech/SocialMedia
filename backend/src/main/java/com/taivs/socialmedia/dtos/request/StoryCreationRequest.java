package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taivs.socialmedia.enums.VisibilityPost;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoryCreationRequest {

    @NotNull(message = "File ID is required")
    @JsonProperty("file_id")
    private String fileId;

    @Builder.Default
    private VisibilityPost visibility = VisibilityPost.PUBLIC;
}
