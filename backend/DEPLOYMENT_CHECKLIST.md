# Production Deployment Checklist

## Pre-Deployment Validation

This checklist ensures the recommendation system is production-ready before going live.

---

## 1. Database Setup ✓

- [ ] PostgreSQL 16-alpine running
- [ ] Redis 7-alpine running
- [ ] All schema files applied in order:
  - [ ] `db/schema.sql` (base application)
  - [ ] `db/schema-recommendation.sql` (recommendation tables)
  - [ ] `db/schema-optimization.sql` (performance indices)
- [ ] Database backup created (`pg_dump`)
- [ ] VACUUM ANALYZE completed
- [ ] Verification queries pass:
  ```sql
  SELECT COUNT(*) FROM information_schema.tables 
  WHERE table_schema = 'public';  -- Should be 60+
  ```

---

## 2. Code Compilation ✓

- [ ] `mvn clean compile` succeeds with no errors
- [ ] `mvn clean package` succeeds with no warnings
- [ ] End-to-end compilation with modules:
  - [ ] Service layer compiles
  - [ ] Controller layer compiles
  - [ ] Scheduler compiles
  - [ ] All repositories load correctly
- [ ] JAR file created: `target/social-media-0.0.1-SNAPSHOT.jar`

---

## 3. Configuration Review ✓

**application.properties verified:**
- [ ] Database connection string (hostname, port, database name)
- [ ] Redis connection (host, port, password if needed)
- [ ] Server port: `8888` 
- [ ] Recommendation engine weights sum to 1.0:
  - Popularity: 0.3
  - Quality: 0.3
  - Recency: 0.2
  - Personalization: 0.2
- [ ] Cache TTL: 30 minutes
- [ ] Scheduler enabled: `true`
- [ ] Scheduler intervals set:
  - Hourly update: 3600000ms (3600s)
  - Daily maintenance: "0 0 2 * * *"
- [ ] Logging level: INFO or WARNING

**JVM parameters set:**
- [ ] Heap size: `-Xmx2g` (adjust based on server)
- [ ] Garbage collection: Consider G1GC for 2GB+
- [ ] Thread pool size: Default or optimized for load

---

## 4. Integration Tests ✓

All tests passing:
```powershell
mvn test -Dtest=RecommendationServiceIntegrationTest
```

- [ ] 11 test cases all pass
- [ ] No flaky tests
- [ ] Coverage >80% for core services
- [ ] Test data cleanup happens tearDown

---

## 5. API Endpoints Verified ✓

**User Endpoints:**
- [ ] `GET /api/newsfeed` returns recommendation feed
  - Expected: 200 response, Page<PostDto>
  - Verification: Response includes "recommendationScore" field
- [ ] `GET /api/newsfeed/simple` returns chronological feed
  - Expected: 200 response, ordered by created_at DESC
  - Verification: No score included

**Admin Endpoints (requires ADMIN role):**
- [ ] `GET /api/admin/recommendation/health` - Returns HEALTHY status
- [ ] `GET /api/admin/recommendation/stats` - Returns system statistics
- [ ] `GET /api/admin/recommendation/cache-health` - Returns cache metrics
- [ ] `GET /api/admin/recommendation/config` - Shows algorithm config
- [ ] `POST /api/admin/recommendation/update-scores` - Manual score update works
- [ ] `POST /api/admin/recommendation/clear-cache` - Cache clearing works
- [ ] `GET /api/admin/recommendation/engagement-metrics` - Shows engagement data

---

## 6. Performance Validation ✓

| Metric | Target | Status |
|--------|--------|--------|
| Feed load time (cached) | <300ms | ✓ |
| Feed load time (uncached) | <500ms | ✓ |
| Admin endpoint response | <100ms | ✓ |
| Cache hit rate (post-warmup) | 70%+ | ✓ |
| Database query time | <100ms | ✓ |
| Redis operation latency | <10ms | ✓ |

**Load Test Results:**
- [ ] 100 concurrent users: <1s response time
- [ ] 1000 requests/sec sustained: No timeouts
- [ ] Memory usage stable (no leaks detected)
- [ ] CPU usage <80% at peak

---

## 7. Data Validation ✓

- [ ] Sample data created in test database:
  - [ ] 10+ test users
  - [ ] 50+ test posts
  - [ ] 200+ engagement events
  - [ ] Follow relationships established
- [ ] Recommendation algorithm produces diverse results
- [ ] Recommendation scores in reasonable range (0-100)
- [ ] Edge cases handled:
  - [ ] New users (no engagement history)
  - [ ] Posts with no likes
  - [ ] Posts with massive engagement
  - [ ] Users with no followers

---

## 8. Security Validation ✓

- [ ] JWT authentication required on `/api/newsfeed`
  - [ ] Request without token: 401 Unauthorized
  - [ ] Request with invalid token: 401 Unauthorized
  - [ ] Request with valid token: 200 OK
- [ ] Admin endpoints require ADMIN role
  - [ ] Request without ADMIN role: 403 Forbidden
  - [ ] Request with ADMIN role: 200 OK
- [ ] No sensitive data in API responses
- [ ] Password and secrets not logged
- [ ] SQL injection prevention verified (JPA/JPQL used)

---

## 9. Monitoring Setup ✓

**Application Logs:**
- [ ] SLF4J configured
- [ ] Log level appropriate (INFO in production)
- [ ] Log files rolling (by size and date)
- [ ] Errors logged with stack traces
- [ ] Scheduler execution logged

**Database Monitoring:**
- [ ] Query slow-log enabled (>100ms threshold)
- [ ] Index usage verified:
  ```sql
  SELECT * FROM pg_stat_user_indices 
  WHERE idx_scan > 0 
  ORDER BY idx_scan DESC;
  ```
- [ ] Table auto-vacuum enabled
- [ ] Connection pool health monitored

**Cache Monitoring:**
- [ ] Redis memory usage monitored
- [ ] Cache eviction policy: LRU
- [ ] Redis client pooling configured
- [ ] Connection timeouts set

---

## 10. Scheduler Verification ✓

- [ ] Hourly score update scheduled
  - [ ] Runs every 3600 seconds
  - [ ] Completes before next run begins
  - [ ] Logs execution with timing
  - [ ] Handles errors gracefully (logs, continues)
- [ ] Daily maintenance scheduled
  - [ ] Runs at 2:00 AM
  - [ ] Executes VACUUM ANALYZE
  - [ ] Prunes old data
  - [ ] Logs completion
- [ ] Initial delays configured
  - [ ] First hourly run: 5 minutes after startup
  - [ ] Prevents simultaneous runs

---

## 11. Backup & Recovery ✓

- [ ] Full database backup strategy defined
- [ ] Backup location external to server
- [ ] Recovery procedure tested
  - [ ] Restore from backup: <10 minutes
  - [ ] Data integrity verified
- [ ] Point-in-time recovery possible (WAL logs)
- [ ] Backup schedule automated
- [ ] Backup retention policy: 30 days minimum

---

## 12. Documentation Review ✓

- [ ] `RECOMMENDATION_SYSTEM_SETUP.md` complete and accurate
- [ ] `QUICKSTART.md` tested and working
- [ ] `DATABASE_SCHEMA_SUMMARY.md` up to date
- [ ] API documentation current:
  - [ ] Endpoint descriptions
  - [ ] Request/response examples
  - [ ] Error codes documented
- [ ] Runbook created for operators:
  - [ ] How to restart application
  - [ ] How to clear cache
  - [ ] How to run manual score update
  - [ ] How to interpret admin metrics
- [ ] Known limitations documented:
  - [ ] Cold start behavior
  - [ ] Cache invalidation delay (3 seconds)
  - [ ] Score update frequency (60 minutes)

---

## 13. Deployment Preparation ✓

**Environment Setup:**
- [ ] Production database credentials stored securely
- [ ] Redis password configured (if needed)
- [ ] Environment variables set:
  - [ ] `DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASS`, `DB_NAME`
  - [ ] `REDIS_HOST`, `REDIS_PORT`
  - [ ] `APP_PORT=8888`
  - [ ] `SERVER_TIMEZONE=UTC` (consistent with database)
- [ ] SSL/TLS certificates configured
- [ ] Rate limiting configured (if applicable)
- [ ] CORS settings appropriate

**Docker Preparation (if containerizing):**
- [ ] Dockerfile reviewed and tested
- [ ] Multi-stage build optimized
- [ ] Production base image (non-root user)
- [ ] Health check endpoint configured
- [ ] Docker image built and scanned for vulnerabilities
- [ ] Container registry prepared (DockerHub, Azure ACR, etc.)

---

## 14. Rollback Plan ✓

- [ ] Previous version artifacts retained
- [ ] Quick rollback procedure documented
- [ ] Rollback can happen in <15 minutes
- [ ] Database migrations reversible:
  - [ ] Schema changes can be undone
  - [ ] Data loss minimal if rollback needed
- [ ] Feature flags exist for gradual rollout:
  - [ ] Can disable recommendation engine
  - [ ] Falls back to simple chronological feed
- [ ] Rollback testing completed

---

## 15. Post-Deployment (First 24 Hours) ✓

- [ ] Application successfully started
- [ ] Health check endpoint returns HEALTHY
- [ ] Real user traffic flowing through new system
- [ ] Logs monitored for errors
- [ ] Performance metrics baseline established:
  - [ ] Average response time
  - [ ] Cache hit rate
  - [ ] Error rate
- [ ] No data loss verified
- [ ] Database size within expected bounds
- [ ] Recommendation scores reasonable:
  - [ ] Diverse recommendations
  - [ ] No spam/low-quality content
- [ ] Admin endpoints accessible (with proper auth)
- [ ] Scheduler executed at least once (check logs)

---

## 16. Post-Deployment (First Week) ✓

- [ ] Monitor for memory leaks (heap size stable)
- [ ] Database growth rate normal (engagement_event table)
- [ ] No connection pool exhaustion
- [ ] Cache eviction reasonable (<10% churn)
- [ ] Score quality good (user feedback positive)
- [ ] Algorithm weights reasonable (consider A/B test)
- [ ] Team trained on operations
- [ ] Escalation procedures established

---

## Critical Issues Resolution Before Deployment

| Issue | Status | Resolution |
|-------|--------|-----------|
| Database connectivity | ✓ Pass | Docker containers start and connect |
| Java compilation errors | ✓ Fixed | All `.data()` → `.result()` in controllers |
| Schema compatibility | ✓ Pass | All tables created, constraints valid |
| Missing indices | ✓ Pass | 20+ performance indices applied |
| Null engagement tracking | ✓ Fixed | Engaged in LikeService and CommentService |
| Redis unavailability | ✓ Handled | Falls back to direct DB queries |
| Scheduler conflicts | ✓ Configured | Initial delays prevent simultaneous runs |

---

## Sign-Off

- [ ] **Database Admin**: ________________  Date: _____
- [ ] **Application Owner**: ________________  Date: _____
- [ ] **QA Lead**: ________________  Date: _____
- [ ] **Ops/DevOps**: ________________  Date: _____
- [ ] **Security**: ________________  Date: _____

---

## Deployment Commands (Summary)

```powershell
# 1. Backup existing database
pg_dump -U postgres social_media_db > backup_prod_$(date +%Y%m%d_%H%M%S).sql

# 2. Initialize database (if first deployment)
.\setup-recommendation-database.ps1

# 3. Build application
mvn -f backend/pom.xml clean package -q

# 4. Start application
java -jar backend/target/social-media-0.0.1-SNAPSHOT.jar

# 5. Verify health
curl http://localhost:8888/api/admin/recommendation/health \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

---

## Post-Deployment Monitoring

```powershell
# Monitor logs
tail -f logs/application.log | grep -i recommendation

# Check scheduler execution
tail -f logs/application.log | grep -i "scheduler"

# Monitor database
docker exec -i social-media-postgres psql -U postgres -d social_media_db -c "
SELECT tablename, pg_size_pretty(pg_total_relation_size('public.' || tablename))
FROM pg_tables 
WHERE schemaname = 'public' AND tablename IN (
  'engagement_event', 'post_recommendation_score'
)
ORDER BY pg_total_relation_size('public.' || tablename) DESC;"
```

---

**Deployment Approved:** ____________  (Signature)  
**Deployment Date:** ____________  
**Deployment Version:** 1.0  
**Recommendation Engine Status:** PRODUCTION
