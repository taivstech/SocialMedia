"""
FastAPI application — Python Recommendation Service.

Endpoints:
  GET  /recommend/{user_id}?limit=20        → personalized post recommendations
  GET  /similar/{post_id}?limit=10           → posts similar to a given post
  POST /vectors/rebuild                      → force rebuild TF-IDF vectors
  GET  /health                               → health check
"""

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, Query
from apscheduler.schedulers.background import BackgroundScheduler

from app.config import VECTOR_UPDATE_INTERVAL_MINUTES
from app.engine import build_vectors, recommend_for_user, get_similar_posts

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")
logger = logging.getLogger(__name__)

scheduler = BackgroundScheduler()


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Startup: build vectors + start scheduler. Shutdown: stop scheduler."""
    logger.info("Building initial TF-IDF vectors...")
    try:
        build_vectors()
    except Exception as e:
        logger.error("Failed to build initial vectors: %s", e)

    scheduler.add_job(
        build_vectors,
        "interval",
        minutes=VECTOR_UPDATE_INTERVAL_MINUTES,
        id="rebuild_vectors",
        replace_existing=True,
    )
    scheduler.start()
    logger.info("Scheduler started — rebuilding vectors every %d minutes", VECTOR_UPDATE_INTERVAL_MINUTES)

    yield

    scheduler.shutdown(wait=False)
    logger.info("Scheduler stopped")


app = FastAPI(
    title="Social Media Recommendation Service",
    version="1.0.0",
    lifespan=lifespan,
)


@app.get("/recommend/{user_id}")
def recommend(user_id: str, limit: int = Query(default=20, ge=1, le=100)):
    """Get personalized post recommendations for a user."""
    results = recommend_for_user(user_id, limit=limit)
    return {"user_id": user_id, "recommendations": results, "count": len(results)}


@app.get("/similar/{post_id}")
def similar(post_id: str, limit: int = Query(default=10, ge=1, le=50)):
    """Get posts similar to a given post."""
    results = get_similar_posts(post_id, limit=limit)
    return {"post_id": post_id, "similar_posts": results, "count": len(results)}


@app.post("/vectors/rebuild")
def rebuild_vectors():
    """Force rebuild TF-IDF vectors immediately."""
    build_vectors()
    return {"status": "ok", "message": "Vectors rebuilt successfully"}


@app.get("/health")
def health():
    """Health check."""
    from app.engine import _tfidf_matrix, _post_ids
    return {
        "status": "healthy",
        "posts_indexed": len(_post_ids),
        "matrix_built": _tfidf_matrix is not None,
        "vector_update_interval_minutes": VECTOR_UPDATE_INTERVAL_MINUTES,
    }
