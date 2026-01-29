import dash
from dash import dcc, html, Input, Output, State, callback
import dash_cytoscape as cyto
import pymysql
import plotly.express as px
import plotly.graph_objects as go
import json
import time

# 数据库配置
DB_CONFIG = {
    'host': 'localhost',
    'user': 'root',
    'password': 'root',
    'database': 'service_dao'
}

# 初始化Dash应用
app = dash.Dash(__name__, suppress_callback_exceptions=True)
app.title = "血缘追踪"
server = app.server

# 全局样式配置
COLORS = {
    "primary": "#2563eb",       # 主色（蓝）
    "secondary": "#64748b",     # 辅助色（灰蓝）
    "success": "#10b981",       # 成功色（绿）
    "info": "#3b82f6",          # 信息色（亮蓝）
    "warning": "#f59e0b",       # 警告色（橙）
    "danger": "#ef4444",        # 危险色（红）
    "light": "#f8fafc",         # 浅色背景
    "dark": "#1e293b",          # 深色文本
    "card": "#ffffff",          # 卡片背景
    "border": "#e2e8f0"         # 边框色
}

FONTS = {
    "main": "Arial, 'Microsoft YaHei', sans-serif",
    "title_size": "1.5rem",
    "subtitle_size": "1.1rem",
    "content_size": "0.95rem",
    "small_size": "0.85rem"
}

# 全局存储：表详情缓存（血缘查询时同步填充）、边元数据
global_table_details_cache = {}  # key=表名，value=表详情HTML组件列表
global_edge_metadata = {}        # 边元数据存储
CACHE_EXPIRE_SECONDS = 30 * 60  # 缓存过期时间（30分钟）


# -------------------------- 1. 数据库工具函数 --------------------------
def connect_db():
    """数据库连接函数"""
    try:
        conn = pymysql.connect(
            host=DB_CONFIG['host'],
            user=DB_CONFIG['user'],
            password=DB_CONFIG['password'],
            database=DB_CONFIG['database'],
            charset='utf8mb4',
            cursorclass=pymysql.cursors.DictCursor
        )
        return conn
    except Exception as e:
        print(f"数据库连接错误: {e}")
        return None


def fetch_table_details_from_db(table_name, conn):
    """从数据库查询单个表的详情（无缓存逻辑，仅查库）"""
    details = []
    try:
        # 查询service_dao_info表（表映射信息）
        with conn.cursor() as cursor:
            sql = """SELECT service_name, dao_name, table_name_cn, full_table_name, 
                       idc_full_table_name, ali_table_name, tx_table_name, fineBiTableName 
                       FROM service_dao_info WHERE full_table_name = %s """
            cursor.execute(sql, (table_name,))
            results = cursor.fetchall()
            
            if results:
                details.append(html.H4("表映射信息（service_dao_info）", style={"color": COLORS["primary"], "margin": "0 0 12px 0"}))
                for result in results:
                    details.append(html.Div([
                        html.P(f"Service: {result['service_name'] or '未填写'}"),
                        html.P(f"DAO: {result['dao_name'] or '未填写'}"),
                        html.P(f"中文表名: {result['table_name_cn'] or '未填写'}"),
                        html.P(f"Hive表名: {result['full_table_name'] or '未填写'}"),
                        html.P(f"IDC表名: {result['idc_full_table_name'] or '未填写'}"),
                        html.P(f"阿里云表名: {result['ali_table_name'] or '未填写'}"),
                        html.P(f"腾讯云表名: {result['tx_table_name'] or '未填写'}"),
                        html.P(f"FineBI表名: {result['fineBiTableName'] or '未填写'}"),
                    ], style={"padding": "10px", "marginBottom": "10px", "border": f"1px solid {COLORS['border']}", "borderRadius": "4px"}))
            else:
                details.append(html.P("未找到该表在service_dao_info中的映射信息", style={"color": COLORS["secondary"]}))
        
        # 查询service_info表（关联Service信息）
        with conn.cursor() as cursor:
            sql = """SELECT s.service_name, s.dao_name, s.source_file 
                       FROM service_dao.service_info s 
                       JOIN service_dao.dao_info d ON s.dao_name = d.dao_name 
                       WHERE d.full_table_name = %s"""
            cursor.execute(sql, (table_name,))
            results = cursor.fetchall()
            
            if results:
                details.append(html.H4("关联Service信息", style={"color": COLORS["primary"], "margin": "20px 0 12px 0"}))
                for result in results:
                    details.append(html.Div([
                        html.P(f"Service名称: {result['service_name'] or '未填写'}"),
                        html.P(f"DAO名称: {result['dao_name'] or '未填写'}"),
                        html.P(f"源文件: {result['source_file'] or '未填写'}"),
                    ], style={"padding": "10px", "marginBottom": "10px", "border": f"1px solid {COLORS['border']}", "borderRadius": "4px"}))
        
        # 表字段信息（占位）
        details.append(html.H4("表字段信息", style={"color": COLORS["primary"], "margin": "20px 0 12px 0"}))
        details.append(html.P("字段信息暂未实现，等待数据源支持", style={"color": COLORS["warning"]}))

    except Exception as e:
        details = [html.P(f"查询错误: {str(e)}", style={"color": COLORS["danger"]})]
    
    return details


# -------------------------- 2. 血缘查询函数（核心：同步预加载表详情） --------------------------
def query_table_lineage(table_name, direction, levels):
    """查询表血缘关系，同步预加载所有相关表的详情到全局缓存"""
    conn = None
    try:
        conn = connect_db()
        if not conn:
            return [], [], "数据库连接失败"
        
        visited = set()
        nodes = []
        edges = []
        edge_metadata = {}
        current_tables = [(table_name, 0)]
        
        # 初始化：添加起始表+预加载详情
        visited.add(table_name)
        nodes.append({'data': {'id': table_name, 'label': table_name}, 'classes': 'start-node'})
        global global_table_details_cache
        global_table_details_cache[table_name] = fetch_table_details_from_db(table_name, conn)
        
        # 遍历查询上下游表，同步预加载详情
        for current_table, current_level in current_tables:
            if current_level >= levels:
                continue
            
            with conn.cursor() as cursor:
                if direction == 'upstream':
                    # 倒推上游
                    sql = "SELECT upstream_table, source_file FROM table_lineage_scala WHERE downstream_table = %s"
                    cursor.execute(sql, (current_table,))
                    results = cursor.fetchall()
                    
                    for result in results:
                        upstream_table = result['upstream_table']
                        source_file = result['source_file']
                        
                        if upstream_table and upstream_table not in visited:
                            visited.add(upstream_table)
                            current_tables.append((upstream_table, current_level + 1))
                            # 添加上游节点
                            nodes.append({'data': {'id': upstream_table, 'label': upstream_table}, 'classes': 'upstream-node'})
                            # 预加载上游表详情
                            global_table_details_cache[upstream_table] = fetch_table_details_from_db(upstream_table, conn)
                            # 添加边
                            edge_id = f"{upstream_table}->{current_table}"
                            edges.append({'data': {'id': edge_id, 'source': upstream_table, 'target': current_table}})
                            edge_metadata[edge_id] = {'source_file': source_file, 'direction': 'upstream'}
                else:
                    # 顺推下游
                    sql = "SELECT downstream_table, source_file FROM table_lineage_scala WHERE upstream_table = %s"
                    cursor.execute(sql, (current_table,))
                    results = cursor.fetchall()
                    
                    for result in results:
                        downstream_table = result['downstream_table']
                        source_file = result['source_file']
                        
                        if downstream_table and downstream_table not in visited:
                            visited.add(downstream_table)
                            current_tables.append((downstream_table, current_level + 1))
                            # 添加下游节点
                            nodes.append({'data': {'id': downstream_table, 'label': downstream_table}, 'classes': 'downstream-node'})
                            # 预加载下游表详情
                            global_table_details_cache[downstream_table] = fetch_table_details_from_db(downstream_table, conn)
                            # 添加边
                            edge_id = f"{current_table}->{downstream_table}"
                            edges.append({'data': {'id': edge_id, 'source': current_table, 'target': downstream_table}})
                            edge_metadata[edge_id] = {'source_file': source_file, 'direction': 'downstream'}
        
        # 更新全局边元数据
        global global_edge_metadata
        global_edge_metadata = edge_metadata
        
        return nodes, edges, ""
    
    except Exception as e:
        error_msg = f"查询错误: {str(e)}"
        print(error_msg)
        return [], [], error_msg
    
    finally:
        if conn:
            conn.close()


# -------------------------- 3. 页面布局 --------------------------
app.layout = html.Div(
    style={
        "fontFamily": FONTS["main"],
        "backgroundColor": COLORS["light"],
        "minHeight": "100vh",
        "padding": "20px 5%",
        "boxSizing": "border-box"
    },
    children=[
        html.Div(id='dummy-style-container', style={'display': 'none'}),
        
        # 页面标题区
        html.Div(
            style={
                "textAlign": "center",
                "marginBottom": "30px",
                "paddingBottom": "15px",
                "borderBottom": f"2px solid {COLORS['primary']}",
                "color": COLORS["dark"]
            },
            children=[
                html.H1("血缘可视化UI", style={"fontSize": FONTS["title_size"], "margin": "0 0 10px 0"}),
                html.P("支持表上下游血缘查询与可视化展示", style={"fontSize": FONTS["small_size"], "color": COLORS["secondary"], "margin": "0"})
            ]
        ),
        
        # 功能输入区
        html.Div(
            style={
                "backgroundColor": COLORS["card"],
                "borderRadius": "8px",
                "boxShadow": "0 4px 6px rgba(0,0,0,0.05)",
                "padding": "20px",
                "marginBottom": "30px"
            },
            children=[
                html.Div(
                    style={
                        "display": "flex",
                        "flexWrap": "wrap",
                        "alignItems": "center",
                        "gap": "15px",
                        "justifyContent": "center"
                    },
                    children=[
                        # 表名输入
                        html.Div(
                            style={"display": "flex", "alignItems": "center", "gap": "8px"},
                            children=[
                                html.Label("表名:", style={"fontSize": FONTS["content_size"], "whiteSpace": "nowrap"}),
                                dcc.Input(
                                    id='table-name',
                                    type='text',
                                    placeholder='请输入完整表名',
                                    style={
                                        "width": "220px",
                                        "height": "38px",
                                        "padding": "0 12px",
                                        "border": f"1px solid {COLORS['border']}",
                                        "borderRadius": "4px",
                                        "fontSize": FONTS["content_size"],
                                        "outline": "none"
                                    },
                                    className="input-focus"
                                )
                            ]
                        ),
                        
                        # 方向选择
                        html.Div(
                            style={"display": "flex", "alignItems": "center", "gap": "8px"},
                            children=[
                                html.Label("方向:", style={"fontSize": FONTS["content_size"], "whiteSpace": "nowrap"}),
                                dcc.Dropdown(
                                    id='direction',
                                    options=[
                                        {'label': '查询上游', 'value': 'upstream'},
                                        {'label': '查询下游', 'value': 'downstream'}
                                    ],
                                    value='upstream',
                                    style={"width": "140px", "height": "38px", "fontSize": FONTS["content_size"]},
                                    clearable=False
                                )
                            ]
                        ),
                        
                        # 层级输入
                        html.Div(
                            style={"display": "flex", "alignItems": "center", "gap": "8px"},
                            children=[
                                html.Label("层级:", style={"fontSize": FONTS["content_size"], "whiteSpace": "nowrap"}),
                                dcc.Input(
                                    id='levels',
                                    type='number',
                                    value=1,
                                    min=1,
                                    max=50,
                                    style={
                                        "width": "100px",
                                        "height": "38px",
                                        "padding": "0 12px",
                                        "border": f"1px solid {COLORS['border']}",
                                        "borderRadius": "4px",
                                        "fontSize": FONTS["content_size"]
                                    }
                                )
                            ]
                        ),
                        
                        # 查询按钮
                        html.Button(
                            '查询血缘',
                            id='query-button',
                            n_clicks=0,
                            style={
                                "width": "100px",
                                "height": "38px",
                                "backgroundColor": COLORS["primary"],
                                "color": "white",
                                "border": "none",
                                "borderRadius": "4px",
                                "fontSize": FONTS["content_size"],
                                "cursor": "pointer"
                            },
                            className="btn-hover"
                        ),
                        
                        # 布局选择
                        html.Div(
                            style={"display": "flex", "alignItems": "center", "gap": "8px", "marginLeft": "20px"},
                            children=[
                                html.Label("布局:", style={"fontSize": FONTS["content_size"], "whiteSpace": "nowrap"}),
                                dcc.Dropdown(
                                    id='layout-dropdown',
                                    options=[
                                        {'label': '分层布局', 'value': 'cose'},
                                        {'label': '网格布局', 'value': 'grid'},
                                        {'label': '圆形布局', 'value': 'circle'},
                                        {'label': '宽树布局', 'value': 'breadthfirst'}
                                    ],
                                    value='cose',
                                    style={"width": "160px", "height": "38px", "fontSize": FONTS["content_size"]},
                                    clearable=False
                                )
                            ]
                        ),
                        
                        # 刷新按钮
                        html.Button(
                            '清空缓存',
                            id='refresh-button',
                            n_clicks=0,
                            style={
                                "width": "100px",
                                "height": "38px",
                                "backgroundColor": COLORS["danger"],
                                "color": "white",
                                "border": "none",
                                "borderRadius": "4px",
                                "fontSize": FONTS["content_size"],
                                "cursor": "pointer"
                            },
                            className="btn-hover"
                        )
                    ]
                )
            ]
        ),
        
        # 核心内容区（图形+信息）
        html.Div(
            style={
                "width": "100%",
                "marginBottom": "30px",
                "display": "flex",
                "gap": "30px",
                "boxSizing": "border-box"
            },
            children=[
                # 图形区域（左侧70%）
                html.Div(
                    style={"width": "70%", "boxSizing": "border-box"},
                    children=[
                        html.Div(
                            style={
                                "backgroundColor": COLORS["card"],
                                "borderRadius": "8px",
                                "boxShadow": "0 4px 6px rgba(0,0,0,0.05)",
                                "padding": "15px",
                                "height": "630px",
                                "boxSizing": "border-box",
                                "border": f"1px solid {COLORS['border']}"
                            },
                            children=[
                                cyto.Cytoscape(
                                    id='cytoscape-graph',
                                    elements=[],
                                    layout={'name': 'cose'},
                                    style={'width': '100%', 'height': '600px'},
                                    stylesheet=[
                                        # 节点样式
                                        {
                                            'selector': 'node',
                                            'style': {
                                                'label': 'data(label)',
                                                'background-color': COLORS["info"],
                                                'color': 'white',
                                                'text-valign': 'center',
                                                'text-halign': 'center',
                                                'font-size': '12px',
                                                'width': 'label',
                                                'height': 'label',
                                                'padding': '12px 15px',
                                                'border-width': '2px',
                                                'border-color': COLORS["primary"],
                                                'shape': 'round-rectangle',
                                                'border-radius': '6px'
                                            }
                                        },
                                        {
                                            'selector': 'node:selected',
                                            'style': {
                                                'background-color': COLORS["danger"],
                                                'border-color': COLORS["danger"],
                                                'border-width': '3px'
                                            }
                                        },
                                        {
                                            'selector': '.start-node',
                                            'style': {'background-color': COLORS["success"], 'border-color': COLORS["success"]}
                                        },
                                        {
                                            'selector': '.upstream-node',
                                            'style': {'background-color': COLORS["info"]}
                                        },
                                        {
                                            'selector': '.downstream-node',
                                            'style': {'background-color': COLORS["warning"]}
                                        },
                                        # 边样式
                                        {
                                            'selector': 'edge',
                                            'style': {
                                                'width': 2.5,
                                                'line-color': COLORS["secondary"],
                                                'target-arrow-color': COLORS["secondary"],
                                                'target-arrow-shape': 'triangle',
                                                'curve-style': 'bezier'
                                            }
                                        },
                                        {
                                            'selector': 'edge:selected',
                                            'style': {
                                                'line-color': COLORS["warning"],
                                                'target-arrow-color': COLORS["warning"],
                                                'width': 4
                                            }
                                        }
                                    ],
                                    responsive=True
                                )
                            ]
                        )
                    ]
                ),
                
                # 信息区域（右侧30%）
                html.Div(
                    style={"width": "30%", "boxSizing": "border-box"},
                    children=[
                        html.Div(
                            style={
                                "backgroundColor": COLORS["card"],
                                "borderRadius": "8px",
                                "boxShadow": "0 4px 6px rgba(0,0,0,0.05)",
                                "padding": "15px",
                                "height": "630px",
                                "boxSizing": "border-box",
                                "display": "flex",
                                "flexDirection": "column",
                                "border": f"1px solid {COLORS['border']}"
                            },
                            children=[
                                html.H3(
                                    id='info-title',
                                    children='表信息/血缘关系信息',
                                    style={
                                        "textAlign": "center",
                                        "color": COLORS["dark"],
                                        "fontSize": FONTS["subtitle_size"],
                                        "marginTop": "0",
                                        "marginBottom": "15px",
                                        "paddingBottom": "10px",
                                        "borderBottom": f"1px solid {COLORS['border']}",
                                        "flexShrink": "0"
                                    }
                                ),
                                html.Div(
                                    id='table-info',
                                    style={
                                        "padding": "10px",
                                        "backgroundColor": COLORS["light"],
                                        "borderRadius": "6px",
                                        "flexGrow": "1",
                                        "overflowY": "auto",
                                        "fontSize": FONTS["content_size"],
                                        "lineHeight": "1.6",
                                        "boxSizing": "border-box"
                                    }
                                )
                            ]
                        )
                    ]
                )
            ]
        ),
        
        # 错误提示区
        html.Div(
            id='error-message',
            style={
                "clear": "both",
                "textAlign": "left",
                "color": COLORS["danger"],
                "fontSize": FONTS["content_size"],
                "backgroundColor": "rgba(239,68,68,0.05)",
                "padding": "10px 15px",
                "borderRadius": "4px",
                "borderLeft": f"4px solid {COLORS['danger']}",
                "maxWidth": "1200px",
                "margin": "0 auto",
                "visibility": "hidden", 
                "height": "0",            
                "transition": "visibility 0.2s, height 0.2s"
            }
        ),
        
        # 底部版权信息
        html.Div(
            style={
                "clear": "both",
                "textAlign": "center",
                "marginTop": "40px",
                "color": COLORS["secondary"],
                "fontSize": FONTS["small_size"],
                "paddingTop": "15px",
                "borderTop": f"1px solid {COLORS['border']}"
            },
            children=[
                html.P("表血缘关系可视化工具 © 2025", style={"margin": "0"})
            ]
        )
    ]
)


# -------------------------- 4. 客户端样式回调（hover/focus/滚动条） --------------------------
app.clientside_callback(
    """
    function() {
        const styleTag = document.createElement('style');
        styleTag.textContent = `
            .input-focus:focus {
                border-color: #2563eb !important;
                box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1) !important;
            }
            .btn-hover:hover {
                opacity: 0.9 !important;
                transform: translateY(-2px) !important;
                box-shadow: 0 4px 8px rgba(0,0,0,0.15) !important;
            }
            .btn-hover:active {
                transform: translateY(0) !important;
            }
            ::-webkit-scrollbar {
                width: 8px;
                height: 8px;
            }
            ::-webkit-scrollbar-track {
                background: #f1f5f9;
                border-radius: 4px;
            }
            ::-webkit-scrollbar-thumb {
                background: #cbd5e1;
                border-radius: 4px;
            }
            ::-webkit-scrollbar-thumb:hover {
                background: #94a3b8;
            }
        `;
        document.head.appendChild(styleTag);
        return null;
    }
    """,
    Output('dummy-style-container', 'children'),
    Input('table-name', 'id')
)


# -------------------------- 5. 图形更新回调 --------------------------
@callback(
    [Output('cytoscape-graph', 'elements'),
     Output('cytoscape-graph', 'layout'),
     Output('error-message', 'children'),
     Output('error-message', 'style')],  
    [Input('query-button', 'n_clicks'),
     Input('layout-dropdown', 'value'),
     Input('refresh-button', 'n_clicks')],
    [State('table-name', 'value'),
     State('direction', 'value'),
     State('levels', 'value')]
)
def update_graph(n_clicks_query, layout_value, n_clicks_refresh, table_name, direction, levels):
    ctx = dash.callback_context
    if not ctx.triggered:
        # 初始状态：错误提示隐藏
        default_error_style = {
            "clear": "both",
            "textAlign": "left",
            "color": COLORS["danger"],
            "fontSize": FONTS["content_size"],
            "backgroundColor": "rgba(239,68,68,0.05)",
            "padding": "10px 15px",
            "borderRadius": "4px",
            "borderLeft": f"4px solid {COLORS['danger']}",
            "maxWidth": "1200px",
            "margin": "0 auto",
            "visibility": "hidden",
            "height": "0"
        }
        return [], {'name': 'cose'}, '', default_error_style
    
    trigger_id = ctx.triggered[0]['prop_id'].split('.')[0]
    # 错误提示基础样式（显示时用）
    show_error_style = {
        "clear": "both",
        "textAlign": "left",
        "color": COLORS["danger"],
        "fontSize": FONTS["content_size"],
        "backgroundColor": "rgba(239,68,68,0.05)",
        "padding": "10px 15px",
        "borderRadius": "4px",
        "borderLeft": f"4px solid {COLORS['danger']}",
        "maxWidth": "1200px",
        "margin": "0 auto",
        "visibility": "visible",
        "height": "auto"
    }
    # 错误提示隐藏样式
    hide_error_style = {**show_error_style, "visibility": "hidden", "height": "0"}
    
    # 1. 刷新视图：清空图形、缓存，隐藏错误提示
    if trigger_id == 'refresh-button':
        global global_table_details_cache, global_edge_metadata
        global_table_details_cache = {}
        global_edge_metadata = {}
        return [], {'name': layout_value}, '', hide_error_style
    
    # 2. 切换布局：仅更新布局，隐藏错误提示
    if trigger_id == 'layout-dropdown':
        return dash.no_update, {'name': layout_value}, '', hide_error_style
    
    # 3. 查询血缘：无成功提示，仅错误时显示
    if trigger_id == 'query-button' and table_name:
        if not isinstance(levels, int) or levels < 1 or levels > 50:
            return [], {'name': layout_value}, "层级必须是1-10之间的整数", show_error_style
        
        nodes, edges, message = query_table_lineage(table_name, direction, levels)
        if message:  # 仅当有错误信息时，显示错误提示
            return [], {'name': layout_value}, message, show_error_style
        else:        # 无信息（查询成功），隐藏错误提示
            return nodes + edges, {'name': layout_value}, '', hide_error_style
    
    # 默认：隐藏错误提示
    return [], {'name': layout_value}, '', hide_error_style


# -------------------------- 6. 节点/边点击回调（读缓存） --------------------------
@callback(
    [Output('table-info', 'children'),
     Output('info-title', 'children'),
     Output('cytoscape-graph', 'tapNodeData'),
     Output('cytoscape-graph', 'tapEdgeData')],
    [Input('cytoscape-graph', 'tapNodeData'),
     Input('cytoscape-graph', 'tapEdgeData')]
)
def display_node_info(node_data, edge_data):
    ctx = dash.callback_context
    if not ctx.triggered:
        # 初始提示
        default_info = [html.Div([
            html.I(className="fa fa-hand-pointer-o", style={"fontSize": "2rem", "marginBottom": "10px"}),
            html.P("请点击图形中的表节点或血缘关系边以查看详细信息")
        ], style={"textAlign": "center", "paddingTop": "120px", "color": COLORS["secondary"]})]
        return default_info, "表信息/血缘关系信息", None, None
    
    trigger_prop = ctx.triggered[0]['prop_id'].split('.')[1]
    
    # 点击节点：读全局缓存（无数据库查询）
    if trigger_prop == 'tapNodeData' and node_data:
        table_name = node_data['label']
        global global_table_details_cache
        if table_name in global_table_details_cache:
            return global_table_details_cache[table_name], f"表信息: {table_name}", node_data, None
        # 极端情况：缓存丢失，降级查库
        else:
            conn = connect_db()
            details = fetch_table_details_from_db(table_name, conn) if conn else [html.P("数据库连接失败", style={"color": COLORS["danger"]})]
            if conn:
                conn.close()
            return details, f"表信息: {table_name}", node_data, None
    
    # 点击边：
    elif trigger_prop == 'tapEdgeData' and edge_data:
        edge_id = edge_data['id']
        global global_edge_metadata
        edge_metadata = global_edge_metadata
        
        if edge_id in edge_metadata:
            metadata = edge_metadata[edge_id]
            source_file = metadata.get('source_file', '未知')
            direction = metadata.get('direction', '未知')
            direction_text = '上游' if direction == 'upstream' else '下游'
            
            info = [
                html.H4("血缘关系信息", style={"color": COLORS["primary"], "margin": "0 0 12px 0"}),
                html.Div([
                    html.P(f"关系ID: {edge_id}"),
                    html.P(f"关系方向: {direction_text}"),
                    html.P(f"源文件: {source_file or '未知'}"),
                    html.P(f"源表: {edge_data['source']}"),
                    html.P(f"目标表: {edge_data['target']}"),
                ], style={"padding": "10px", "border": f"1px solid {COLORS['border']}", "borderRadius": "4px"})
            ]
            return info, "血缘关系信息", None, edge_data
        else:
            return [html.P("未找到该血缘关系的详细信息", style={"color": COLORS["secondary"]})], "血缘关系信息", None, edge_data
    
    # 默认提示
    default_info = [html.P("未获取到有效信息", style={"color": COLORS["secondary"]})]
    return default_info, "表信息/血缘关系信息", None, None


def run_app():
    app.run(debug=False, port=8051, host='0.0.0.0')

# if __name__ == "__main__":
#     run_app()