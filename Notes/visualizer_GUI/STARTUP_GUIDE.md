# 启动方式说明

## 与原系统完全一致 ✅

新系统保持了与原系统完全相同的启动方式。

## 启动方式

### 方式 1: 使用 run.py（推荐，与原系统一致）

```bash
python run.py
```

**功能**:
- 同时启动两个进程：
  1. **Web 可视化应用** (端口 8051)
  2. **自动化数据管道** (每天凌晨 3:00 执行)

**执行流程**:
```
启动 run.py
    ├─ 进程1: Web 应用 (visualizer.py)
    │   └─ 访问 http://localhost:8051 查看血缘图
    │
    └─ 进程2: 自动化管道 (auto_git_pull.py)
        ├─ 立即执行一次完整流程
        │   ├─ Git 同步 (9个仓库)
        │   ├─ Service-DAO 提取
        │   └─ 血缘提取
        │
        └─ 每天 03:00 自动执行
```

**输出示例**:
```
============================================================
Starting Data Lineage Visualization System
============================================================
Process 1: Web Application
  - URL: http://localhost:8051
  - Features: Interactive lineage visualization

Process 2: Automated Pipeline
  - Schedule: Daily at 03:00
  - Tasks: Git sync → Service-DAO extraction → Lineage extraction
  - First run: Immediately on startup

Press Ctrl+C to stop both processes
============================================================
```

---

### 方式 2: 单独启动 Web 应用

```bash
python visualizer.py
```

**功能**:
- 仅启动 Web 可视化应用
- 访问 http://localhost:8051

**适用场景**:
- 只需要查看血缘图
- 不需要自动更新数据

---

### 方式 3: 单独运行数据管道

#### 3.1 运行一次（手动触发）

```bash
python auto_git_pull.py
```

**功能**:
- 执行一次完整的数据提取流程
- 执行完成后退出

**适用场景**:
- 手动更新数据
- 测试数据提取

#### 3.2 启动调度器（定时执行）

```bash
python auto_git_pull.py --schedule
```

**功能**:
- 启动调度器
- 立即执行一次
- 每天 03:00 自动执行

**适用场景**:
- 需要定时更新数据
- 不需要 Web 界面

---

## 启动方式对比

| 启动方式 | Web应用 | 自动管道 | 立即执行 | 定时执行 | 推荐场景 |
|---------|---------|---------|---------|---------|---------|
| `python run.py` | ✅ | ✅ | ✅ | ✅ (03:00) | **生产环境（推荐）** |
| `python visualizer.py` | ✅ | ❌ | ❌ | ❌ | 仅查看血缘图 |
| `python auto_git_pull.py` | ❌ | ✅ | ✅ | ❌ | 手动更新数据 |
| `python auto_git_pull.py --schedule` | ❌ | ✅ | ✅ | ✅ (03:00) | 仅定时更新 |

---

## 后台运行（Windows）

### 使用 pythonw.exe

```bash
# 后台运行 Web 应用
pythonw.exe visualizer.py

# 后台运行完整系统
pythonw.exe run.py
```

### 使用 Windows 任务计划程序

1. 打开"任务计划程序"
2. 创建基本任务
3. 触发器：系统启动时
4. 操作：启动程序
   - 程序：`python.exe`
   - 参数：`D:\Notes\visualizer_GUI\run.py`
   - 起始于：`D:\Notes\visualizer_GUI`

---

## 停止运行

### 前台运行

```
按 Ctrl+C
```

### 后台运行

```bash
# Windows: 查找并结束进程
tasklist | findstr python
taskkill /PID <进程ID> /F
```

---

## 日志查看

```bash
# 实时查看日志
tail -f log/vg.log

# Windows PowerShell
Get-Content log\vg.log -Wait -Tail 50
```

---

## 配置修改

### 修改定时执行时间

编辑 `config/git_config.ini`:

```ini
[scheduler]
run_time = 03:00
timezone = Asia/Shanghai
run_on_startup = True
```

### 修改 Web 应用端口

编辑 `config/git_config.ini`:

```ini
[web]
port = 8051
cache_ttl = 1800
debug = False
```

---

## 常见问题

### Q1: run.py 启动后立即执行数据提取吗？

**A**: 是的。自动化管道会在启动时立即执行一次完整流程（Git 同步 → Service-DAO 提取 → 血缘提取），然后每天 03:00 自动执行。

### Q2: 如何只启动 Web 应用，不执行数据提取？

**A**: 使用 `python visualizer.py`

### Q3: 如何手动触发一次数据提取？

**A**: 使用 `python auto_git_pull.py`（执行一次后退出）

### Q4: 原系统的 run.py 还能用吗？

**A**: 能用！新系统完全兼容原系统的 `run.py` 启动方式。

### Q5: 如何验证自动化管道是否正常运行？

**A**: 查看日志文件 `log/vg.log`，应该看到：
```
Service cache initialized: X mappings loaded
Extracted Y lineage relationships
Pipeline completed successfully
```

---

## 与原系统的兼容性

| 功能 | 原系统 | 新系统 | 兼容性 |
|------|--------|--------|--------|
| `python run.py` | ✅ | ✅ | ✅ 100% |
| 双进程启动 | ✅ | ✅ | ✅ 100% |
| 立即执行一次 | ✅ | ✅ | ✅ 100% |
| 每天 03:00 执行 | ✅ | ✅ | ✅ 100% |
| Web 端口 8051 | ✅ | ✅ | ✅ 100% |
| 日志文件位置 | ✅ | ✅ | ✅ 100% |
| 配置文件格式 | ✅ | ✅ | ✅ 100% |

---

## 总结

**推荐启动方式**（与原系统一致）:

```bash
python run.py
```

这将启动完整的数据血缘可视化系统，包括：
- ✅ Web 可视化界面 (http://localhost:8051)
- ✅ 自动化数据管道（立即执行 + 每天 03:00）
- ✅ 完全兼容原系统行为

**无需任何修改，直接使用原来的启动方式即可！** 🎉
