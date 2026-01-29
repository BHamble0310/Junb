"""
TTL Cache Manager with automatic expiration
"""
import time
from typing import Any, Optional
import logging

logger = logging.getLogger(__name__)


class TTLCache:
    """Time-To-Live cache with automatic expiration"""

    def __init__(self, ttl_seconds: int = 1800):
        """
        Initialize TTL cache

        Args:
            ttl_seconds: Time to live in seconds (default: 1800 = 30 minutes)
        """
        self._cache = {}
        self._ttl = ttl_seconds
        logger.info(f"TTL Cache initialized with {ttl_seconds}s TTL")

    def set(self, key: str, value: Any) -> None:
        """
        Set a cache entry with current timestamp

        Args:
            key: Cache key
            value: Value to cache
        """
        self._cache[key] = {
            'data': value,
            'timestamp': time.time()
        }
        logger.debug(f"Cache set: {key}")

    def get(self, key: str) -> Optional[Any]:
        """
        Get a cache entry if not expired

        Args:
            key: Cache key

        Returns:
            Cached value if exists and not expired, None otherwise
        """
        if key in self._cache:
            entry = self._cache[key]
            age = time.time() - entry['timestamp']

            if age < self._ttl:
                logger.debug(f"Cache hit: {key} (age: {age:.1f}s)")
                return entry['data']
            else:
                # Auto-cleanup expired entry
                del self._cache[key]
                logger.debug(f"Cache expired: {key} (age: {age:.1f}s)")

        logger.debug(f"Cache miss: {key}")
        return None

    def clear(self) -> None:
        """Clear all cache entries"""
        count = len(self._cache)
        self._cache.clear()
        logger.info(f"Cache cleared: {count} entries removed")

    def cleanup_expired(self) -> int:
        """
        Remove all expired entries

        Returns:
            Number of entries removed
        """
        current_time = time.time()
        expired_keys = [
            key for key, entry in self._cache.items()
            if current_time - entry['timestamp'] >= self._ttl
        ]

        for key in expired_keys:
            del self._cache[key]

        if expired_keys:
            logger.info(f"Cleaned up {len(expired_keys)} expired cache entries")

        return len(expired_keys)

    def get_stats(self) -> dict:
        """
        Get cache statistics

        Returns:
            Dictionary with cache stats
        """
        current_time = time.time()
        valid_entries = sum(
            1 for entry in self._cache.values()
            if current_time - entry['timestamp'] < self._ttl
        )

        return {
            'total_entries': len(self._cache),
            'valid_entries': valid_entries,
            'expired_entries': len(self._cache) - valid_entries,
            'ttl_seconds': self._ttl
        }
