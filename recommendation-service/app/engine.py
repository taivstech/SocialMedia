"""
Content-Based Recommendation Engine using TF-IDF + Cosine Similarity.

Architecture:
1. Build TF-IDF matrix from all post content (+ extracted hashtags)
2. For each user, build a "user profile vector" from posts they liked/commented/viewed
3. Compute cosine similarity between user profile and all posts
4. Blend with engagement signals (recency, popularity) for final ranking
"""

import re
import logging
import numpy as np
from datetime import datetime, timezone
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity
from app.database import (
    fetch_all_posts,
    fetch_user_engagements,
    fetch_user_likes,
    fetch_user_search_history,
    fetch_user_followed_ids,
)

logger = logging.getLogger(__name__)

# Module-level state — rebuilt periodically by the scheduler
_tfidf_vectorizer: TfidfVectorizer | None = None
_tfidf_matrix = None           # sparse matrix (n_posts, n_features)
_post_ids: list[str] = []      # ordered post IDs matching matrix rows
_post_metadata: dict = {}      # post_id -> {likes, comments, created_at, author_id}

HASHTAG_PATTERN = re.compile(r"#(\w+)")

# --- Scoring weights ---
WEIGHT_CONTENT_SIMILARITY = 0.45
WEIGHT_ENGAGEMENT = 0.20
WEIGHT_RECENCY = 0.20
WEIGHT_SEARCH_BOOST = 0.15


def build_vectors():
    """(Re)build the TF-IDF matrix from all posts. Called periodically."""
    global _tfidf_vectorizer, _tfidf_matrix, _post_ids, _post_metadata

    posts = fetch_all_posts()
    if not posts:
        logger.warning("No posts found in database, skipping vector build")
        return

    documents: list[str] = []
    post_ids: list[str] = []
    metadata: dict = {}

    for p in posts:
        post_id = str(p["id"])
        content = p["content"] or ""

        # Extract hashtags and append as separate tokens for extra weight
        hashtags = HASHTAG_PATTERN.findall(content)
        text = content + " " + " ".join(hashtags)

        documents.append(text)
        post_ids.append(post_id)
        metadata[post_id] = {
            "likes": p.get("likes_count", 0) or 0,
            "comments": p.get("comments_count", 0) or 0,
            "created_at": p.get("created_at"),
            "author_id": str(p.get("user_id", "")),
        }

    vectorizer = TfidfVectorizer(
        max_features=5000,
        stop_words="english",
        ngram_range=(1, 2),     # unigrams + bigrams
        min_df=2,               # ignore very rare terms
        max_df=0.95,            # ignore terms in >95% of docs
        sublinear_tf=True,      # use log(1 + tf) — better for long docs
    )

    matrix = vectorizer.fit_transform(documents)

    # Atomic swap
    _tfidf_vectorizer = vectorizer
    _tfidf_matrix = matrix
    _post_ids = post_ids
    _post_metadata = metadata

    logger.info("TF-IDF vectors built: %d posts, %d features", len(post_ids), matrix.shape[1])


def _build_user_profile_vector(user_id: str) -> np.ndarray | None:
    """
    Build a user profile vector by averaging TF-IDF vectors of posts
    the user has interacted with (liked/commented/viewed).
    Weight: like=3, comment=2, view=1
    """
    if _tfidf_matrix is None:
        return None

    # Map post_id -> row index
    id_to_idx = {pid: i for i, pid in enumerate(_post_ids)}

    engagements = fetch_user_engagements(user_id)
    liked_post_ids = set(str(pid) for pid in fetch_user_likes(user_id))

    # Collect weighted post indices
    weighted_indices: list[tuple[int, float]] = []

    # From engagement events
    for e in engagements:
        pid = str(e["post_id"])
        if pid not in id_to_idx:
            continue
        idx = id_to_idx[pid]
        event_type = e["event_type"].lower()
        weight = {"like": 3.0, "comment": 2.0, "share": 2.5, "view": 1.0}.get(event_type, 0.5)
        weighted_indices.append((idx, weight))

    # From likes (may overlap with engagement events, but that's OK — reinforces signal)
    for pid in liked_post_ids:
        if pid in id_to_idx:
            weighted_indices.append((id_to_idx[pid], 3.0))

    if not weighted_indices:
        return None

    # Build weighted average vector
    total_weight = sum(w for _, w in weighted_indices)
    profile = np.zeros(_tfidf_matrix.shape[1])
    for idx, weight in weighted_indices:
        profile += (weight / total_weight) * _tfidf_matrix[idx].toarray().flatten()

    return profile


def _search_boost_vector(user_id: str) -> np.ndarray | None:
    """
    Build a vector from the user's search history to boost related content.
    """
    if _tfidf_vectorizer is None:
        return None

    queries = fetch_user_search_history(user_id)
    if not queries:
        return None

    combined = " ".join(queries)
    vec = _tfidf_vectorizer.transform([combined])
    return vec.toarray().flatten()


def _recency_score(created_at) -> float:
    """Exponential decay: e^(-days / half_life)."""
    if created_at is None:
        return 0.5
    now = datetime.now(timezone.utc)
    if hasattr(created_at, "tzinfo") and created_at.tzinfo is None:
        from datetime import timezone as tz
        created_at = created_at.replace(tzinfo=tz.utc)
    days = (now - created_at).total_seconds() / 86400.0
    return float(np.exp(-days / 3.0))  # 3-day half-life


def _popularity_score(post_id: str) -> float:
    """Log-scaled popularity from likes + comments."""
    meta = _post_metadata.get(post_id, {})
    likes = meta.get("likes", 0)
    comments = meta.get("comments", 0)
    return float(np.log1p(likes + comments * 2))


def recommend_for_user(user_id: str, limit: int = 20, exclude_own: bool = True) -> list[dict]:
    """
    Generate content-based recommendations for a user.
    Returns list of {post_id, score} sorted by score descending.
    """
    if _tfidf_matrix is None or len(_post_ids) == 0:
        logger.warning("TF-IDF matrix not built yet, returning empty recommendations")
        return []

    user_profile = _build_user_profile_vector(user_id)
    search_profile = _search_boost_vector(user_id)

    # Collect sets to exclude (own posts + already seen)
    excluded_post_ids: set[str] = set()
    if exclude_own:
        for pid, meta in _post_metadata.items():
            if meta.get("author_id") == user_id:
                excluded_post_ids.add(pid)

    # Also exclude already liked (user already saw them)
    liked = set(str(pid) for pid in fetch_user_likes(user_id))
    excluded_post_ids.update(liked)

    # Followed users (for in-network priority)
    followed_ids = set(fetch_user_followed_ids(user_id))

    scores: list[tuple[str, float]] = []

    for i, post_id in enumerate(_post_ids):
        if post_id in excluded_post_ids:
            continue

        # 1. Content similarity
        content_sim = 0.0
        if user_profile is not None:
            post_vec = _tfidf_matrix[i].toarray().flatten()
            dot = float(np.dot(user_profile, post_vec))
            norm_u = float(np.linalg.norm(user_profile))
            norm_p = float(np.linalg.norm(post_vec))
            if norm_u > 0 and norm_p > 0:
                content_sim = dot / (norm_u * norm_p)

        # 2. Search query boost
        search_sim = 0.0
        if search_profile is not None:
            post_vec = _tfidf_matrix[i].toarray().flatten()
            dot = float(np.dot(search_profile, post_vec))
            norm_s = float(np.linalg.norm(search_profile))
            norm_p = float(np.linalg.norm(post_vec))
            if norm_s > 0 and norm_p > 0:
                search_sim = dot / (norm_s * norm_p)

        # 3. Recency
        recency = _recency_score(_post_metadata.get(post_id, {}).get("created_at"))

        # 4. Popularity
        popularity = _popularity_score(post_id)
        # Normalize popularity to 0-1 range roughly
        popularity = min(popularity / 5.0, 1.0)

        # Final blended score
        final = (
            WEIGHT_CONTENT_SIMILARITY * content_sim
            + WEIGHT_SEARCH_BOOST * search_sim
            + WEIGHT_RECENCY * recency
            + WEIGHT_ENGAGEMENT * popularity
        )

        # Small bonus if author is followed (in-network boost)
        author_id = _post_metadata.get(post_id, {}).get("author_id", "")
        if author_id in followed_ids:
            final += 0.05

        scores.append((post_id, final))

    # Sort by score descending
    scores.sort(key=lambda x: x[1], reverse=True)

    return [{"post_id": pid, "score": round(s, 6)} for pid, s in scores[:limit]]


def get_similar_posts(post_id: str, limit: int = 10) -> list[dict]:
    """Find posts similar to a given post using cosine similarity."""
    if _tfidf_matrix is None:
        return []

    id_to_idx = {pid: i for i, pid in enumerate(_post_ids)}
    if post_id not in id_to_idx:
        return []

    idx = id_to_idx[post_id]
    similarities = cosine_similarity(_tfidf_matrix[idx], _tfidf_matrix).flatten()

    # Get top similar (excluding self)
    top_indices = similarities.argsort()[::-1][1 : limit + 1]

    return [
        {"post_id": _post_ids[i], "score": round(float(similarities[i]), 6)}
        for i in top_indices
        if similarities[i] > 0
    ]
