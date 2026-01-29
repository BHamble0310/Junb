"""
Main Dash application
"""
from dash import Dash, html, dcc
import dash_bootstrap_components as dbc
import logging
from .components import create_control_panel, create_graph_component, create_details_panel
from .callbacks import init_query_callbacks, init_interaction_callbacks
from .styles import APP_STYLE, HEADER_STYLE
from ..core import DatabaseManager, TTLCache, ConfigManager

logger = logging.getLogger(__name__)


def create_app(config_manager: ConfigManager) -> Dash:
    """
    Create and configure the Dash application

    Args:
        config_manager: Configuration manager instance

    Returns:
        Configured Dash app
    """
    # Get configurations
    db_config = config_manager.get_database_config()
    web_config = config_manager.get_web_config()

    # Initialize database and cache
    db_manager = DatabaseManager(db_config)
    cache = TTLCache(ttl_seconds=web_config['cache_ttl'])

    # Create Dash app
    app = Dash(
        __name__,
        external_stylesheets=[dbc.themes.BOOTSTRAP],
        suppress_callback_exceptions=True
    )

    app.title = 'Data Lineage Visualizer'

    # Define layout
    app.layout = html.Div([
        # Header with gradient
        html.Div([
            html.H1('📊 数据血缘可视化系统', style=HEADER_STYLE),
            html.P(
                '探索数据仓库中的表依赖关系和数据流向',
                style={
                    'textAlign': 'center',
                    'color': 'rgba(255, 255, 255, 0.9)',
                    'fontSize': '16px',
                    'marginTop': '-10px',
                    'marginBottom': '0',
                    'fontWeight': '400'
                }
            )
        ], style={'marginBottom': '20px'}),

        # Hidden stores for data
        dcc.Store(id='query-stats-store'),

        # Main content with improved spacing
        dbc.Container([
            dbc.Row([
                # Left column - Controls
                dbc.Col([
                    create_control_panel()
                ], width=3, style={'paddingRight': '15px'}),

                # Middle column - Graph
                dbc.Col([
                    create_graph_component()
                ], width=6, style={'paddingLeft': '10px', 'paddingRight': '10px'}),

                # Right column - Details
                dbc.Col([
                    create_details_panel()
                ], width=3, style={'paddingLeft': '15px'})
            ], style={'marginTop': '0'})
        ], fluid=True, style={'padding': '0 20px 20px 20px'})
    ], style=APP_STYLE)

    # Initialize callbacks
    init_query_callbacks(cache, db_manager)
    init_interaction_callbacks(cache, db_manager)

    logger.info("Dash application created")

    return app


def run_app(config_manager: ConfigManager):
    """
    Create and run the Dash application

    Args:
        config_manager: Configuration manager instance
    """
    web_config = config_manager.get_web_config()

    app = create_app(config_manager)

    logger.info(f"Starting web application on port {web_config['port']}")

    app.run(
        host='0.0.0.0',
        port=web_config['port'],
        debug=web_config['debug']
    )
