package com.taivs.socialmedia.scheduler;

import com.taivs.socialmedia.services.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RecommendationScheduler {
    
    private final RecommendationService recommendationService;
    
    /**
     * Update recommendation scores every hour
     * This task runs asynchronously and doesn't block the main application
     */
    @Scheduled(fixedDelay = 3600000, initialDelay = 300000) // 1 hour, with 5 minute initial delay
    public void updateRecommendationScores() {
        log.info("Starting scheduled recommendation score update");
        try {
            recommendationService.updateAllRecommendationScores();
            log.info("Recommendation score update completed successfully");
        } catch (Exception e) {
            log.error("Error during recommendation score update", e);
        }
    }
    
    /**
     * Update recommendation scores on a cron schedule (every day at 2 AM)
     */
    @Scheduled(cron = "0 0 2 * * *")
    public void dailyRecommendationScoreUpdate() {
        log.info("Starting daily recommendation score update (cron)");
        try {
            recommendationService.updateAllRecommendationScores();
            log.info("Daily recommendation score update completed");
        } catch (Exception e) {
            log.error("Error during daily recommendation score update", e);
        }
    }
}
