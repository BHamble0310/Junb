# 修复边点击问题 - 完整指南

## 问题描述

点击表节点后能正常显示详细信息，但点击边（箭头）后再点击节点，或者来回切换点击时，无法正常显示对应的信息。

## 根本原因

在Dash Cytoscape中，`tapNodeData` 和 `tapEdgeData` 的行为是：
- 点击节点时：`tapNodeData` 更新为新值，`tapEdgeData` **保留之前的值**
- 点击边时：`tapEdgeData` 更新为新值，`tapNodeData` **保留之前的值**

原来的代码使用简单的 `if node_data` / `elif edge_data` 判断，导致：
1. 点击节点后，`node_data` 有值
2. 再点击边时，虽然 `edge_data` 更新了，但 `node_data` 仍然有值
3. 代码总是进入第一个 `if node_data` 分支
4. 边的信息永远无法显示

## 解决方案

使用 `callback_context.triggered[0]['prop_id']` 来判断**哪个属性触发了回调**：

```python
from dash import callback_context

# 获取触发回调的属性
triggered_prop = callback_context.triggered[0]['prop_id']

# 判断是边点击还是节点点击
if 'tapEdgeData' in triggered_prop:
    # 处理边点击
    return format_edge_details(edge_data)
elif 'tapNodeData' in triggered_prop:
    # 处理节点点击
    return format_table_details(table_info)
```

## 已修改的文件

✅ `src/web/callbacks/interaction.py` - 已修复 `display_details` 回调函数

## 重启应用（必须！）

**重要**: 修改代码后必须重启应用才能生效！

### 方法1: 手动重启（推荐）

```bash
# 步骤1: 停止应用
# 在运行 visualizer.py 的终端窗口按 Ctrl+C

# 步骤2: 重新启动
python visualizer.py

# 步骤3: 刷新浏览器
# 在浏览器中按 Ctrl+Shift+R 硬刷新
```

### 方法2: 使用任务管理器

```
1. 打开任务管理器 (Ctrl+Shift+Esc)
2. 找到 python.exe 或 pythonw.exe 进程
3. 结束进程
4. 重新运行: python visualizer.py
5. 刷新浏览器
```

### 方法3: 使用重启脚本

```bash
python restart_simple.py
```

## 验证修复

重启应用后，测试以下场景：

### 测试场景1: 点击节点
1. 查询一个表的血缘关系
2. 点击图表中的节点（表）
3. ✅ 应该显示表的详细信息（DAO名称、服务名称等）

### 测试场景2: 点击边
1. 查询一个表的血缘关系
2. 点击图表中的边（箭头）
3. ✅ 应该显示边的信息：
   - ⬆️ 上游表
   - ⬇️ 下游表
   - 📄 源文件

### 测试场景3: 来回切换
1. 点击节点 → 显示表信息 ✅
2. 点击边 → 显示边信息 ✅
3. 再点击另一个节点 → 显示新表信息 ✅
4. 再点击另一条边 → 显示新边信息 ✅

## 查看日志验证

修复后，日志中应该看到详细的调试信息：

```
Callback triggered by: lineage-graph.tapNodeData
Node data: {'id': 'table_name', ...}
Edge data: {...}
Node clicked: table_name
```

或

```
Callback triggered by: lineage-graph.tapEdgeData
Node data: {...}
Edge data: {'source': 'table_a', 'target': 'table_b', ...}
Edge clicked: table_a -> table_b
```

## 常见问题

### Q: 我重启了应用，但问题依然存在
A: 请确保：
1. 应用确实已经停止（检查任务管理器）
2. 重新启动了应用
3. 浏览器已经硬刷新（Ctrl+Shift+R）
4. 检查日志中是否有 "Callback triggered by" 的信息

### Q: 日志中没有看到 "Callback triggered by"
A: 说明应用还在使用旧代码，请：
1. 完全停止应用
2. 确认 `src/web/callbacks/interaction.py` 文件已保存
3. 重新启动应用

### Q: 点击边时没有任何反应
A: 检查：
1. 浏览器控制台（F12）是否有JavaScript错误
2. 日志中是否有错误信息
3. 边是否真的被点击了（边比较细，可能不好点）

### Q: 如何确认代码已更新？
A: 查看日志文件 `log/vg.log`，应该能看到：
```
Callback triggered by: lineage-graph.tapEdgeData
```
如果看到这行，说明新代码已生效。

## 技术细节

### callback_context.triggered 的结构

```python
[
    {
        'prop_id': 'lineage-graph.tapEdgeData',  # 组件ID.属性名
        'value': {...}  # 触发时的值
    }
]
```

### 为什么不能用 if/elif 判断

```python
# ❌ 错误的方式
if node_data:
    # 处理节点
elif edge_data:
    # 永远不会执行，因为 node_data 总是有值

# ✅ 正确的方式
if 'tapEdgeData' in triggered_prop:
    # 处理边
elif 'tapNodeData' in triggered_prop:
    # 处理节点
```

### 数据保留机制

Dash Cytoscape的设计：
- `tapNodeData` 和 `tapEdgeData` 都会保留最后一次点击的值
- 只有通过 `callback_context.triggered` 才能知道是哪个触发了回调
- 这是Dash的标准行为，不是bug

## 测试脚本

运行测试脚本验证逻辑：
```bash
python test_edge_callback.py
```

应该看到所有场景都显示 "✓ 正确"。

## 相关文档

- Dash Callback Context: https://dash.plotly.com/advanced-callbacks
- Dash Cytoscape Events: https://dash.plotly.com/cytoscape/events
- Dash Multiple Inputs: https://dash.plotly.com/basic-callbacks#dash-app-with-multiple-inputs

## 总结

1. ✅ 代码已修复
2. ⚠️ **必须重启应用**
3. ✅ 重启后刷新浏览器
4. ✅ 测试所有场景
5. ✅ 检查日志确认

如果按照以上步骤操作后问题仍然存在，请提供：
1. 浏览器控制台的错误信息（F12 → Console）
2. 日志文件的最后50行（log/vg.log）
3. 具体的操作步骤和预期行为
