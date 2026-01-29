# 数据血缘可视化系统 - 图表不显示问题排查指南

## 问题诊断结果

根据系统诊断，后端功能完全正常：
- ✅ 数据库连接正常
- ✅ 有 3421 条血缘数据
- ✅ 图表元素生成正常
- ✅ Dash和Cytoscape库已正确安装

## 可能的原因和解决方案

### 1. 浏览器缓存问题（最常见）

**症状**: 页面加载正常，但图表区域空白

**解决方案**:
```bash
# 方法1: 硬刷新浏览器
Windows: Ctrl + Shift + R
Mac: Cmd + Shift + R

# 方法2: 清除浏览器缓存
Chrome: F12 -> Application -> Clear storage -> Clear site data
Firefox: F12 -> Storage -> Clear All

# 方法3: 使用隐身模式
Chrome: Ctrl + Shift + N
Firefox: Ctrl + Shift + P
```

### 2. JavaScript错误

**检查方法**:
1. 打开浏览器开发者工具 (F12)
2. 切换到 Console 标签
3. 查看是否有红色错误信息

**常见错误**:
- `Cytoscape is not defined` - Cytoscape库未加载
- `Cannot read property 'xxx' of undefined` - 数据格式问题
- `Failed to load resource` - 网络请求失败

### 3. 图表容器高度问题

**症状**: 图表区域高度为0，看不到内容

**验证方法**:
1. F12 -> Elements 标签
2. 找到 `<div id="lineage-graph">` 元素
3. 检查其 `height` 样式是否为 `550px`

**当前配置**:
```python
# src/web/components/graph.py:44
style={
    'width': '100%',
    'height': '550px',  # 应该是这个值
    'backgroundColor': '#FFFFFF'
}
```

### 4. Cytoscape渲染问题

**测试方法**:
1. 打开 `test_cytoscape.html` 文件（在项目根目录）
2. 如果这个测试页面能正常显示图表，说明Cytoscape本身没问题
3. 如果测试页面也不显示，可能是浏览器兼容性问题

**浏览器兼容性**:
- ✅ Chrome 90+
- ✅ Firefox 88+
- ✅ Edge 90+
- ❌ IE 11 (不支持)

### 5. 网络请求问题

**检查方法**:
1. F12 -> Network 标签
2. 刷新页面
3. 查看是否有失败的请求（红色）

**关键请求**:
- `/_dash-layout` - 应该返回 200
- `/_dash-dependencies` - 应该返回 200
- `/_dash-component-suites/...` - 应该返回 200 或 304

### 6. 数据格式问题

**验证方法**:
运行诊断脚本:
```bash
python test_graph_display.py
```

如果显示 "✅ 所有检查通过"，说明数据格式正常。

## 快速修复步骤

### 步骤1: 重启应用
```bash
# 停止当前运行的应用 (Ctrl+C)
# 重新启动
python visualizer.py
```

### 步骤2: 清除浏览器缓存
```
1. 按 Ctrl + Shift + Delete
2. 选择 "缓存的图片和文件"
3. 点击 "清除数据"
```

### 步骤3: 硬刷新页面
```
按 Ctrl + Shift + R (Windows)
或 Cmd + Shift + R (Mac)
```

### 步骤4: 检查浏览器控制台
```
1. 按 F12 打开开发者工具
2. 切换到 Console 标签
3. 查看是否有错误信息
4. 如果有错误，记录错误信息
```

### 步骤5: 测试Cytoscape
```
1. 用浏览器打开 test_cytoscape.html
2. 如果能看到图表，说明Cytoscape正常
3. 如果看不到，可能是浏览器兼容性问题
```

## 调试技巧

### 查看图表元素数据
在浏览器控制台输入:
```javascript
// 查看Dash组件状态
window.dash_clientside

// 查看Cytoscape实例（如果有）
cy
```

### 查看后端日志
```bash
# 查看最新的日志
tail -f log/vg.log

# 或在Windows上
Get-Content log/vg.log -Tail 50 -Wait
```

### 查看数据库数据
```sql
-- 检查血缘数据
SELECT COUNT(*) FROM table_lineage_scala;

-- 查看示例数据
SELECT * FROM table_lineage_scala
WHERE upstream_table != '' AND downstream_table != ''
LIMIT 10;
```

## 常见问题FAQ

### Q: 页面加载正常，但图表区域是空白的
A: 这通常是浏览器缓存问题。尝试硬刷新 (Ctrl+Shift+R) 或清除缓存。

### Q: 控制台显示 "Cytoscape is not defined"
A: Cytoscape库未正确加载。检查网络请求，确保所有组件库都成功加载。

### Q: 图表显示但没有节点
A: 可能是查询没有返回数据。检查：
1. 输入的表名是否正确
2. 数据库中是否有该表的血缘数据
3. 查询方向和深度是否合适

### Q: 图表显示但布局很乱
A: 尝试切换不同的布局算法：
- 力导向布局 (COSE) - 适合中等规模图表
- 层次布局 (Breadthfirst) - 适合有明确层次的图表
- 网格布局 (Grid) - 适合小规模图表

## 联系支持

如果以上方法都无法解决问题，请提供以下信息：
1. 浏览器类型和版本
2. 浏览器控制台的错误信息（截图）
3. 后端日志 (log/vg.log) 的最后50行
4. test_graph_display.py 的运行结果

## 附加资源

- Cytoscape.js 官方文档: https://js.cytoscape.org/
- Dash Cytoscape 文档: https://dash.plotly.com/cytoscape
- 项目GitHub: (如果有的话)
