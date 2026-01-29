"""
Details panel component for displaying node/edge information - Modern Design
"""
from dash import html
import logging
from ..styles import DETAILS_PANEL_STYLE, SECTION_TITLE_STYLE, LABEL_STYLE, COLORS

logger = logging.getLogger(__name__)


def create_details_panel() -> html.Div:
    """
    Create the details panel component with modern styling

    Returns:
        Dash HTML Div containing details display
    """
    return html.Div([
        html.H3('ℹ️ 详细信息', style=SECTION_TITLE_STYLE),
        html.Div(id='details-content', children=[
            html.Div([
                html.Div('👆', style={'fontSize': '48px', 'textAlign': 'center', 'marginBottom': '15px', 'opacity': '0.3'}),
                html.P(
                    '点击节点或边查看详细信息',
                    style={
                        'color': '#9CA3AF',
                        'textAlign': 'center',
                        'fontSize': '14px',
                        'fontStyle': 'italic'
                    }
                )
            ], style={'padding': '40px 20px'})
        ])
    ], style=DETAILS_PANEL_STYLE)


def format_table_details(table_info: dict) -> html.Div:
    """
    Format table details for display with modern styling

    Args:
        table_info: Dictionary containing table information

    Returns:
        Dash HTML Div with formatted details
    """
    if not table_info:
        return html.Div([
            html.P('该表暂无详细信息', style={'color': '#9CA3AF', 'textAlign': 'center'})
        ])

    details = []

    # Add each field if it exists
    fields = [
        ('📦 DAO名称', 'dao_name'),
        ('⚙️ 服务名称', 'service_name'),
        ('🏷️ 表名（中文）', 'table_name_cn'),
        ('📊 完整表名', 'full_table_name'),
        ('🌐 IDC完整表名', 'idc_full_table_name'),
        ('☁️ 阿里云表名', 'ali_table_name'),
        ('☁️ 腾讯云表名', 'tx_table_name'),
        ('📈 FineBi表名', 'fineBiTableName')
    ]

    for label, key in fields:
        value = table_info.get(key, '')
        if value:
            details.append(html.Div([
                html.Div(label, style={
                    'fontSize': '12px',
                    'fontWeight': '600',
                    'color': '#6B7280',
                    'marginBottom': '4px',
                    'textTransform': 'uppercase',
                    'letterSpacing': '0.5px'
                }),
                html.Div(value, style={
                    'fontSize': '14px',
                    'color': '#111827',
                    'padding': '8px 12px',
                    'backgroundColor': '#F9FAFB',
                    'borderRadius': '6px',
                    'border': f'1px solid {COLORS["border"]}',
                    'wordBreak': 'break-word'
                })
            ], style={'marginBottom': '16px'}))

    if not details:
        return html.Div([
            html.P('该表暂无详细信息', style={'color': '#9CA3AF', 'textAlign': 'center'})
        ])

    return html.Div(details)


def format_edge_details(edge_info: dict) -> html.Div:
    """
    Format edge details for display with modern styling

    Args:
        edge_info: Dictionary containing edge information

    Returns:
        Dash HTML Div with formatted details
    """
    if not edge_info:
        return html.Div([
            html.P('该关系暂无详细信息', style={'color': '#9CA3AF', 'textAlign': 'center'})
        ])

    return html.Div([
        html.Div([
            html.Div('⬆️ 上游表', style={
                'fontSize': '12px',
                'fontWeight': '600',
                'color': '#6B7280',
                'marginBottom': '4px',
                'textTransform': 'uppercase',
                'letterSpacing': '0.5px'
            }),
            html.Div(edge_info.get('source', 'N/A'), style={
                'fontSize': '14px',
                'color': '#111827',
                'padding': '8px 12px',
                'backgroundColor': '#EFF6FF',
                'borderRadius': '6px',
                'border': '1px solid #DBEAFE',
                'wordBreak': 'break-word'
            })
        ], style={'marginBottom': '16px'}),
        html.Div([
            html.Div('⬇️ 下游表', style={
                'fontSize': '12px',
                'fontWeight': '600',
                'color': '#6B7280',
                'marginBottom': '4px',
                'textTransform': 'uppercase',
                'letterSpacing': '0.5px'
            }),
            html.Div(edge_info.get('target', 'N/A'), style={
                'fontSize': '14px',
                'color': '#111827',
                'padding': '8px 12px',
                'backgroundColor': '#FEF3C7',
                'borderRadius': '6px',
                'border': '1px solid #FDE68A',
                'wordBreak': 'break-word'
            })
        ], style={'marginBottom': '16px'}),
        html.Div([
            html.Div('📄 源文件', style={
                'fontSize': '12px',
                'fontWeight': '600',
                'color': '#6B7280',
                'marginBottom': '4px',
                'textTransform': 'uppercase',
                'letterSpacing': '0.5px'
            }),
            html.Div(edge_info.get('source_file', 'N/A'), style={
                'fontSize': '13px',
                'color': '#111827',
                'padding': '8px 12px',
                'backgroundColor': '#F9FAFB',
                'borderRadius': '6px',
                'border': f'1px solid {COLORS["border"]}',
                'wordBreak': 'break-word',
                'fontFamily': 'monospace'
            })
        ], style={'marginBottom': '16px'})
    ])


def format_query_stats(stats: dict) -> html.Div:
    """
    Format query statistics for display with modern styling

    Args:
        stats: Dictionary containing query statistics

    Returns:
        Dash HTML Div with formatted stats
    """
    return html.Div([
        html.H4('📊 查询统计', style={
            'fontSize': '16px',
            'fontWeight': '700',
            'color': '#111827',
            'marginBottom': '16px',
            'paddingBottom': '10px',
            'borderBottom': f'2px solid {COLORS["border"]}'
        }),
        html.Div([
            html.Div([
                html.Span('表数量', style={
                    'fontSize': '13px',
                    'color': '#6B7280',
                    'display': 'block',
                    'marginBottom': '4px'
                }),
                html.Span(str(stats.get('table_count', 0)), style={
                    'fontSize': '24px',
                    'fontWeight': '700',
                    'color': COLORS['primary']
                })
            ], style={
                'padding': '12px',
                'backgroundColor': '#F9FAFB',
                'borderRadius': '8px',
                'marginBottom': '12px',
                'border': f'1px solid {COLORS["border"]}'
            }),
            html.Div([
                html.Span('关系数量', style={
                    'fontSize': '13px',
                    'color': '#6B7280',
                    'display': 'block',
                    'marginBottom': '4px'
                }),
                html.Span(str(stats.get('relationship_count', 0)), style={
                    'fontSize': '24px',
                    'fontWeight': '700',
                    'color': COLORS['success']
                })
            ], style={
                'padding': '12px',
                'backgroundColor': '#F9FAFB',
                'borderRadius': '8px',
                'marginBottom': '12px',
                'border': f'1px solid {COLORS["border"]}'
            }),
            html.Div([
                html.Span('查询耗时', style={
                    'fontSize': '13px',
                    'color': '#6B7280',
                    'display': 'block',
                    'marginBottom': '4px'
                }),
                html.Span(f"{stats.get('query_time', 0):.2f}s", style={
                    'fontSize': '20px',
                    'fontWeight': '700',
                    'color': COLORS['warning']
                })
            ], style={
                'padding': '12px',
                'backgroundColor': '#F9FAFB',
                'borderRadius': '8px',
                'marginBottom': '12px',
                'border': f'1px solid {COLORS["border"]}'
            }),
            html.Div([
                html.Span('缓存状态', style={
                    'fontSize': '13px',
                    'color': '#6B7280',
                    'display': 'block',
                    'marginBottom': '4px'
                }),
                html.Span(stats.get('cache_status', 'N/A'), style={
                    'fontSize': '14px',
                    'fontWeight': '600',
                    'color': '#10B981' if stats.get('cache_status') == 'HIT' else '#6B7280'
                })
            ], style={
                'padding': '12px',
                'backgroundColor': '#F9FAFB',
                'borderRadius': '8px',
                'border': f'1px solid {COLORS["border"]}'
            })
        ])
    ])
