package com.taivs.socialmedia.models;

import com.taivs.socialmedia.enums.PostType;
import com.taivs.socialmedia.enums.VisibilityPost;
import jakarta.persistence.*;
import lombok.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "post", indexes = {
        @Index(name = "idx_post_author", columnList = "user_id"),
        @Index(name = "idx_post_created", columnList = "created_at"),
        @Index(name = "idx_post_visibility", columnList = "visibility")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Post extends BaseEntity {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User author;

    @Column(columnDefinition = "TEXT")
    private String content;

    @ManyToMany
    @JoinTable(name = "post_files", joinColumns = @JoinColumn(name = "post_id"), inverseJoinColumns = @JoinColumn(name = "file_id"))
    @OrderColumn(name = "file_order")
    @Builder.Default
    private List<FileEntity> files = new ArrayList<>();

    @Column(nullable = false)
    @Builder.Default
    private Integer likesCount = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer commentsCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private VisibilityPost visibility = VisibilityPost.PUBLIC;

    @Transient
    private Double recommendationScore;

    public PostType getPostType() {
        if (files == null || files.isEmpty())
            return PostType.TEXT;

        boolean hasImage = files.stream()
                .anyMatch(f -> f.getContentType() != null && f.getContentType().startsWith("image/"));
        boolean hasVideo = files.stream()
                .anyMatch(f -> f.getContentType() != null && f.getContentType().startsWith("video/"));

        if (hasImage && hasVideo)
            return PostType.MIXED;
        if (hasImage)
            return PostType.IMAGE;
        if (hasVideo)
            return PostType.VIDEO;
        return PostType.TEXT;
    }
}
