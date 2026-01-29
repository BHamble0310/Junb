"""
Query callbacks for lineage queries with caching
"""
from dash import Input, Output, State, callback
import logging
import time
from typing import Optional, Tuple
from ...core import DatabaseManager, TTLCache

logger = logging.getLogger(__name__)

# Global cache instance (will be initialized by app)
query_cache: Optional[TTLCache] = None
db_manager: Optional[DatabaseManager] = None


def init_query_callbacks(cache: TTLCache, db: DatabaseManager):
    """
    Initialize query callbacks with cache and database instances

    Args:
        cache: TTL cache instance
        db: Database manager instance
    """
    global query_cache, db_manager
    query_cache = cache
    db_manager = db
    logger.info("Query callbacks initialized")


def preload_table_details(lineage_data: list) -> dict:
    """
    Preload table details for all tables in lineage

    Args:
        lineage_data: List of lineage relationships

    Returns:
        Dictionary mapping table names to their details
    """
    if not db_manager:
        return {}

    # Collect all unique table names
    table_names = set()
    for item in lineage_data:
        table_names.add(item['upstream_table'])
        table_names.add(item['downstream_table'])

    # Fetch details for all tables
    details_map = {}
    for table_name in table_names:
        cache_key = f"table_details:{table_name}"

        # Check cache first
        cached_details = query_cache.get(cache_key)
        if cached_details:
            details_map[table_name] = cached_details
        else:
            # Fetch from database
            details = db_manager.get_table_details(table_name)
            if details:
                details_map[table_name] = details
                query_cache.set(cache_key, details)

    logger.info(f"Preloaded details for {len(details_map)} tables")
    return details_map


@callback(
    [Output('lineage-graph', 'elements'),
     Output('status-message', 'children'),
     Output('query-stats-store', 'data')],
    [Input('query-button', 'n_clicks')],
    [State('table-name-input', 'value'),
     State('direction-radio', 'value'),
     State('depth-slider', 'value')],
    prevent_initial_call=True
)
def query_lineage(n_clicks: int, table_name: str, direction: str, depth: int) -> Tuple[list, str, dict]:
    """
    Query lineage callback

    Args:
        n_clicks: Number of button clicks
        table_name: Table name to query
        direction: Query direction ('upstream' or 'downstream')
        depth: Query depth

    Returns:
        Tuple of (graph_elements, status_message, query_stats)
    """
    if not table_name:
        return [], 'Please enter a table name', {}

    if not db_manager or not query_cache:
        return [], 'Database not initialized', {}

    start_time = time.time()

    try:
        # Build cache key
        cache_key = f"lineage:{direction}:{table_name}:{depth}"

        # Check cache
        cached_result = query_cache.get(cache_key)
        if cached_result:
            lineage_data = cached_result
            cache_status = 'HIT'
            logger.info(f"Cache hit for {cache_key}")
        else:
            # Query database
            if direction == 'upstream':
                lineage_data = db_manager.get_lineage_upstream(table_name, depth)
            else:
                lineage_data = db_manager.get_lineage_downstream(table_name, depth)

            # Cache result
            query_cache.set(cache_key, lineage_data)
            cache_status = 'MISS'
            logger.info(f"Cache miss for {cache_key}, fetched {len(lineage_data)} relationships")

        # Preload table details
        preload_table_details(lineage_data)

        # Build graph elements
        from ..components.graph import build_graph_elements
        elements = build_graph_elements(lineage_data, table_name, direction)

        # Calculate stats
        query_time = time.time() - start_time
        stats = {
            'table_count': len(set([item['upstream_table'] for item in lineage_data] +
                                   [item['downstream_table'] for item in lineage_data])),
            'relationship_count': len(lineage_data),
            'query_time': query_time,
            'cache_status': cache_status
        }

        status_msg = f"Found {len(lineage_data)} relationships in {query_time:.2f}s (Cache: {cache_status})"

        return elements, status_msg, stats

    except Exception as e:
        logger.error(f"Error querying lineage: {e}")
        return [], f"Error: {str(e)}", {}


@callback(
    Output('status-message', 'children', allow_duplicate=True),
    [Input('clear-cache-button', 'n_clicks')],
    prevent_initial_call=True
)
def clear_cache(n_clicks: int) -> str:
    """
    Clear cache callback

    Args:
        n_clicks: Number of button clicks

    Returns:
        Status message
    """
    if not query_cache:
        return 'Cache not initialized'

    try:
        query_cache.clear()
        logger.info("Cache cleared by user")
        return 'Cache cleared successfully'
    except Exception as e:
        logger.error(f"Error clearing cache: {e}")
        return f"Error clearing cache: {str(e)}"
