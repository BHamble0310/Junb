"""
Styles for the web application - Modern & Minimalist Design
"""

# Modern Color Scheme - Teal/Cyan Theme
COLORS = {
    'start_node': '#10B981',       # Emerald green - starting node
    'upstream': '#3B82F6',         # Blue - upstream nodes
    'downstream': '#F59E0B',       # Amber - downstream nodes
    'selected': '#EF4444',         # Red - selected node
    'edge': '#9CA3AF',             # Gray - edges
    'background': '#F0FDFA',       # Teal 50 - very light teal background
    'text': '#111827',             # Almost black text
    'primary': '#14B8A6',          # Teal - primary color
    'secondary': '#06B6D4',        # Cyan - secondary color
    'success': '#10B981',          # Green - success
    'warning': '#F59E0B',          # Amber - warning
    'danger': '#EF4444',           # Red - danger
    'card_bg': '#FFFFFF',          # White card background
    'border': '#CCFBF1',           # Teal 100 - light teal border
    'hover': '#F3F4F6'             # Hover state
}

# Layout styles
CYTOSCAPE_LAYOUT = {
    'name': 'cose',
    'animate': True,
    'animationDuration': 500,
    'fit': True,
    'padding': 30,
    'nodeRepulsion': 8000,
    'idealEdgeLength': 100,
    'edgeElasticity': 100,
    'nestingFactor': 5,
    'gravity': 80,
    'numIter': 1000,
    'initialTemp': 200,
    'coolingFactor': 0.95,
    'minTemp': 1.0
}

# Cytoscape stylesheet - Modern design
CYTOSCAPE_STYLESHEET = [
    {
        'selector': 'node',
        'style': {
            'content': 'data(label)',
            'text-valign': 'center',
            'text-halign': 'center',
            'background-color': 'data(color)',
            'border-width': 3,
            'border-color': '#E5E7EB',
            'width': 'label',
            'height': 'label',
            'padding': '15px',
            'shape': 'roundrectangle',
            'font-size': '13px',
            'font-weight': '600',
            'color': '#FFFFFF',
            'text-wrap': 'wrap',
            'text-max-width': '180px',
            'transition-property': 'background-color, border-color, border-width',
            'transition-duration': '0.3s'
        }
    },
    {
        'selector': 'edge',
        'style': {
            'width': 3,
            'line-color': COLORS['edge'],
            'target-arrow-color': COLORS['edge'],
            'target-arrow-shape': 'triangle',
            'curve-style': 'bezier',
            'arrow-scale': 1.8,
            'opacity': 0.7,
            'transition-property': 'line-color, width, opacity',
            'transition-duration': '0.3s',
            # 增加边的点击区域（不可见的宽边框）
            'overlay-padding': '10px',
            'overlay-opacity': 0
        }
    },
    {
        'selector': ':selected',
        'style': {
            'background-color': COLORS['selected'],
            'border-color': COLORS['danger'],
            'border-width': 4,
            'z-index': 999
        }
    },
    {
        'selector': 'node:active',
        'style': {
            'overlay-opacity': 0.2,
            'overlay-color': COLORS['primary']
        }
    },
    {
        'selector': 'edge:selected',
        'style': {
            'line-color': COLORS['primary'],
            'target-arrow-color': COLORS['primary'],
            'width': 4,
            'opacity': 1
        }
    }
]

# App layout styles - Modern & Clean
APP_STYLE = {
    'fontFamily': '"Microsoft YaHei", "微软雅黑", "Source Han Sans CN", "思源黑体 CN", -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif',
    'backgroundColor': COLORS['background'],
    'padding': '0',
    'margin': '0',
    'minHeight': '100vh'
}

HEADER_STYLE = {
    'background': 'linear-gradient(135deg, #14B8A6 0%, #06B6D4 100%)',
    'color': 'white',
    'padding': '20px 30px',
    'marginBottom': '0',
    'boxShadow': '0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06)',
    'fontSize': '32px',
    'fontWeight': '700',
    'letterSpacing': '-0.5px',
    'textAlign': 'center'
}

CONTROL_PANEL_STYLE = {
    'backgroundColor': COLORS['card_bg'],
    'padding': '20px',
    'borderRadius': '16px',
    'boxShadow': '0 1px 3px 0 rgba(0, 0, 0, 0.1), 0 1px 2px 0 rgba(0, 0, 0, 0.06)',
    'marginBottom': '16px',
    'border': f'1px solid {COLORS["border"]}',
    'transition': 'box-shadow 0.3s ease'
}

GRAPH_CONTAINER_STYLE = {
    'backgroundColor': COLORS['card_bg'],
    'borderRadius': '16px',
    'boxShadow': '0 1px 3px 0 rgba(0, 0, 0, 0.1), 0 1px 2px 0 rgba(0, 0, 0, 0.06)',
    'marginBottom': '16px',
    'border': f'1px solid {COLORS["border"]}',
    'overflow': 'hidden',
    'transition': 'box-shadow 0.3s ease'
}

DETAILS_PANEL_STYLE = {
    'backgroundColor': COLORS['card_bg'],
    'padding': '20px',
    'borderRadius': '16px',
    'boxShadow': '0 1px 3px 0 rgba(0, 0, 0, 0.1), 0 1px 2px 0 rgba(0, 0, 0, 0.06)',
    'border': f'1px solid {COLORS["border"]}',
    'transition': 'box-shadow 0.3s ease'
}

INPUT_STYLE = {
    'width': '100%',
    'padding': '10px 14px',
    'fontSize': '14px',
    'borderRadius': '12px',
    'border': f'2px solid {COLORS["border"]}',
    'transition': 'border-color 0.2s ease, box-shadow 0.2s ease',
    'outline': 'none'
}

BUTTON_STYLE = {
    'padding': '10px 20px',
    'fontSize': '14px',
    'fontWeight': '600',
    'borderRadius': '12px',
    'border': 'none',
    'cursor': 'pointer',
    'transition': 'all 0.2s ease',
    'boxShadow': '0 1px 2px 0 rgba(0, 0, 0, 0.05)',
    'marginRight': '10px',
    'marginBottom': '10px'
}

PRIMARY_BUTTON_STYLE = {
    **BUTTON_STYLE,
    'backgroundColor': COLORS['primary'],
    'color': 'white'
}

SECONDARY_BUTTON_STYLE = {
    **BUTTON_STYLE,
    'backgroundColor': COLORS['border'],
    'color': COLORS['text']
}

# Loading component style
LOADING_STYLE = {
    'position': 'absolute',
    'top': '50%',
    'left': '50%',
    'transform': 'translate(-50%, -50%)'
}

# Label style
LABEL_STYLE = {
    'fontWeight': '600',
    'fontSize': '13px',
    'color': COLORS['text'],
    'marginBottom': '6px',
    'display': 'block'
}

# Section title style
SECTION_TITLE_STYLE = {
    'fontSize': '18px',
    'fontWeight': '700',
    'color': COLORS['text'],
    'marginBottom': '16px',
    'paddingBottom': '10px',
    'borderBottom': f'2px solid {COLORS["border"]}'
}
