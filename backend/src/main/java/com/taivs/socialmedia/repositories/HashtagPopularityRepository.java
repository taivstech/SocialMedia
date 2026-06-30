package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.HashtagPopularity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HashtagPopularityRepository extends JpaRepository<HashtagPopularity, String> {

    @Query("SELECT h FROM HashtagPopularity h ORDER BY h.engagementScore DESC")
    List<HashtagPopularity> findTopTrending(org.springframework.data.domain.Pageable pageable);

    @Modifying
    @Query(value = "INSERT INTO hashtag_popularity (hashtag, usage_count, engagement_score, last_updated) " +
                   "VALUES (:hashtag, 1, 0, NOW()) " +
                   "ON CONFLICT (hashtag) DO UPDATE SET usage_count = hashtag_popularity.usage_count + 1, last_updated = NOW()",
           nativeQuery = true)
    void upsertHashtag(@Param("hashtag") String hashtag);
}
