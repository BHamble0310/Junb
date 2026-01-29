"""
Control panel component for user inputs - Modern Design
"""
from dash import html, dcc
import dash_bootstrap_components as dbc
import logging
from ..styles import (CONTROL_PANEL_STYLE, INPUT_STYLE, PRIMARY_BUTTON_STYLE,
                      SECONDARY_BUTTON_STYLE, LABEL_STYLE, SECTION_TITLE_STYLE, COLORS)

logger = logging.getLogger(__name__)


def create_control_panel() -> html.Div:
    """
    Create the control panel component with modern design

    Returns:
        Dash HTML Div containing control inputs
    """
    return html.Div([
        html.H3('🔍 数据血缘查询', style=SECTION_TITLE_STYLE),

        # Table name input
        html.Div([
            html.Label('表名', style=LABEL_STYLE),
            dcc.Input(
                id='table-name-input',
                type='text',
                placeholder='例如：database.table_name',
                style=INPUT_STYLE,
                className='modern-input'
            )
        ], style={'marginBottom': '16px'}),

        # Direction selection
        html.Div([
            html.Label('查询方向', style=LABEL_STYLE),
            dcc.RadioItems(
                id='direction-radio',
                options=[
                    {'label': ' ⬆️ 上游依赖', 'value': 'upstream'},
                    {'label': ' ⬇️ 下游依赖', 'value': 'downstream'}
                ],
                value='upstream',
                inline=False,
                style={'marginTop': '8px'},
                labelStyle={
                    'display': 'block',
                    'marginBottom': '10px',
                    'padding': '10px 14px',
                    'borderRadius': '8px',
                    'border': f'2px solid {COLORS["border"]}',
                    'cursor': 'pointer',
                    'transition': 'all 0.2s ease',
                    'fontSize': '14px'
                }
            )
        ], style={'marginBottom': '16px'}),

        # Depth selection
        html.Div([
            html.Label('查询深度', style=LABEL_STYLE),
            dcc.Slider(
                id='depth-slider',
                min=1,
                max=50,
                step=1,
                value=5,
                marks={
                    1: {'label': '1', 'style': {'fontSize': '12px'}},
                    10: {'label': '10', 'style': {'fontSize': '12px'}},
                    20: {'label': '20', 'style': {'fontSize': '12px'}},
                    30: {'label': '30', 'style': {'fontSize': '12px'}},
                    40: {'label': '40', 'style': {'fontSize': '12px'}},
                    50: {'label': '50', 'style': {'fontSize': '12px'}}
                },
                tooltip={'placement': 'bottom', 'always_visible': True}
            )
        ], style={'marginBottom': '18px'}),

        # Layout selection
        html.Div([
            html.Label('图表布局', style=LABEL_STYLE),
            dcc.Dropdown(
                id='layout-dropdown',
                options=[
                    {'label': '🌐 力导向布局', 'value': 'cose'},
                    {'label': '📊 层次布局', 'value': 'breadthfirst'},
                    {'label': '⭕ 圆形布局', 'value': 'circle'},
                    {'label': '🔲 网格布局', 'value': 'grid'},
                    {'label': '🎯 同心圆布局', 'value': 'concentric'},
                    {'label': '📐 有向图布局', 'value': 'dagre'}
                ],
                value='cose',
                clearable=False,
                style={
                    'fontSize': '14px',
                    'borderRadius': '8px'
                }
            )
        ], style={'marginBottom': '18px'}),

        # Action buttons
        html.Div([
            html.Button(
                '🚀 查询血缘',
                id='query-button',
                n_clicks=0,
                style=PRIMARY_BUTTON_STYLE,
                className='primary-button'
            ),
            html.Button(
                '🗑️ 清除缓存',
                id='clear-cache-button',
                n_clicks=0,
                style=SECONDARY_BUTTON_STYLE,
                className='secondary-button'
            )
        ], style={'marginTop': '20px'}),

        # Status message
        html.Div(
            id='status-message',
            style={
                'marginTop': '20px',
                'padding': '12px 16px',
                'borderRadius': '8px',
                'fontSize': '13px',
                'fontWeight': '500'
            }
        )

    ], style=CONTROL_PANEL_STYLE)
