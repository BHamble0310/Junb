"""
Graph component for lineage visualization
"""
import dash_cytoscape as cyto
from dash import html, dcc
import logging
from ..styles import CYTOSCAPE_STYLESHEET, GRAPH_CONTAINER_STYLE, COLORS

logger = logging.getLogger(__name__)


def create_graph_component(graph_id: str = 'lineage-graph') -> html.Div:
    """
    Create the graph visualization component with modern styling

    Args:
        graph_id: ID for the graph component

    Returns:
        Dash HTML Div containing the graph
    """
    return html.Div([
        html.Div([
            html.H4('📊 血缘关系图', style={
                'margin': '0',
                'padding': '16px 20px',
                'fontSize': '18px',
                'fontWeight': '700',
                'color': '#111827',
                'borderBottom': '1px solid #E5E7EB',
                'backgroundColor': '#F9FAFB'
            })
        ]),
        dcc.Loading(
            id='loading-graph',
            type='circle',
            color='#14B8A6',
            children=[
                cyto.Cytoscape(
                    id=graph_id,
                    elements=[],
                    style={
                        'width': '100%',
                        'height': '550px',
                        'backgroundColor': '#FFFFFF'
                    },
                    stylesheet=CYTOSCAPE_STYLESHEET,
                    layout={'name': 'cose'}
                )
            ]
        )
    ], style=GRAPH_CONTAINER_STYLE)


def build_graph_elements(lineage_data: list, start_table: str, direction: str) -> list:
    """
    Build Cytoscape graph elements from lineage data

    Args:
        lineage_data: List of lineage relationships
        start_table: Starting table name
        direction: Query direction ('upstream' or 'downstream')

    Returns:
        List of Cytoscape elements (nodes and edges)
    """
    elements = []
    nodes_added = set()

    # Add start node
    if start_table not in nodes_added:
        elements.append({
            'data': {
                'id': start_table,
                'label': start_table,
                'color': COLORS['start_node']
            }
        })
        nodes_added.add(start_table)

    # Add lineage nodes and edges
    for item in lineage_data:
        upstream = item['upstream_table']
        downstream = item['downstream_table']
        source_file = item.get('source_file', '')

        # Add upstream node
        if upstream not in nodes_added:
            color = COLORS['upstream'] if direction == 'upstream' else COLORS['downstream']
            elements.append({
                'data': {
                    'id': upstream,
                    'label': upstream,
                    'color': color
                }
            })
            nodes_added.add(upstream)

        # Add downstream node
        if downstream not in nodes_added:
            color = COLORS['downstream'] if direction == 'downstream' else COLORS['upstream']
            elements.append({
                'data': {
                    'id': downstream,
                    'label': downstream,
                    'color': color
                }
            })
            nodes_added.add(downstream)

        # Add edge
        edge_id = f"{upstream}-{downstream}"
        elements.append({
            'data': {
                'id': edge_id,
                'source': upstream,
                'target': downstream,
                'source_file': source_file
            }
        })

    logger.info(f"Built graph with {len(nodes_added)} nodes and {len(lineage_data)} edges")
    return elements


def get_layout_config(layout_name: str) -> dict:
    """
    Get layout configuration by name - Extended with more options

    Args:
        layout_name: Layout algorithm name

    Returns:
        Layout configuration dictionary
    """
    layouts = {
        'cose': {
            'name': 'cose',
            'animate': True,
            'animationDuration': 500,
            'fit': True,
            'padding': 30,
            'nodeRepulsion': 10000,
            'idealEdgeLength': 120,
            'edgeElasticity': 100,
            'nestingFactor': 5,
            'gravity': 80,
            'numIter': 1000,
            'initialTemp': 200,
            'coolingFactor': 0.95,
            'minTemp': 1.0
        },
        'breadthfirst': {
            'name': 'breadthfirst',
            'animate': True,
            'animationDuration': 500,
            'fit': True,
            'padding': 30,
            'directed': True,
            'spacingFactor': 1.75,
            'avoidOverlap': True,
            'nodeDimensionsIncludeLabels': True
        },
        'circle': {
            'name': 'circle',
            'animate': True,
            'animationDuration': 500,
            'fit': True,
            'padding': 30,
            'avoidOverlap': True,
            'nodeDimensionsIncludeLabels': True,
            'spacingFactor': 1.5
        },
        'grid': {
            'name': 'grid',
            'animate': True,
            'animationDuration': 500,
            'fit': True,
            'padding': 30,
            'avoidOverlap': True,
            'nodeDimensionsIncludeLabels': True,
            'spacingFactor': 1.5,
            'condense': False
        },
        'concentric': {
            'name': 'concentric',
            'animate': True,
            'animationDuration': 500,
            'fit': True,
            'padding': 30,
            'avoidOverlap': True,
            'nodeDimensionsIncludeLabels': True,
            'spacingFactor': 1.75,
            'concentric': lambda node: node.degree(),
            'levelWidth': lambda nodes: 2
        },
        'dagre': {
            'name': 'dagre',
            'animate': True,
            'animationDuration': 500,
            'fit': True,
            'padding': 30,
            'nodeSep': 50,
            'edgeSep': 10,
            'rankSep': 100,
            'rankDir': 'TB',
            'ranker': 'network-simplex'
        }
    }

    return layouts.get(layout_name, layouts['cose'])
