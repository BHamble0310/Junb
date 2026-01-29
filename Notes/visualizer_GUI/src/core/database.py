"""
Database Manager with connection pooling
"""
from dbutils.pooled_db import PooledDB
import pymysql
from typing import List, Dict, Any, Optional
import logging
from contextlib import contextmanager

logger = logging.getLogger(__name__)


class DatabaseManager:
    """Database connection pool manager"""

    def __init__(self, config: dict):
        """
        Initialize database connection pool

        Args:
            config: Database configuration dict with keys:
                   host, user, password, database, port (optional)
        """
        self.config = config
        self.pool = PooledDB(
            creator=pymysql,
            maxconnections=10,
            mincached=2,
            maxcached=5,
            maxshared=3,
            blocking=True,
            maxusage=None,
            setsession=[],
            ping=1,
            host=config.get('host', 'localhost'),
            port=config.get('port', 3306),
            user=config['user'],
            password=config['password'],
            database=config['database'],
            charset='utf8mb4',
            cursorclass=pymysql.cursors.DictCursor
        )
        logger.info(f"Database pool initialized: {config['database']}@{config['host']}")

    @contextmanager
    def get_connection(self):
        """
        Get a database connection from pool (context manager)

        Yields:
            Database connection
        """
        conn = self.pool.connection()
        try:
            yield conn
        finally:
            conn.close()

    def execute_query(self, query: str, params: Optional[tuple] = None) -> List[Dict[str, Any]]:
        """
        Execute a SELECT query and return results

        Args:
            query: SQL query string
            params: Query parameters (optional)

        Returns:
            List of result dictionaries
        """
        with self.get_connection() as conn:
            with conn.cursor() as cursor:
                cursor.execute(query, params)
                results = cursor.fetchall()
                logger.debug(f"Query executed: {len(results)} rows returned")
                return results

    def execute_update(self, query: str, params: Optional[tuple] = None) -> int:
        """
        Execute an INSERT/UPDATE/DELETE query

        Args:
            query: SQL query string
            params: Query parameters (optional)

        Returns:
            Number of affected rows
        """
        with self.get_connection() as conn:
            with conn.cursor() as cursor:
                affected = cursor.execute(query, params)
                conn.commit()
                logger.debug(f"Update executed: {affected} rows affected")
                return affected

    def execute_many(self, query: str, params_list: List[tuple]) -> int:
        """
        Execute a query with multiple parameter sets (batch insert/update)

        Args:
            query: SQL query string
            params_list: List of parameter tuples

        Returns:
            Number of affected rows
        """
        with self.get_connection() as conn:
            with conn.cursor() as cursor:
                affected = cursor.executemany(query, params_list)
                conn.commit()
                logger.debug(f"Batch executed: {affected} rows affected")
                return affected

    def truncate_table(self, table_name: str) -> None:
        """
        Truncate a table

        Args:
            table_name: Name of table to truncate
        """
        query = f"TRUNCATE TABLE {table_name}"
        with self.get_connection() as conn:
            with conn.cursor() as cursor:
                cursor.execute(query)
                conn.commit()
                logger.info(f"Table truncated: {table_name}")

    def table_exists(self, table_name: str) -> bool:
        """
        Check if a table exists

        Args:
            table_name: Name of table to check

        Returns:
            True if table exists, False otherwise
        """
        query = """
        SELECT COUNT(*) as count
        FROM information_schema.tables
        WHERE table_schema = %s AND table_name = %s
        """
        results = self.execute_query(query, (self.config['database'], table_name))
        return results[0]['count'] > 0

    def get_lineage_upstream(self, table_name: str, max_depth: int = 10) -> List[Dict[str, Any]]:
        """
        Get upstream lineage for a table

        Args:
            table_name: Target table name
            max_depth: Maximum depth to traverse

        Returns:
            List of upstream relationships
        """
        query = """
        WITH RECURSIVE upstream AS (
            SELECT upstream_table, downstream_table, source_file, 1 as depth
            FROM table_lineage_scala
            WHERE downstream_table = %s

            UNION ALL

            SELECT t.upstream_table, t.downstream_table, t.source_file, u.depth + 1
            FROM table_lineage_scala t
            INNER JOIN upstream u ON t.downstream_table = u.upstream_table
            WHERE u.depth < %s
        )
        SELECT DISTINCT upstream_table, downstream_table, source_file, depth
        FROM upstream
        ORDER BY depth, upstream_table
        """
        return self.execute_query(query, (table_name, max_depth))

    def get_lineage_downstream(self, table_name: str, max_depth: int = 10) -> List[Dict[str, Any]]:
        """
        Get downstream lineage for a table

        Args:
            table_name: Target table name
            max_depth: Maximum depth to traverse

        Returns:
            List of downstream relationships
        """
        query = """
        WITH RECURSIVE downstream AS (
            SELECT upstream_table, downstream_table, source_file, 1 as depth
            FROM table_lineage_scala
            WHERE upstream_table = %s

            UNION ALL

            SELECT t.upstream_table, t.downstream_table, t.source_file, d.depth + 1
            FROM table_lineage_scala t
            INNER JOIN downstream d ON t.upstream_table = d.downstream_table
            WHERE d.depth < %s
        )
        SELECT DISTINCT upstream_table, downstream_table, source_file, depth
        FROM downstream
        ORDER BY depth, downstream_table
        """
        return self.execute_query(query, (table_name, max_depth))

    def get_table_details(self, table_name: str) -> Optional[Dict[str, Any]]:
        """
        Get table details from service_dao_info

        Args:
            table_name: Table name to lookup

        Returns:
            Table details dictionary or None if not found
        """
        query = """
        SELECT dao_name, service_name, table_name_cn, full_table_name,
               idc_full_table_name, ali_table_name, tx_table_name, fineBiTableName
        FROM service_dao_info
        WHERE full_table_name = %s OR idc_full_table_name = %s
              OR ali_table_name = %s OR tx_table_name = %s
        LIMIT 1
        """
        results = self.execute_query(query, (table_name, table_name, table_name, table_name))
        return results[0] if results else None
