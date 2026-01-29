# 血缘可视化工具

## 简介
这是一个用于跟踪和展示数据仓库表依赖关系的数据血缘可视化系统。

## 系统架构

### 核心组件
1. **visualizer.py** - 基于Dash的Web可视化应用
2. **auto_git_pull.py** - 自动Git同步 + 定时任务
3. **extract_service_dao_infoV9.py** - Service/DAO信息提取
4. **extract_lineage_from_scalaV11.py** - 血缘关系提取
5. **run.py** - 主入口（启动Web应用和定时任务）

### 数据库
- **数据库**: MySQL (localhost:3306)
- **数据库名**: service_dao
- **主要表**:
  - `service_dao_info` - Service/DAO/表映射
  - `table_lineage_scala` - 表血缘关系

## 使用方法

### 安装依赖
```bash
pip install -r requirements.txt
```

### 启动系统
```bash
python run.py
```

### 访问Web界面
- 地址: http://localhost:8051
- 功能:
  - 输入表名查询上游/下游血缘
  - 支持1-50层级查询
  - 多种布局算法（cose, grid, circle, breadthfirst）
  - 点击节点查看表详情
  - 点击边查看血缘关系

## 配置说明

### Git凭据配置
1. 在`config`目录下创建`git_config.ini`和`secret.key`
2. 使用Fernet加密存储Git凭据

### 仓库配置
默认同步以下仓库（develop-spark3分支）:
- dw-analytics-framework
- dw-scope-salecard
- dw-scope-mcn
- dw-scope-finance
- dw-scope-landingpage
- dw-scope-media
- dw-scope-newenegry
- dw-scope-useroperation
- dw-scope-data-warehouse

## 定时任务
- 每天凌晨03:00自动执行完整流程
- 流程: Git同步 → Service-DAO提取 → 血缘提取

## 注意事项
- Web应用运行在端口8051（非默认8050）
- 查询缓存30分钟过期
- 建议查询层级控制在1-10层
