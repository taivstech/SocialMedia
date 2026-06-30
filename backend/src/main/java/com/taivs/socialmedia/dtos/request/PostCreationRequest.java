package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taivs.socialmedia.enums.VisibilityPost;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostCreationRequest {

    @Size(max = 5000, message = "Content must not exceed 5000 characters")
    private String content;

    @JsonProperty("image_file_ids")
    private List<String> imageFileIds;

    @JsonProperty("video_file_ids")
    private List<String> videoFileIds;

    private VisibilityPost visibility;
}
