# Python Recommendation Service for Social Media

A FastAPI microservice that provides content-based recommendation using TF-IDF + Cosine Similarity.

## Architecture
- **Backend Java** → calls `/recommend/{userId}` REST API
- **Python service** → reads PostgreSQL (read-only), computes TF-IDF vectors, returns post recommendations
- **Signals used**: post content, hashtags, user likes, comments, views, search history

## Setup
```bash
cd recommendation-service
pip install -r requirements.txt
```

## Run
```bash
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

## Environment Variables
```
DATABASE_URL=postgresql://postgres:taiteasicale@localhost:5432/social_media_db
REDIS_URL=redis://:taiteasicale@localhost:6379/0
```
