# 🔴 紧急：应用必须重启才能生效！

## 当前状态

✅ **代码已修复** - `src/web/callbacks/interaction.py` 已更新
❌ **应用未重启** - 仍在使用旧代码

## 证据

查看日志文件，完全没有以下日志输出：
```
Callback triggered by: lineage-graph.tapNodeData
Node clicked: table_name
```

这说明应用还在运行旧代码！

## 立即重启应用

### 方法1: 使用强制重启脚本（最简单）

**Windows:**
```bash
# 双击运行
force_restart.bat

# 或在命令行运行
.\force_restart.bat
```

**所有平台:**
```bash
python force_restart_all.py
```

这个脚本会：
1. 停止所有Python进程
2. 等待3秒
3. 在新窗口启动visualizer
4. 显示访问地址

### 方法2: 手动重启（最可靠）

#### 步骤1: 完全停止应用

**选项A - 使用任务管理器:**
1. 按 `Ctrl + Shift + Esc` 打开任务管理器
2. 找到所有 `python.exe` 和 `pythonw.exe` 进程
3. 右键 → 结束任务
4. 确认所有Python进程都已停止

**选项B - 使用命令行:**
```bash
# Windows
taskkill /F /IM python.exe
taskkill /F /IM pythonw.exe

# Linux/Mac
pkill -9 python
```

#### 步骤2: 等待3秒

确保进程完全停止

#### 步骤3: 启动新应用

```bash
python visualizer.py
```

#### 步骤4: 验证新代码已加载

在新启动的终端窗口中，应该看到：
```
Starting Data Lineage Visualizer...
Access the application at: http://localhost:8051
```

### 方法3: 如果应用在后台运行

如果你使用了 `pythonw` 或后台运行：

```bash
# 1. 查找进程ID
tasklist | findstr python

# 2. 记下PID，然后停止
taskkill /F /PID <进程ID>

# 3. 重新启动
python visualizer.py
```

## 验证修复是否生效

### 1. 检查日志输出

重启后，当你点击节点或边时，**终端窗口**应该显示：

**点击节点时:**
```
2026-01-19 14:51:10 - src.web.callbacks.interaction - INFO - Callback triggered by: lineage-graph.tapNodeData
2026-01-19 14:51:10 - src.web.callbacks.interaction - INFO - Node data: {'id': 'table_name', ...}
2026-01-19 14:51:10 - src.web.callbacks.interaction - INFO - Edge data: {...}
2026-01-19 14:51:10 - src.web.callbacks.interaction - INFO - Node clicked: table_name
```

**点击边时:**
```
2026-01-19 14:51:15 - src.web.callbacks.interaction - INFO - Callback triggered by: lineage-graph.tapEdgeData
2026-01-19 14:51:15 - src.web.callbacks.interaction - INFO - Node data: {...}
2026-01-19 14:51:15 - src.web.callbacks.interaction - INFO - Edge data: {'source': 'table_a', 'target': 'table_b', ...}
2026-01-19 14:51:15 - src.web.callbacks.interaction - INFO - Edge clicked: table_a -> table_b
```

### 2. 测试功能

1. 刷新浏览器（Ctrl+Shift+R）
2. 查询一个表的血缘关系
3. 点击节点 → 应该显示表信息 ✅
4. 点击边 → 应该显示边信息 ✅
5. 再点击节点 → 应该显示新表信息 ✅
6. 再点击边 → 应该显示新边信息 ✅

### 3. 如果还是不行

如果重启后仍然不显示日志，检查：

1. **确认进程已停止**
   ```bash
   tasklist | findstr python
   # 应该没有输出，或者只有你刚启动的进程
   ```

2. **确认代码已保存**
   ```bash
   # 检查文件修改时间
   dir src\web\callbacks\interaction.py
   # 应该显示最近的修改时间
   ```

3. **确认在正确的目录**
   ```bash
   # 应该在项目根目录
   dir visualizer.py
   # 应该能看到这个文件
   ```

4. **查看完整的日志文件**
   ```bash
   # 查看最后50行
   tail -50 log/vg.log

   # Windows PowerShell
   Get-Content log/vg.log -Tail 50
   ```

## 常见错误

### 错误1: "端口已被占用"
```
OSError: [Errno 98] Address already in use
```

**解决方案:** 旧进程还在运行，必须先停止：
```bash
# Windows
netstat -ano | findstr :8051
taskkill /F /PID <进程ID>

# Linux/Mac
lsof -i :8051
kill -9 <进程ID>
```

### 错误2: 日志中没有新的输出

**原因:** 应用没有真正重启

**解决方案:**
1. 使用任务管理器确认所有Python进程都已停止
2. 等待5秒
3. 重新启动

### 错误3: 浏览器显示旧界面

**原因:** 浏览器缓存

**解决方案:**
1. 按 `Ctrl + Shift + R` 硬刷新
2. 或清除浏览器缓存
3. 或使用隐身模式

## 总结

🔴 **关键步骤:**
1. ✅ 代码已修复
2. ❌ **必须完全停止应用**
3. ❌ **必须重新启动应用**
4. ❌ **必须刷新浏览器**
5. ✅ 查看日志验证

**如果看到 "Callback triggered by" 日志，说明修复已生效！**
**如果没有看到，说明应用还没有真正重启！**
