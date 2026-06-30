package com.taivs.socialmedia.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileResponse {
    private UUID id;
    @JsonProperty("original_file_name")
    private String originalFileName;
    private String url;
    @JsonProperty("content_type")
    private String contentType;
    @JsonProperty("size_bytes")
    private Long sizeBytes;
    @JsonProperty("created_at")
    private Instant createdAt;
}

