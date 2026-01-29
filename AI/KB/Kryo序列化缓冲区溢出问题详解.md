# Kryo 序列化缓冲区溢出问题详解

## 错误现象

```
ERROR [DwAnalyticsApp:176] - 异常：Job aborted due to stage failure:
Task 0 in stage 13.0 failed 4 times, most recent failure:
Lost task 0.3 in stage 13.0 (TID 418) (bigdata22 executor 4):
org.apache.spark.SparkException: Kryo serialization failed:
Buffer overflow. Available: 0, required: 4317080.
To avoid this, increase spark.kryoserializer.buffer.max value.

Caused by: com.esotericsoftware.kryo.KryoException:
Buffer overflow. Available: 0, required: 4317080
```

---

## 问题根源分析

### 1️⃣ 数据爆炸：explode 操作

查看 `handleMcnData` 方法中的关键代码：

```scala
.withColumn("effect_time_list", split(getDay(col("new_start_time"),col("new_end_time")),","))
.withColumn("effect_time",explode(col("effect_time_list")))  // ⚠️ 数据爆炸点
```

#### 数据膨胀示例

假设原始表 `to_ecology_uf_mcndrswgx` 有 **1000 条达人商务关系记录**：

**原始数据（1条）：**
```
zpid=413510, djsw=徐伟航, ksrq=2024-01-01, jsrq=null
```

**经过 handleMcnData 处理后：**
```
new_start_time = 2024-01-01
new_end_time = 2025-12-23  （当前日期）
effect_time_list = [2024-01-01, 2024-01-02, ..., 2025-12-23]  // 约 723 天
```

**explode 后生成 723 条记录：**
```
1.   zpid=413510, djsw=徐伟航, effect_time=2024-01-01
2.   zpid=413510, djsw=徐伟航, effect_time=2024-01-02
3.   zpid=413510, djsw=徐伟航, effect_time=2024-01-03
...
723. zpid=413510, djsw=徐伟航, effect_time=2025-12-23
```

#### 数据量计算

| 场景 | 原始数据量 | explode 后数据量 | 膨胀倍数 |
|------|-----------|----------------|---------|
| 小规模 | 1,000 条 | 1,000 × 723 = **723,000 条** | 723 倍 |
| 中等规模 | 10,000 条 | 10,000 × 723 = **7,230,000 条** | 723 倍 |
| 大规模 | 50,000 条 | 50,000 × 723 = **36,150,000 条** | 723 倍 |

---

### 2️⃣ Kryo 序列化发生在 Shuffle 阶段

从错误堆栈可以看出：

```
Lost task 0.3 in stage 13.0 (TID 418)
org.apache.spark.SparkException: Kryo serialization failed: Buffer overflow
```

**stage 13.0** 是在执行窗口函数时发生的：

```scala
val spec: WindowSpec = Window.partitionBy("EFFECT_TIME", "MAIN_CHANNEL")
                             .orderBy(col("create_time").desc)
val mcnCommercial: DataFrame = mcnResult
  .withColumn("rn",row_number().over(spec))  // ⚠️ 这里触发 shuffle
```

#### Shuffle 过程中的序列化

```
┌─────────────────┐
│  Executor 1     │  处理 partition 0-9
│  mcnResult      │  包含 effect_time = 2024-01-01 ~ 2024-01-10 的数据
│  (100万条)      │
└─────────────────┘
        │
        │  需要按 EFFECT_TIME 重新分区
        │  数据要发送到其他 Executor
        ↓
   【Kryo 序列化】
        │
        │  序列化 100万条数据 → 二进制流
        │  ⚠️ 单个任务的数据量太大
        │  Buffer size = 64MB (默认)
        │  实际需要 > 64MB
        ↓
  Buffer overflow!
  Available: 0, required: 4317080 (约 4.1MB 单个对象)
```

---

### 3️⃣ 为什么 MEMORY_AND_DISK 也会报错？

很多人误以为：
- ❌ **错误理解**：persist 时序列化，所以改成 MEMORY_AND_DISK（不序列化）就没事
- ✅ **正确理解**：persist 只是缓存，**真正的序列化发生在 shuffle 阶段**

#### 执行流程图

```
mcnResult (7百万条数据)
    │
    ├─> insertDF(mcnResult, ...)  ← 写入 td_mcn_drswgx_effect_time 表
    │   └─> shuffle (按分区写入 Hive)  ⚠️ 序列化点1
    │
    └─> .withColumn("rn", row_number().over(spec))
        └─> shuffle (按 EFFECT_TIME + MAIN_CHANNEL 分区)  ⚠️ 序列化点2
            │
            └─> Kryo 序列化 7百万条数据
                └─> Buffer overflow! 💥
```

**核心要点**：无论是否 persist，shuffle 都会发生，Kryo 序列化都会触发！

---

### 4️⃣ Kryo Buffer 大小限制

#### Spark 默认配置

```properties
spark.kryoserializer.buffer = 64k        # 初始缓冲区大小
spark.kryoserializer.buffer.max = 64m    # 最大缓冲区大小
```

#### 单个任务的数据量计算

假设 `mcnResult` 有 7,230,000 条，分成 200 个 partition：

| 项目 | 值 |
|------|---|
| 每个 partition 数据量 | 7,230,000 ÷ 200 = **36,150 条** |
| 每条记录大小 | 约 200 bytes（估算） |
| 单个 partition 大小 | 36,150 × 200 bytes = **7.23 MB** |

#### 数据倾斜场景

如果数据倾斜（某些 EFFECT_TIME 特别多数据）：

| 场景 | 单个 partition 大小 | 是否超过限制 |
|------|-------------------|-------------|
| 正常分布 | 7.23 MB | ✅ 未超过 64MB |
| 轻度倾斜 | 30 MB | ✅ 未超过 64MB |
| 中度倾斜 | 80 MB | ❌ **超过 64MB 限制** |
| 重度倾斜 | 150 MB+ | ❌ **严重超过限制** |

**结果**：💥 **Buffer overflow!**

---

### 5️⃣ 为什么缓存 mcnCommercial 就能解决？

#### 数据量对比

**修改前：缓存 mcnResult**
```scala
mcnResult.persist()
// 数据量：7,230,000 条（explode 后的全量数据）
```

**修改后：缓存 mcnCommercial**
```scala
val mcnCommercial = mcnResult
  .withColumn("rn",row_number().over(spec))
  .filter(col("rn").equalTo(1))  // 只保留每组的第一条
  .select(...)
  .persist()
// 数据量：约 10,000 条（去重后的唯一 EFFECT_TIME + MAIN_CHANNEL）
```

| 对比项 | mcnResult | mcnCommercial | 优化效果 |
|-------|-----------|--------------|---------|
| 数据量 | 7,230,000 条 | 10,000 条 | 减少 **99.86%** |
| 内存占用 | ~3 GB | ~5 MB | 减少 **99.83%** |
| Shuffle 压力 | 极高 | 极低 | 降低 **600 倍** |

#### 执行流程优化

**修改前：**
```
mcnResult (7百万条)
  └─> persist (缓存7百万条)
      ├─> insertDF → shuffle 7百万条 💥
      └─> row_number() → shuffle 7百万条 💥
```

**修改后：**
```
mcnResult (7百万条)
  ├─> insertDF → shuffle 7百万条（只执行一次，没有缓存压力）
  └─> row_number() → shuffle 7百万条（只执行一次）
      └─> filter(rn=1) → 1万条
          └─> persist (缓存1万条) ✅
              └─> 后续 join 操作重用缓存，无需再 shuffle
```

---

## 详细技术原理

### Kryo 序列化过程

```java
// Spark 内部序列化过程（简化）
class KryoSerializerInstance {
  def serialize(obj: Any): ByteBuffer = {
    val buffer = new ByteArrayOutputStream()
    val output = new KryoOutput(buffer, bufferSize, maxBufferSize)

    kryo.writeClassAndObject(output, obj)  // 序列化对象

    if (output.position() > maxBufferSize) {
      // 💥 Buffer overflow! Available: 0, required: xxx
      throw new KryoException("Buffer overflow")
    }

    output.toBytes()
  }
}
```

### Shuffle 过程中的序列化

```
Executor 1                    Executor 2
┌──────────────┐             ┌──────────────┐
│ Partition 0  │             │ Partition 100│
│ (36,150 条)  │             │ (36,150 条)  │
└──────────────┘             └──────────────┘
       │                            │
       │ 窗口函数：按 EFFECT_TIME 分区  │
       │                            │
       ↓                            ↓
  【序列化】                    【序列化】
  36,150条 → bytes            36,150条 → bytes
  约 7MB 数据                 约 7MB 数据
       │                            │
       └────────→ 网络传输 ←─────────┘
                    │
                    ↓
             【反序列化】
             重新组合数据
```

#### 数据倾斜场景

如果某个 `EFFECT_TIME` 特别热（比如当天），可能单个 partition 就有 **50 万条数据**：

| 项目 | 值 |
|------|---|
| 单个 partition 数据量 | 500,000 条 |
| 每条记录大小 | 200 bytes |
| 单个 partition 序列化大小 | 500,000 × 200 bytes = **100 MB** |
| buffer.max 限制 | 64 MB |
| 结果 | 💥 **Kryo Buffer Overflow** |

---

## 问题总结

| 问题维度 | 说明 |
|---------|------|
| **根本原因** | `explode` 操作导致数据量从 1 万条膨胀到 723 万条 |
| **触发点** | 窗口函数 `row_number().over(spec)` 触发 shuffle，需要按 EFFECT_TIME 重新分区 |
| **序列化问题** | Shuffle 时需要序列化大量数据，单个 partition 超过 Kryo buffer 限制（64MB） |
| **为什么 MEMORY_AND_DISK 也报错** | persist 不解决 shuffle 问题，序列化发生在 shuffle 阶段，与 persist 无关 |
| **解决方案** | 不缓存 explode 后的大数据集，只缓存去重后的小数据集（减少 99.86% 数据量） |

---

## 核心要点

> **Kryo 序列化不是发生在 persist，而是发生在 shuffle（数据重分区）时！**

无论使用何种缓存策略（`MEMORY_ONLY`、`MEMORY_AND_DISK`、`MEMORY_AND_DISK_SER`），只要数据量超过单个 partition 的序列化缓冲区限制，在 shuffle 阶段就会报 Kryo Buffer Overflow 错误。

---

## 相关配置参数

| 参数 | 默认值 | 说明 | 建议值 |
|------|-------|------|-------|
| `spark.kryoserializer.buffer` | 64k | 初始缓冲区大小 | 128k |
| `spark.kryoserializer.buffer.max` | 64m | 最大缓冲区大小 | 512m - 1g |
| `spark.sql.shuffle.partitions` | 200 | Shuffle 分区数 | 根据数据量调整 |

**注意**：增加缓冲区大小只是治标不治本，根本解决方案是减少数据量。
