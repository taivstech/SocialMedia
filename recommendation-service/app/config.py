import os
from dotenv import load_dotenv

load_dotenv()

DATABASE_URL = os.getenv("DATABASE_URL", "postgresql://postgres:taiteasicale@localhost:5432/social_media_db")
REDIS_URL = os.getenv("REDIS_URL", "redis://:taiteasicale@localhost:6379/0")
VECTOR_UPDATE_INTERVAL_MINUTES = int(os.getenv("VECTOR_UPDATE_INTERVAL_MINUTES", "30"))
