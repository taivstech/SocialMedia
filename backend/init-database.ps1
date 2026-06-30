#!/usr/bin/env pwsh

<#
.SYNOPSIS
    Comprehensive Database Initialization Script for Recommendation System
    
.DESCRIPTION
    This script initializes PostgreSQL database with all necessary tables for:
    - Base application schema
    - Recommendation system tables
    - Performance optimization indices
    
    Run this script to complete database setup after Docker containers are running.

.EXAMPLE
    .\init-database.ps1
    
.NOTES
    Prerequisites:
    - Docker containers must be running (docker-compose up -d)
    - PostgreSQL container: social-media-postgres
    - Change directory to backend folder before running
#>

param(
    [string]$DbHost = "localhost",
    [string]$DbPort = "5432",
    [string]$DbName = "social_media_db",
    [string]$DbUser = "postgres",
    [string]$DbPassword = "taiteasicale"
)

$ErrorActionPreference = "Stop"

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "🚀 Database Initialization - Recommendation System" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

# Function to execute SQL via docker
function Execute-Sql {
    param(
        [string]$SqlFile,
        [string]$Description
    )
    
    Write-Host "Step: $Description..." -ForegroundColor Yellow
    
    if (-not (Test-Path $SqlFile)) {
        throw "SQL file not found: $SqlFile"
    }
    
    try {
        $SqlContent = Get-Content $SqlFile
        $SqlContent | docker exec -i social-media-postgres psql -U $DbUser -d $DbName -q
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "✅ $Description - SUCCESS`n" -ForegroundColor Green
            return $true
        } else {
            throw "SQL execution failed with exit code: $LASTEXITCODE"
        }
    } catch {
        Write-Host "❌ Error: $_`n" -ForegroundColor Red
        throw $_
    }
}

# Step 1: Verify Docker Container
Write-Host "Step 1: Verifying Docker container..." -ForegroundColor Yellow

$containerStatus = docker ps --filter "name=social-media-postgres" --format "{{.State}}"

if ($containerStatus -ne "running") {
    Write-Host "❌ PostgreSQL container is not running`n" -ForegroundColor Red
    Write-Host "Please run: docker-compose up -d`n" -ForegroundColor Yellow
    exit 1
}

Write-Host "✅ Container is running`n" -ForegroundColor Green

# Step 2: Test database connection
Write-Host "Step 2: Testing database connection..." -ForegroundColor Yellow

try {
    $testResult = docker exec social-media-postgres psql -U $DbUser -d $DbName -c "SELECT 1" 2>&1 | Select-String -Pattern "1"
    Write-Host "✅ Connection successful`n" -ForegroundColor Green
} catch {
    Write-Host "❌ Cannot connect to database`n" -ForegroundColor Red
    exit 1
}

# Step 3: Apply base schema
Write-Host "Step 3: Applying base schema..." -ForegroundColor Cyan
Execute-Sql "db\schema.sql" "Base application tables"

# Step 4: Apply recommendation system schema
Write-Host "Step 4: Applying recommendation system schema..." -ForegroundColor Cyan
Execute-Sql "db\schema-recommendation.sql" "Recommendation system tables"

# Step 5: Apply performance optimization indices
Write-Host "Step 5: Applying performance optimizations..." -ForegroundColor Cyan
Execute-Sql "db\schema-optimization.sql" "Database indices and optimization"

# Step 6: Verify all tables
Write-Host "Step 6: Verifying database schema..." -ForegroundColor Yellow

$tableQuery = @"
SELECT COUNT(*) as table_count
FROM information_schema.tables
WHERE table_schema = 'public'
AND table_name NOT LIKE 'pg_%';
"@

try {
    $result = docker exec -i social-media-postgres psql -U $DbUser -d $DbName -t -c $tableQuery
    $tableCount = [int]($result.Trim() -split '\s+')[0]
    
    Write-Host "✅ Database verification:
   - Total tables created: $tableCount
   - Expected minimum: 25 tables" -ForegroundColor Green
    
    if ($tableCount -lt 25) {
        Write-Host "⚠️  Warning: Fewer tables than expected. Check schema files." -ForegroundColor Yellow
    } else {
        Write-Host "✅ All expected tables are present`n" -ForegroundColor Green
    }
} catch {
    Write-Host "⚠️  Could not verify table count: $_`n" -ForegroundColor Yellow
}

# Step 7: Show database statistics
Write-Host "Step 7: Database statistics..." -ForegroundColor Yellow

$statsQuery = @"
SELECT 
    schemaname,
    tablename,
    pg_size_pretty(pg_total_relation_size(schemaname||'.'||tablename)) AS size
FROM pg_tables
WHERE schemaname = 'public'
ORDER BY pg_total_relation_size(schemaname||'.'||tablename) DESC
LIMIT 15;
"@

Write-Host "`nTop 15 tables by size:`n" -ForegroundColor Gray
docker exec -i social-media-postgres psql -U $DbUser -d $DbName -c $statsQuery | Select-Object -Skip 2

# Step 8: Verify recommendation tables
Write-Host "`nVerifying recommendation system tables:" -ForegroundColor Yellow

$recommendationTables = @(
    'engagement_event',
    'post_recommendation_score',
    'user_engagement_summary',
    'post_engagement_summary',
    'hashtag_popularity'
)

foreach ($table in $recommendationTables) {
    $checkQuery = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_name = '$table';"
    $exists = docker exec -i social-media-postgres psql -U $DbUser -d $DbName -t -c $checkQuery
    
    if ([int]$exists.Trim() -gt 0) {
        Write-Host "  ✅ $table" -ForegroundColor Green
    } else {
        Write-Host "  ❌ $table (missing)" -ForegroundColor Red
    }
}

# Final summary
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "✅ DATABASE INITIALIZATION COMPLETE!" -ForegroundColor Green
Write-Host "========================================`n" -ForegroundColor Cyan

Write-Host "📋 Next Steps:

1. Build the application:
   mvn clean package -DskipTests

2. Start the Spring Boot application:
   mvn spring-boot:run

3. Access the application:
   - API: http://localhost:8888/api
   - Swagger UI: http://localhost:8888/api/swagger-ui.html

4. Test recommendation endpoints:
   GET http://localhost:8888/api/newsfeed?page=0&size=20

5. Admin endpoints (requires ADMIN role):
   GET http://localhost:8888/api/admin/recommendation/health
   POST http://localhost:8888/api/admin/recommendation/update-scores
   GET http://localhost:8888/api/admin/recommendation/config

📊 Database Details:
   - Host: $DbHost
   - Port: $DbPort
   - Database: $DbName
   - User: $DbUser

💾 To verify in Docker:
   docker exec -it social-media-postgres psql -U $DbUser -d $DbName

⚡ To monitor PostgreSQL logs:
   docker logs -f social-media-postgres

🔄 To reset database (DANGEROUS):
   docker exec social-media-postgres dropdb -U $DbUser -f $DbName
   docker exec social-media-postgres createdb -U $DbUser $DbName
   Then re-run this script

" -ForegroundColor White

Write-Host "✨ Setup complete! You're ready to develop.`n" -ForegroundColor Green
