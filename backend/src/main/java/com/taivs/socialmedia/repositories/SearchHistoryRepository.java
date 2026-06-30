package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SearchHistoryRepository extends JpaRepository<SearchHistory, UUID> {

    @Query(value = "SELECT DISTINCT sh.search_query FROM search_history sh WHERE sh.user_id = :userId ORDER BY MAX(sh.created_at) DESC LIMIT :limit",
           nativeQuery = true)
    List<String> findRecentSearchQueriesByUserId(@Param("userId") UUID userId, @Param("limit") int limit);

    @Query(value = "SELECT sh.search_query, COUNT(*) as cnt FROM search_history sh WHERE sh.user_id = :userId GROUP BY sh.search_query ORDER BY cnt DESC LIMIT :limit",
           nativeQuery = true)
    List<Object[]> findTopSearchQueriesByUserId(@Param("userId") UUID userId, @Param("limit") int limit);
}
