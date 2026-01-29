# MCN Data Package Skill

## 概述

MCN数据开发打包助手是一个自动化工具，用于在MCN项目需求开发完成后，自动执行Job注册、YAML配置、打包和Git集成等流程。

## 功能特性

- **自动Job识别**: 自动识别新开发的Spark Job
- **入口类注册**: 检查并自动注册Job到DwAnalyticsApp.scala
- **YAML配置生成**: 生成测试和生产环境的Azkaban工作流配置
- **自动打包**: 执行Gradle打包命令（测试包和生产包）
- **错误处理**: 打包失败时自动回滚修改
- **Git集成**: 拉取upstream、创建commit、推送到远程

## 使用方式

### 方式1: 关键词触发（自动）

当你的消息中包含以下关键词时，skill会自动触发：
- "帮我测试"
- "测试一下"
- "打包"
- "打测试包"
- "打生产包"
- "部署"
- "部署到Azkaban"
- "添加到Azkaban"
- "配置Azkaban"

**示例**:
```
用户: 我已经开发完ScopeTestJob了，帮我测试一下
```

### 方式2: 手动调用

直接输入命令：
```
/data-package
```

## 执行流程

### Phase 1: 识别Job信息
- 自动扫描Git未提交的Scala文件
- 提取继承自AppBase的Job类名和包名
- 如无法识别，询问用户

### Phase 2: 入口类注册检查
- 检查DwAnalyticsApp.scala中是否已注册
- 如未注册，自动添加注册和import语句
- 如已注册，询问用户是否继续

### Phase 3: 测试YAML配置
- 收集工作流信息（Flow名称、Node名称、时间参数等）
- 在mcn-test.yml中添加测试环境配置
- 验证YAML语法

### Phase 4: 测试打包
- 执行 `./gradlew MCN业务-测试-MCN`
- 如失败，解析错误并自动回滚
- 如成功，生成测试包

### Phase 5: 生产YAML配置
- 询问是否有上游依赖
- 无依赖：创建独立flow
- 有依赖：在现有flow中添加节点并配置依赖关系
- 在mcn.yml中添加生产环境配置

### Phase 6: 生产打包
- 执行 `./gradlew MCN业务-MCN`
- 如成功，生成生产包

### Phase 7: Git集成
- 拉取upstream/develop-spark3
- 处理合并冲突（如有）
- 创建commit（使用标准格式）
- 询问是否推送到远程

## 文件修改

### 自动修改的文件
1. `mcn-app/src/main/scala/com/junbo/dw/context/DwAnalyticsApp.scala`
   - 添加Job注册到appList Map
   - 添加import语句

2. `flows/app/mcn/mcn-test.yml`
   - 添加测试环境工作流配置

3. `flows/app/mcn/mcn.yml`
   - 添加生产环境工作流配置

### 生成的文件
- `dist/archive/mcn-app-mcn-test-{version}.zip` - 测试包
- `dist/archive/mcn-app-mcn-{version}.zip` - 生产包

## 错误处理

### 自动回滚
- 测试打包失败时，自动回滚DwAnalyticsApp.scala和mcn-test.yml的修改
- 生产打包失败时，询问用户是否回滚mcn.yml的修改

### 常见错误
| 错误类型 | 解决方案 |
|---------|---------|
| 编译错误 | 检查语法、导入语句、类型定义 |
| 依赖问题 | 检查build.gradle和dependency.gradle |
| 内存溢出 | 增加Gradle内存配置 |
| Git冲突 | 手动解决冲突后继续 |

## 注意事项

1. **备份重要文件**: Skill会自动备份，但建议在执行前手动备份重要文件
2. **确保Job正确性**: 确保Job已经开发完成并通过本地测试
3. **检查上游依赖**: 如有依赖，确保上游节点名称正确
4. **Git权限**: 确保有push权限到origin/develop-spark3分支
5. **网络连接**: Git操作需要网络连接

## 示例场景

### 场景1: 无依赖的新Job

```
用户: 我开发了一个新的报表Job，叫ScopeNewReport，帮我打包部署

[Skill自动执行]
1. 识别Job: ScopeNewReport
2. 添加入口类注册
3. 收集工作流信息（用户提供）
4. 添加测试YAML配置
5. 执行测试打包 ✓
6. 询问依赖关系（用户选择"无依赖"）
7. 添加生产YAML配置（创建独立flow）
8. 执行生产打包 ✓
9. Git集成（拉取、提交、推送）

结果:
- 测试包: dist/archive/mcn-app-mcn-test-1.0.0.zip
- 生产包: dist/archive/mcn-app-mcn-1.0.0.zip
- Git commit已推送
```

### 场景2: 有依赖的新Job

```
用户: ScopeDataProcess开发完了，需要配置Azkaban

[Skill自动执行]
1. 识别Job: ScopeDataProcess
2. 添加入口类注册
3. 配置测试YAML
4. 测试打包 ✓
5. 询问依赖关系（用户选择"有依赖"）
6. 用户提供上游节点: Mcn-DataSource-Node
7. 在现有flow中添加节点，配置depends-on
8. 生产打包 ✓
9. Git集成

结果:
- 在包含Mcn-DataSource-Node的flow中添加了新节点
- 配置了depends-on依赖关系
- 生成测试包和生产包
- Git commit已推送
```

### 场景3: 打包失败自动回滚

```
用户: 帮我打包ScopeBuggyJob

[Skill执行]
1. 识别Job: ScopeBuggyJob
2. 添加入口类注册
3. 配置测试YAML
4. 测试打包 ✗ (编译错误)
   错误: not found: type DataFrame
   建议: 添加import org.apache.spark.sql.DataFrame
5. 自动回滚DwAnalyticsApp.scala和mcn-test.yml修改
6. 询问用户是否重试（用户选择"放弃"）

结果:
- 所有修改已回滚
- 显示详细错误信息和修复建议
- 用户可以修复错误后重新执行
```

## 开发和维护

### 文件结构
```
.claude/skills/data-package/
├── skill.yml       # Skill配置
├── prompt.md       # 核心逻辑
└── README.md       # 使用文档
```

### 版本历史
- v1.0.0 (2025-01-20): 初始版本
  - 自动Job识别
  - 入口类注册
  - YAML配置生成
  - Gradle打包
  - Git集成
  - 错误处理和回滚

### 后续优化计划
- 智能依赖推荐（分析Job代码中的表依赖）
- YAML配置验证（节点唯一性、环形依赖检查）
- Azkaban集成（自动上传部署包）
- 数据质量检查（静态代码分析）

## 贡献

如有问题或建议，请提交Issue或Pull Request。

## 许可

MIT License
