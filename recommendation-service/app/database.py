import psycopg2
import psycopg2.extras
from contextlib import contextmanager
from app.config import DATABASE_URL

@contextmanager
def get_connection():
    """Get a read-only database connection."""
    conn = psycopg2.connect(DATABASE_URL, options="-c default_transaction_read_only=on")
    try:
        yield conn
    finally:
        conn.close()

def fetch_all_posts():
    """Fetch all public posts with their content and metadata."""
    with get_connection() as conn:
        with conn.cursor(cursor_factory=psycopg2.extras.RealDictCursor) as cur:
            cur.execute("""
                SELECT p.id, p.content, p.user_id, p.likes_count, p.comments_count,
                       p.created_at, p.visibility
                FROM post p
                WHERE p.visibility = 'PUBLIC'
                  AND p.content IS NOT NULL
                  AND p.content != ''
                ORDER BY p.created_at DESC
                LIMIT 10000
            """)
            return cur.fetchall()

def fetch_user_engagements(user_id: str):
    """Fetch all engagement events for a user (likes, comments, views)."""
    with get_connection() as conn:
        with conn.cursor(cursor_factory=psycopg2.extras.RealDictCursor) as cur:
            cur.execute("""
                SELECT ee.post_id, ee.event_type, ee.created_at
                FROM engagement_event ee
                WHERE ee.user_id = %s
                ORDER BY ee.created_at DESC
                LIMIT 500
            """, (user_id,))
            return cur.fetchall()

def fetch_user_likes(user_id: str):
    """Fetch post IDs that the user has liked."""
    with get_connection() as conn:
        with conn.cursor(cursor_factory=psycopg2.extras.RealDictCursor) as cur:
            cur.execute("""
                SELECT l.post_id
                FROM "like" l
                WHERE l.user_id = %s
                ORDER BY l.created_at DESC
                LIMIT 200
            """, (user_id,))
            return [row['post_id'] for row in cur.fetchall()]

def fetch_user_search_history(user_id: str):
    """Fetch recent search queries for a user."""
    with get_connection() as conn:
        with conn.cursor(cursor_factory=psycopg2.extras.RealDictCursor) as cur:
            cur.execute("""
                SELECT sh.search_query
                FROM search_history sh
                WHERE sh.user_id = %s
                ORDER BY sh.created_at DESC
                LIMIT 50
            """, (user_id,))
            return [row['search_query'] for row in cur.fetchall()]

def fetch_user_followed_ids(user_id: str):
    """Fetch user IDs that this user follows."""
    with get_connection() as conn:
        with conn.cursor(cursor_factory=psycopg2.extras.RealDictCursor) as cur:
            cur.execute("""
                SELECT f.followed_user_id
                FROM follow f
                WHERE f.follower_id = %s AND f.status = 'ACCEPTED'
            """, (user_id,))
            return [str(row['followed_user_id']) for row in cur.fetchall()]

def fetch_post_hashtags():
    """Fetch hashtag popularity data."""
    with get_connection() as conn:
        with conn.cursor(cursor_factory=psycopg2.extras.RealDictCursor) as cur:
            cur.execute("""
                SELECT hashtag, usage_count, engagement_score
                FROM hashtag_popularity
                ORDER BY engagement_score DESC
                LIMIT 500
            """)
            return cur.fetchall()
