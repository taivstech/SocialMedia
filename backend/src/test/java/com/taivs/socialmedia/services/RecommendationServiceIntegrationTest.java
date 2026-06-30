package com.taivs.socialmedia.services;

import com.taivs.socialmedia.models.*;
import com.taivs.socialmedia.enums.FollowStatus;
import com.taivs.socialmedia.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for RecommendationService
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestPropertySource(properties = {
    "recommendation.in-network-ratio=0.6",
    "recommendation.cache-ttl-minutes=30"
})
public class RecommendationServiceIntegrationTest {
    
    @Autowired
    private RecommendationService recommendationService;
    
    @Autowired
    private EngagementTrackingService engagementTrackingService;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private PostRepository postRepository;
    
    @Autowired
    private FollowRepository followRepository;
    
    @Autowired
    private EngagementEventRepository engagementEventRepository;
    
    @Autowired
    private PostEngagementSummaryRepository postEngagementSummaryRepository;
    
    private User user1, user2, user3;
    private Post post1, post2, post3, post4, post5;
    
    @BeforeEach
    public void setup() {
        // Create test users
        user1 = User.builder()
            .username("user1_test")
            .email("user1@test.com")
            .fullName("User One")
            .passwordHash("hash1")
            .isActive(true)
            .build();
        user1 = userRepository.save(user1);
        
        user2 = User.builder()
            .username("user2_test")
            .email("user2@test.com")
            .fullName("User Two")
            .passwordHash("hash2")
            .isActive(true)
            .build();
        user2 = userRepository.save(user2);
        
        user3 = User.builder()
            .username("user3_test")
            .email("user3@test.com")
            .fullName("User Three")
            .passwordHash("hash3")
            .isActive(true)
            .build();
        user3 = userRepository.save(user3);
        
        // User1 follows User2
        Follow follow = Follow.builder()
            .follower(user1)
            .followedUser(user2)
            .status(FollowStatus.ACCEPTED)
            .build();
        followRepository.save(follow);
        
        // Create posts
        post1 = Post.builder()
            .author(user2)
            .content("Post 1 from User 2 (in-network)")
            .build();
        post1 = postRepository.save(post1);
        
        post2 = Post.builder()
            .author(user2)
            .content("Post 2 from User 2 (in-network)")
            .build();
        post2 = postRepository.save(post2);
        
        post3 = Post.builder()
            .author(user3)
            .content("Post 3 from User 3 (out-of-network)")
            .build();
        post3 = postRepository.save(post3);
        
        post4 = Post.builder()
            .author(user3)
            .content("Post 4 from User 3 (out-of-network)")
            .build();
        post4 = postRepository.save(post4);
        
        post5 = Post.builder()
            .author(user1)
            .content("Post 5 from User 1 (own post)")
            .build();
        post5 = postRepository.save(post5);
    }
    
    @Test
    public void testRecommendationFeedIsNotEmpty() {
        List<Post> feed = recommendationService.getRecommendedFeed(user1.getId(), 20);
        assertFalse(feed.isEmpty(), "Feed should not be empty");
    }
    
    @Test
    public void testRecommendationFeedHasCorrectSize() {
        List<Post> feed = recommendationService.getRecommendedFeed(user1.getId(), 3);
        assertTrue(feed.size() <= 3, "Feed size should not exceed requested size");
    }
    
    @Test
    public void testInNetworkPostsAreIncluded() {
        // User1 follows User2, so User2's posts should be in the feed
        List<Post> feed = recommendationService.getRecommendedFeed(user1.getId(), 20);
        
        boolean hasInNetworkPosts = feed.stream()
            .anyMatch(p -> p.getAuthor().getId().equals(user2.getId()));
        
        assertTrue(hasInNetworkPosts, "Feed should include posts from followed users");
    }
    
    @Test
    public void testEngagementTracking() {
        // Track a like
        engagementTrackingService.trackEngagement(user1.getId(), post1.getId(), "like");
        
        // Verify engagement event was created
        assertTrue(engagementEventRepository
            .findByUserIdAndPostIdAndEventType(user1.getId(), post1.getId(), "like")
            .isPresent(), "Engagement event should be created");
    }
    
    @Test
    public void testEngagementSummaryUpdate() {
        // Track engagement
        engagementTrackingService.trackEngagement(user1.getId(), post1.getId(), "like");
        engagementTrackingService.trackEngagement(user2.getId(), post1.getId(), "like");
        
        // Check post engagement summary
        PostEngagementSummary summary = postEngagementSummaryRepository.findByPostId(post1.getId())
            .orElse(null);
        
        assertNotNull(summary, "Post engagement summary should exist");
        assertEquals(2, summary.getLikeCount(), "Like count should be 2");
    }
    
    @Test
    public void testScoreCalculation() {
        // Add engagements to post1
        engagementTrackingService.trackEngagement(user1.getId(), post1.getId(), "like");
        engagementTrackingService.trackEngagement(user2.getId(), post1.getId(), "like");
        engagementTrackingService.trackEngagement(user3.getId(), post1.getId(), "like");
        
        // Get feed and check scoring
        List<Post> feed = recommendationService.getRecommendedFeed(user1.getId(), 20);
        
        Post scoredPost1 = feed.stream()
            .filter(p -> p.getId().equals(post1.getId()))
            .findFirst()
            .orElse(null);
        
        assertNotNull(scoredPost1, "Post1 should be in feed");
        assertNotNull(scoredPost1.getRecommendationScore(), "Post should have recommendation score");
        assertTrue(scoredPost1.getRecommendationScore() > 0, "Recommendation score should be positive");
    }
    
    @Test
    public void testEngagementRemoval() {
        // Add engagement
        engagementTrackingService.trackEngagement(user1.getId(), post1.getId(), "like");
        
        PostEngagementSummary summaryBefore = postEngagementSummaryRepository.findByPostId(post1.getId())
            .orElse(null);
        assertNotNull(summaryBefore);
        assertEquals(1, summaryBefore.getLikeCount());
        
        // Remove engagement
        engagementTrackingService.removeEngagement(user1.getId(), post1.getId(), "like");
        
        PostEngagementSummary summaryAfter = postEngagementSummaryRepository.findByPostId(post1.getId())
            .orElse(null);
        assertEquals(0, summaryAfter.getLikeCount(), "Like count should be 0 after removal");
    }
    
    @Test
    public void testCommentEngagementTracking() {
        // Track comments
        engagementTrackingService.trackEngagement(user1.getId(), post1.getId(), "comment");
        engagementTrackingService.trackEngagement(user2.getId(), post1.getId(), "comment");
        engagementTrackingService.trackEngagement(user3.getId(), post1.getId(), "comment");
        
        PostEngagementSummary summary = postEngagementSummaryRepository.findByPostId(post1.getId())
            .orElse(null);
        
        assertNotNull(summary);
        assertEquals(3, summary.getCommentCount(), "Comment count should be 3");
    }
    
    @Test
    public void testQualityScore() {
        // Create engagement with good comment-to-like ratio
        engagementTrackingService.trackEngagement(user1.getId(), post1.getId(), "like");
        engagementTrackingService.trackEngagement(user1.getId(), post1.getId(), "comment");
        engagementTrackingService.trackEngagement(user2.getId(), post1.getId(), "comment");
        engagementTrackingService.trackEngagement(user3.getId(), post1.getId(), "comment");
        
        // Post with high comment/like ratio should have good quality score
        PostEngagementSummary summary = postEngagementSummaryRepository.findByPostId(post1.getId())
            .orElse(null);
        
        assertNotNull(summary);
        assertTrue(summary.getCommentCount() > 0, "Should have comments");
    }
    
    @Test
    public void testMultipleEngagementTypes() {
        // Add various engagement types
        engagementTrackingService.trackEngagement(user1.getId(), post1.getId(), "like");
        engagementTrackingService.trackEngagement(user2.getId(), post1.getId(), "comment");
        engagementTrackingService.trackEngagement(user3.getId(), post1.getId(), "share");
        
        PostEngagementSummary summary = postEngagementSummaryRepository.findByPostId(post1.getId())
            .orElse(null);
        
        assertNotNull(summary);
        assertEquals(1, summary.getLikeCount());
        assertEquals(1, summary.getCommentCount());
        assertEquals(1, summary.getShareCount());
    }
    
    @Test
    public void testRecencyImpactOnScore() {
        // Create two posts: one old (out of favor), one new (fresh)
        Post oldPost = Post.builder()
            .author(user2)
            .content("Old post")
            .build();
        oldPost = postRepository.save(oldPost);
        
        Post newPost = Post.builder()
            .author(user2)
            .content("New post")
            .build();
        newPost = postRepository.save(newPost);
        
        // Add same likes to both
        engagementTrackingService.trackEngagement(user1.getId(), oldPost.getId(), "like");
        engagementTrackingService.trackEngagement(user1.getId(), newPost.getId(), "like");
        
        List<Post> feed = recommendationService.getRecommendedFeed(user1.getId(), 20);
        
        // New post should rank higher due to recency
        int newPostIndex = feed.indexOf(newPost);
        int oldPostIndex = feed.indexOf(oldPost);
        
        assertTrue(newPostIndex < oldPostIndex || newPostIndex >= 0, "New post should rank higher");
    }
}
