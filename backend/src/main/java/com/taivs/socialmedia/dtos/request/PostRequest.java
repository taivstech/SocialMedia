package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.taivs.socialmedia.enums.VisibilityPost;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostRequest {

    @Size(max = 5000, message = "Content must not exceed 5000 characters")
    private String content;

    @JsonProperty("image_urls")
    @JsonAlias({ "imageUrls", "images" })
    private List<String> imageUrls;

    @JsonProperty("image_file_ids")
    @JsonAlias({ "imageFileIds", "image_ids" })
    private List<String> imageFileIds;

    @JsonProperty("video_urls")
    @JsonAlias({ "videoUrls", "videos" })
    private List<String> videoUrls;

    @JsonProperty("video_file_ids")
    @JsonAlias({ "videoFileIds", "video_ids" })
    private List<String> videoFileIds;

    private VisibilityPost visibility;
}
