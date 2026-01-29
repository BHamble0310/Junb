# Claude Skills 开发指南

## 一、Skills 是什么

Skills 是模块化的知识包，能将专业知识、工作流程打包成可复用模块，在相关任务时**自动激活**。

**核心价值**: 一次打包，永久复用——不再每次都花费 token 重复指令。

### Skills vs Sub-Agents vs MCP

| 特性 | Skills | Sub-Agents | MCP |
|------|--------|------------|-----|
| 目的 | 专业知识/工作流程 | 自主处理复杂子任务 | 连接外部工具和数据源 |
| 调用方式 | 自动发现（基于上下文） | 父代理显式生成 | 工具调用 |
| 复杂度 | 低 | 中等 | 中-高 |
| 适用场景 | 代码审查、部署流程等 | 研究、探索任务 | API、数据库集成 |

---

## 二、三大核心原则

### 原则1：简洁至上
- Claude 已经很聪明，**只提供它缺失的信息**
- 对每条信息问：「Claude 真的需要这个吗？」
- **优先用简洁示例，而非冗长说明**

### 原则2：设定合适的自由度

| 自由度 | 场景 | 实现方式 |
|--------|------|----------|
| 高 | 多种有效方法 | 基于文本的指令 |
| 中 | 存在首选模式 | 伪代码或参数化脚本 |
| 低 | 脆弱操作，一致性关键 | 特定脚本，少量参数 |

### 原则3：渐进式披露（三级加载）

| 级别 | 内容 | 加载时机 |
|------|------|----------|
| 第一级 | YAML 元数据（name/description） | 始终加载（~100 token） |
| 第二级 | SKILL.md 主体 | 触发时加载（<500行/5k token） |
| 第三级 | scripts/references/assets | 按需加载（无限容量） |

---

## 三、文件结构

```
skill-name/
├── SKILL.md          # 必需
└── 打包资源/          # 可选
    ├── scripts/      # 可执行脚本
    ├── references/   # 参考文档
    └── assets/       # 模板/资产
```

### SKILL.md 格式

```yaml
---
name: your-skill-name          # 小写，允许连字符，≤64字符
description: 做什么 + 何时用   # ≤1024字符，必须包含 WHAT 和 WHEN
---

# Skill Name

## Getting Started
[基本步骤]

## Core Workflows
[分步程序]

## Extended Capabilities
- **Feature A**: See [file.md](references/file.md)

## Examples
[输入/输出示例]
```

**关键**: `description` 是触发的关键，告诉 Claude 何时使用——主体只在触发后加载！

### 打包资源说明

| 目录 | 用途 | 何时使用 |
|------|------|----------|
| `scripts/` | 可执行代码 | 重复代码、需确定性结果、易错操作 |
| `references/` | 参考文档 | 数据库架构、API文档、领域知识 |
| `assets/` | 输出资源 | 模板、品牌资产、样板代码 |

**注意**: 信息只能在 SKILL.md 或 references 中——不能同时存在！

### 不应包含的文件
- README.md / INSTALLATION_GUIDE.md / CHANGELOG.md 等
- Skill 只包含 AI 完成工作所需内容

---

## 四、六步创建流程

### 步骤1：收集使用示例
询问：
- 「这个技能应该支持什么功能？」
- 「用户会说什么来触发？」

示例：
> 「从图像中去除红眼」「旋转 90 度」「调整为 800x600」

### 步骤2：规划可复用内容
分析每个示例，识别需要的脚本/参考/资产：

| 示例查询 | 分析 | 资源 |
|----------|------|------|
| 「旋转 PDF」 | 每次重写相同代码 | scripts/rotate.py |
| 「构建待办应用」 | 需要相同样板 | assets/template/ |
| 「多少用户登录」 | 需要发现架构 | references/schema.md |

### 步骤3：初始化 Skill
```bash
# 使用脚本
scripts/init_skill.py <skill-name> --path <output-dir>

# 或手动
mkdir -p my-skill/{scripts,references,assets}
touch my-skill/SKILL.md
```

### 步骤4：编写内容
1. 先实现步骤2中识别的脚本/参考/资产
2. **测试所有脚本确保可运行**
3. 编写 SKILL.md（使用祈使句）

### 步骤5：打包验证
```bash
scripts/package_skill.py <path/to/skill-folder>
```
自动验证：YAML格式、命名、描述完整性、文件结构

### 步骤6：基于使用迭代
- 在真实任务上使用
- 识别瓶颈与低效
- **即时反馈，即刻迭代**

---

## 五、高级模式

### 渐进式披露模式

**模式1：高级指南 + 参考资料**
```markdown
## Quickstart
[代码示例]

## Additional Capabilities
- **表单填写**: See [FORMS.md](references/forms.md)
```

**模式2：领域特定组织**
```
bigquery-skill/
├── SKILL.md
└── references/
    ├── finance.md
    ├── sales.md
    └── product.md
```
用户问销售指标时，Claude 只读 `sales.md`

**模式3：框架/变体组织**
```
cloud-deploy/
├── SKILL.md
└── references/
    ├── aws.md
    ├── gcp.md
    └── azure.md
```

### 工作流模式

**顺序工作流**：先给概览，再分步骤
```markdown
## 填写 PDF 表单
此过程涉及 5 个步骤：
1. 分析表单结构
2. 创建字段映射
...

### 步骤 1: 分析表单结构
[详细指令]
```

**条件工作流**：决策分支
```markdown
首先，确定任务类型：
- **创建新文档**: 转到 A 节
- **编辑现有文档**: 转到 B 节

### A 节: 创建新文档
[步骤]
```

### 输出模式

**模板模式（严格）**
```markdown
## 报告格式
始终使用这个确切结构：
### 执行摘要
[2-3 句总结]
### 主要发现
1. [发现]
```

**示例模式**（风格一致性）
```markdown
**输入**: 添加用户认证
**输出**: feat(auth): 实现基于 JWT 的用户认证
```

> 示例比描述更能帮助 Claude 理解你期望的风格！

---

## 六、重要指南

### 结构建议
- 避免深度嵌套引用，保持只距 SKILL.md 一层
- 文件超过 100 行时，顶部加目录

### 存储位置
- **个人技能**: `~/.claude/skills/skill-name/SKILL.md`
- **项目技能**: `.claude/skills/skill-name/SKILL.md`（可 git 共享）

### 验证清单
- [ ] YAML 前置元数据有效
- [ ] description 包含 what 和 when
- [ ] 所有脚本已测试
- [ ] references 正确链接
- [ ] SKILL.md < 500 行
- [ ] 无多余文档文件

### 安全最佳实践
- **不要硬编码 API 密钥**，用环境变量 `$API_KEY`
- 使用 `allowed-tools` 限制敏感操作
- 检查第三方技能是否有意外联网或修改文件

### 性能优化
- 最小化 SKILL.md 大小
- 用参考资料存详细内容
- 提供示例而非解释
- 按领域组织参考资料
- 大文件包含目录

---


## 核心提示

> 最好的技能是看不见的——它们悄悄在背后提供帮助。先做一个解决你最大痛点的技能，然后边用边改，慢慢建立自己的技能库。

---

**出处**: https://zhuanlan.zhihu.com/p/1987581624360145862 作者: 技术极简主义
