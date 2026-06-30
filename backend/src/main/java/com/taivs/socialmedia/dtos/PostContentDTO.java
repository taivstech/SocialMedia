package com.taivs.socialmedia.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * DTO cho content của Post
 * Content có thể là:
 * - Media (ảnh/video)
 * - null (chỉ có caption)
 * Trường hợp share post thì dùng sharedPost field trong Post entity
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostContentDTO {
    
    /**
     * Type của content:
     * - TEXT_ONLY: chỉ có caption
     * - SINGLE_MEDIA: 1 ảnh/video
     * - ALBUM: nhiều ảnh/video (parent post)
     */
    private ContentType type;
    
    /**
     * List các media items (ảnh/video)
     * - SINGLE_MEDIA: 1 item
     * - ALBUM: nhiều items (trong parent post)
     */
    @JsonProperty("media_items")
    private List<MediaItem> mediaItems;
    
    public enum ContentType {
        TEXT_ONLY,      // Post chỉ có caption
        SINGLE_MEDIA,   // Post với 1 ảnh/video
        ALBUM          // Post album (parent) với nhiều ảnh
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MediaItem {
        @JsonProperty("file_id")
        private UUID fileId;        // ID của file trong FileEntity
        private String url;         // URL để truy cập file
        private String type;        // IMAGE, VIDEO
        private String caption;     // Caption riêng cho từng media (optional)
        private Integer width;      // Kích thước ảnh/video
        private Integer height;
        @JsonProperty("size_bytes")
        private Long sizeBytes;
        
        /**
         * Nếu post có nhiều ảnh, mỗi ảnh như một "sub-post"
         * Order để sắp xếp thứ tự hiển thị
         */
        private Integer order;
    }
}

