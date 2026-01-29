# 代码解析规则对比分析

## 问题：新系统的代码解析规则是否与原系统一致？

**结论：❌ 不完全一致 - 新系统的解析规则过于简化，缺少原系统的复杂逻辑**

## 详细对比

### 1. Service-DAO 提取对比

#### 原系统 (extract_service_dao_infoV9.py)

**Service 提取**:
```python
# 行41: 复杂的正则，支持多行匹配
pattern = r'class\s+(\w+Service)\s+extends\s+[^}]+?override\s+protected\s+val\s+dao\s*:\s*BaseHiveDao\s*\[.*?\]\s*=\s*new\s+(\w+)'
```

**DAO 字段提取**:
```python
# 行92-99: 带类型声明的完整模式
field_mappings = {
    r'TABLE\s*:\s*String\s*=\s*"([^"]+)"': 'table_name_cn',
    r'FULL_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"': 'full_table_name',
    r'IDC_FULL_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"': 'idc_full_table_name',
    r'ALI_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"': 'ali_table_name',
    r'TX_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"': 'tx_table_name',
    r'fineBiTableName\s*:\s*String\s*=\s*"([^"]+)"': 'fineBiTableName'
}
```

**注释处理**:
```python
# 行30-35: 移除多行和单行注释
def remove_scala_comments(scala_code):
    code_without_block_comments = re.sub(r'/\*.*?\*/', '', scala_code, flags=re.DOTALL)
    code_without_comments = re.sub(r'//.*$', '', code_without_block_comments, flags=re.MULTILINE)
    return code_without_comments
```

#### 新系统 (src/extractors/scala_parser.py)

**Service 提取**:
```python
# 行31: 简化的正则，可能无法匹配所有情况
SERVICE_PATTERN = r'class\s+(\w+Service)\s+extends.*?override\s+protected\s+val\s+dao:\s*BaseHiveDao\[.*?\]\s*=\s*new\s+(\w+Dao)'
```

**DAO 字段提取**:
```python
# 行34-41: 缺少类型声明 `: String`
DAO_FIELD_PATTERNS = {
    'TABLE': r'val\s+TABLE\s*=\s*["\']([^"\']+)["\']',
    'FULL_TABLE_NAME': r'val\s+FULL_TABLE_NAME\s*=\s*["\']([^"\']+)["\']',
    'IDC_FULL_TABLE_NAME': r'val\s+IDC_FULL_TABLE_NAME\s*=\s*["\']([^"\']+)["\']',
    'ALI_TABLE_NAME': r'val\s+ALI_TABLE_NAME\s*=\s*["\']([^"\']+)["\']',
    'TX_TABLE_NAME': r'val\s+TX_TABLE_NAME\s*=\s*["\']([^"\']+)["\']',
    'fineBiTableName': r'val\s+fineBiTableName\s*=\s*["\']([^"\']+)["\']',
}
```

**注释处理**: ❌ 未实现

---

### 2. 血缘提取对比

#### 原系统 (extract_lineage_from_scalaV11.py) - 非常复杂

**核心特性**:
1. **变量映射提取** (行35-58): 提取所有 val/var 变量定义
2. **Service 类映射** (行61-83): 识别 SparkDynamicService 和普通 Service
3. **Service 缓存** (行244-264): 从数据库预加载 Service → 表名映射
4. **复杂模式匹配**:
   - `spark.read.table()` - 支持变量解析
   - `spark.table()` - 支持变量解析
   - `getDF()` - 支持变量和直接调用
   - `insertDF()` - 提取第二个参数
   - `insertIntoOverwrite()` - 变量解析
   - `WriteHive()` - 变量解析
   - `saveAsTable()` - 支持链式调用和变量解析
   - `select().insertInto()` - 特殊组合模式

**上游表提取** (行132-162):
```python
# 支持变量解析
spark_table_regex = r'spark\s*\.\s*read\s*\.\s*table\s*\(\s*([^)]+?)\s*\)'
for match in re.finditer(spark_table_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
    table_param = match.group(1).strip()
    final_table_name = table_param
    # 如果是变量，从 variable_mapping 中查找实际值
    if table_param in variable_mapping:
        var_value = variable_mapping[table_param]
        value_match = re.search(r'["\'](.*?)["\']', var_value)
        final_table_name = value_match.group(1) if value_match else var_value
    else:
        quote_match = re.search(r'["\'](.*?)["\']', table_param)
        final_table_name = quote_match.group(1) if quote_match else table_param
```

**getDF() 处理** (行165-178):
```python
# 1. 变量调用: someVar.getDF()
getdf_var_regex = r'(\w+)\s*\.\s*getDF\s*\(\s*\)'
# 2. 直接调用: new XXXService().getDF()
getdf_direct_regex = r'new\s+(\w+Service)\s*\(.*?\)\s*\.\s*getDF\s*\(\s*\)'
# 然后从 service_cache 查找对应的表名
```

**SparkDynamicService 处理** (行86-102):
```python
def parse_spark_dynamic_table(param_str, variable_mapping):
    # 先查变量映射
    if param_str in variable_mapping:
        var_value = variable_mapping[param_str].strip()
    else:
        var_value = param_str.strip()
    # 提取引号内的表名
    quote_match = re.search(r'["\'](.*?)["\']', var_value, flags=re.DOTALL)
    if quote_match:
        table_name = quote_match.group(1).strip()
        return table_name
```

**saveAsTable() 处理** (行213-230):
```python
# 支持链式调用: df.write.mode("overwrite").saveAsTable(tableName)
saveastable_regex = r'(\w+)\s*\.\s*write\s*(?:\.\s*\w+\s*\([^)]*?\)\s*)*\.\s*saveAsTable\s*\(\s*([^)]+?)\s*\)'
# 支持变量解析
```

**select().insertInto() 组合** (行116-130):
```python
# 特殊模式: .select(spark.read.table(X).schema.fieldNames.map(col): _*).insertInto(X)
select_insert_regex = r'\.\s*select\s*\(\s*spark\.read\.table\s*\(\s*([^)]+?)\s*\)\.schema\.fieldNames\.map\(col\)\s*:\s*_\*\s*\)\s*.*?\.\s*insertInto\s*\(\s*\1\s*\)'
```

#### 新系统 (src/extractors/scala_parser.py) - 过于简化

**上游模式** (行14-19):
```python
UPSTREAM_PATTERNS = [
    r'spark\.read\.table\(["\']([^"\']+)["\']\)',  # 仅匹配字面量
    r'spark\.table\(["\']([^"\']+)["\']\)',        # 仅匹配字面量
    r'\.getDF\(\s*["\']([^"\']+)["\']\s*\)',       # 仅匹配字面量
    r'\.getDF\(\s*([A-Z_][A-Z0-9_]*)\s*\)',        # 仅匹配常量
]
```

**下游模式** (行22-28):
```python
DOWNSTREAM_PATTERNS = [
    r'\.insertDF\(["\']([^"\']+)["\']\)',          # 仅匹配字面量
    r'\.insertIntoOverwrite\(["\']([^"\']+)["\']\)', # 仅匹配字面量
    r'\.WriteHive\(["\']([^"\']+)["\']\)',         # 仅匹配字面量
    r'\.saveAsTable\(["\']([^"\']+)["\']\)',       # 仅匹配字面量
    r'\.insertInto\(["\']([^"\']+)["\']\)',        # 仅匹配字面量
]
```

**缺失功能**:
- ❌ 无变量映射提取
- ❌ 无 Service 缓存
- ❌ 无变量解析
- ❌ 无 SparkDynamicService 支持
- ❌ 无 select().insertInto() 组合模式
- ❌ 无链式调用支持 (如 df.write.mode().saveAsTable())
- ❌ 无注释移除

---

## 关键差异总结

| 功能 | 原系统 | 新系统 | 影响 |
|------|--------|--------|------|
| **变量解析** | ✅ 完整支持 | ❌ 不支持 | **严重** - 会漏掉大量血缘关系 |
| **Service 缓存** | ✅ 从数据库预加载 | ❌ 不支持 | **严重** - 无法解析 getDF() |
| **SparkDynamicService** | ✅ 专门处理 | ❌ 不支持 | **中等** - 特定场景失效 |
| **注释移除** | ✅ 移除多行/单行注释 | ❌ 不支持 | **中等** - 可能误匹配注释中的代码 |
| **链式调用** | ✅ saveAsTable 支持 | ❌ 不支持 | **中等** - 漏掉链式写入 |
| **组合模式** | ✅ select+insertInto | ❌ 不支持 | **轻微** - 特定模式失效 |
| **DAO 类型声明** | ✅ 包含 `: String` | ❌ 不包含 | **轻微** - 可能漏掉部分字段 |
| **多线程** | ✅ 10 线程 | ✅ 10 线程 | ✅ 一致 |

---

## 实际影响示例

### 示例 1: 变量解析

**Scala 代码**:
```scala
val tableName = "dw_junbo.fact_order"
val df = spark.read.table(tableName)  // 使用变量
```

- **原系统**: ✅ 能识别 → `dw_junbo.fact_order`
- **新系统**: ❌ 无法识别 → 漏掉此血缘

### 示例 2: Service.getDF()

**Scala 代码**:
```scala
val orderService = new OrderService()
val df = orderService.getDF()  // 从 Service 获取数据
```

- **原系统**: ✅ 查 service_cache → `dw_junbo.dim_order`
- **新系统**: ❌ 无法识别 → 漏掉此血缘

### 示例 3: 链式调用

**Scala 代码**:
```scala
df.write.mode("overwrite").partitionBy("dt").saveAsTable(targetTable)
```

- **原系统**: ✅ 能识别链式调用
- **新系统**: ❌ 正则不匹配 → 漏掉此血缘

### 示例 4: 注释中的代码

**Scala 代码**:
```scala
// val oldTable = "dw_junbo.old_table"
val newTable = "dw_junbo.new_table"
spark.read.table(newTable)
```

- **原系统**: ✅ 移除注释 → 只识别 `new_table`
- **新系统**: ❌ 可能误匹配注释 → 识别 `old_table` 和 `new_table`

---

## 建议

### 立即修复 (高优先级)

1. **添加变量映射提取** - 这是最关键的功能
2. **添加 Service 缓存** - 从数据库预加载 service_dao_info
3. **添加注释移除** - 避免误匹配

### 中期优化 (中优先级)

4. **支持 SparkDynamicService**
5. **支持链式调用** (saveAsTable)
6. **修复 DAO 字段模式** (添加 `: String`)

### 长期增强 (低优先级)

7. **支持 select().insertInto() 组合**
8. **添加更多边界情况处理**

---

## 修复方案

需要重写 `src/extractors/scala_parser.py` 和 `src/extractors/lineage_extractor.py`，参考原系统的完整逻辑：

1. 复制原系统的变量提取逻辑 (extract_all_variables)
2. 复制原系统的 Service 映射逻辑 (extract_service_classes)
3. 添加 Service 缓存初始化 (init_service_cache)
4. 复制原系统的所有正则模式
5. 添加注释移除功能

**预计工作量**: 2-3 小时重写

---

## 结论

**新系统的代码解析规则与原系统不一致，会导致大量血缘关系漏提取。**

建议：
1. **立即停止使用新系统进行生产数据提取**
2. **按照原系统逻辑重写解析器**
3. **完成后进行对比测试，确保提取结果一致**
