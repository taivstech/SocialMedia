package com.taivs.socialmedia.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileInfo {
    private String id;
    private String name;
    @JsonProperty("content_type")
    private String contentType;
    private Long size;
    private String path;
    private String url;
    @JsonProperty("md5_check_sum")
    private String md5CheckSum;
}
