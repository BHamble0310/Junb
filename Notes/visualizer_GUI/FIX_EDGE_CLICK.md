# 修复：点击边（箭头）不显示血缘信息

## 问题描述

点击表节点后能正常显示详细信息，但点击边（箭头）时不显示血缘关系信息。

## 问题原因

在 `src/web/callbacks/interaction.py` 的 `display_details` 回调函数中，当有两个 Input 时：
- `tapNodeData` - 节点点击事件
- `tapEdgeData` - 边点击事件

原来的代码使用简单的 `if node_data` / `elif edge_data` 判断，但这种方式有问题：
- 当点击节点后，`node_data` 会保留上次点击的值
- 再点击边时，虽然 `edge_data` 有值，但 `node_data` 也有值
- 导致总是进入节点处理分支，边的信息无法显示

## 解决方案

使用 `dash.callback_context` 来准确判断是哪个输入触发了回调：

```python
from dash import callback_context

# 获取触发回调的输入
triggered_id = callback_context.triggered[0]['prop_id']

# 判断是边点击还是节点点击
if triggered_id.endswith('tapEdgeData'):
    # 处理边点击
    logger.info(f"Edge clicked: {edge_data.get('source')} -> {edge_data.get('target')}")
    return format_edge_details(edge_data)
elif triggered_id.endswith('tapNodeData'):
    # 处理节点点击
    logger.info(f"Node clicked: {table_name}")
    return format_table_details(table_info)
```

## 修改的文件

- `src/web/callbacks/interaction.py` - 修复了 `display_details` 回调函数

## 如何应用修复

### 方法1: 重启应用（推荐）

```bash
# 1. 停止当前运行的应用
# 在运行visualizer.py的终端按 Ctrl+C

# 2. 重新启动应用
python visualizer.py
```

### 方法2: 使用后台任务重启

如果应用在后台运行：
```bash
# 查看后台任务
/tasks

# 停止任务（假设任务ID是 be1743b）
# 按 Ctrl+C 或使用 kill 命令

# 重新启动
python visualizer.py &
```

## 验证修复

1. 启动应用后，访问 http://localhost:8051
2. 输入表名并查询血缘关系
3. 点击图表中的节点（表），应该显示表的详细信息
4. 点击图表中的边（箭头），应该显示：
   - ⬆️ 上游表
   - ⬇️ 下游表
   - 📄 源文件

## 日志验证

修复后，点击边时应该在日志中看到：
```
Edge clicked: upstream_table -> downstream_table
```

点击节点时应该看到：
```
Node clicked: table_name
```

## 技术细节

### callback_context 的使用

`callback_context.triggered` 返回触发回调的输入列表，格式为：
```python
[
    {
        'prop_id': 'lineage-graph.tapEdgeData',  # 组件ID.属性名
        'value': {...}  # 触发时的值
    }
]
```

通过检查 `prop_id` 的结尾，我们可以准确判断是哪个事件触发了回调：
- `.tapNodeData` - 节点点击
- `.tapEdgeData` - 边点击

### 为什么不能用简单的 if/elif

```python
# ❌ 错误的方式
if node_data:
    # 处理节点
elif edge_data:
    # 处理边 - 永远不会执行，因为 node_data 总是有值
```

```python
# ✅ 正确的方式
if callback_context.triggered[0]['prop_id'].endswith('tapEdgeData'):
    # 处理边
elif callback_context.triggered[0]['prop_id'].endswith('tapNodeData'):
    # 处理节点
```

## 相关文档

- Dash Callback Context: https://dash.plotly.com/advanced-callbacks
- Dash Cytoscape Events: https://dash.plotly.com/cytoscape/events
