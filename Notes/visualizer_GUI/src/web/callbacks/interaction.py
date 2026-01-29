"""
Interaction callbacks for node/edge clicks
"""
from dash import Input, Output, callback
import logging
from typing import Optional
from ...core import TTLCache, DatabaseManager

logger = logging.getLogger(__name__)

# Global instances (will be initialized by app)
query_cache: Optional[TTLCache] = None
db_manager: Optional[DatabaseManager] = None


def init_interaction_callbacks(cache: TTLCache, db: DatabaseManager):
    """
    Initialize interaction callbacks with cache and database instances

    Args:
        cache: TTL cache instance
        db: Database manager instance
    """
    global query_cache, db_manager
    query_cache = cache
    db_manager = db
    logger.info("Interaction callbacks initialized")


@callback(
    Output('details-content', 'children'),
    [Input('lineage-graph', 'tapNodeData'),
     Input('lineage-graph', 'tapEdgeData')],
    prevent_initial_call=True
)
def display_details(node_data: dict, edge_data: dict):
    """
    Display details when node or edge is clicked

    Args:
        node_data: Clicked node data
        edge_data: Clicked edge data

    Returns:
        Formatted details component
    """
    from dash import callback_context
    from ..components.details import format_table_details, format_edge_details

    # Determine which input triggered the callback
    if not callback_context.triggered:
        return 'Click on a node or edge to view details'

    # Get the property that triggered the callback
    triggered_prop = callback_context.triggered[0]['prop_id']

    logger.info(f"Callback triggered by: {triggered_prop}")
    logger.info(f"Node data: {node_data}")
    logger.info(f"Edge data: {edge_data}")

    # Check which property triggered the callback
    if 'tapEdgeData' in triggered_prop:
        # Edge was clicked
        if edge_data:
            logger.info(f"Edge clicked: {edge_data.get('source', 'N/A')} -> {edge_data.get('target', 'N/A')}")
            return format_edge_details(edge_data)
        else:
            logger.warning("Edge click detected but edge_data is None")
            return 'Click on a node or edge to view details'

    elif 'tapNodeData' in triggered_prop:
        # Node was clicked
        if node_data:
            table_name = node_data.get('id')
            if not table_name:
                logger.warning("Node click detected but no table name found")
                return 'No table information available'

            logger.info(f"Node clicked: {table_name}")

            # Try to get from cache first
            cache_key = f"table_details:{table_name}"
            table_info = query_cache.get(cache_key) if query_cache else None

            # If not in cache, fetch from database
            if not table_info and db_manager:
                table_info = db_manager.get_table_details(table_name)
                if table_info and query_cache:
                    query_cache.set(cache_key, table_info)

            return format_table_details(table_info)
        else:
            logger.warning("Node click detected but node_data is None")
            return 'Click on a node or edge to view details'

    logger.warning(f"Unknown trigger: {triggered_prop}")
    return 'Click on a node or edge to view details'


@callback(
    Output('lineage-graph', 'layout'),
    [Input('layout-dropdown', 'value')],
    prevent_initial_call=True
)
def update_layout(layout_name: str) -> dict:
    """
    Update graph layout

    Args:
        layout_name: Layout algorithm name

    Returns:
        Layout configuration
    """
    from ..components.graph import get_layout_config

    logger.info(f"Layout changed to: {layout_name}")
    return get_layout_config(layout_name)
