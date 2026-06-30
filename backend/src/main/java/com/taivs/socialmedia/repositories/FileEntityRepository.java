package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.FileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FileEntityRepository extends JpaRepository<FileEntity, UUID> {
    Optional<FileEntity> findByFilename(String filename);
    
    /**
     * Find orphaned files (uploaded but not used in any post)
     * - is_used = FALSE
     * - created_at < cutoffTime
     */
    @Query("SELECT f FROM FileEntity f WHERE f.isUsed = false AND f.createdAt < :cutoffTime")
    List<FileEntity> findOrphanedFiles(@Param("cutoffTime") Instant cutoffTime);
}

