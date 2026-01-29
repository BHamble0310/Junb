# Spark 资源分配与线程关系详解

> 深入理解 YARN 资源分配、Executor 线程池、以及资源竞争对 Spark 任务的影响

---

## 目录

1. [YARN 资源分配模型](#1-yarn-资源分配模型)
2. [核心配置参数详解](#2-核心配置参数详解)
3. [线程与数据分区的关系](#3-线程与数据分区的关系)
4. [资源竞争的影响链](#4-资源竞争的影响链)
5. [线程池与 Kryo Buffer 的关系](#5-线程池与-kryo-buffer-的关系)
6. [资源竞争的连锁反应](#6-资源竞争的连锁反应)
7. [最佳配置建议](#7-最佳配置建议)
8. [代码层面的优化](#8-代码层面的优化)
9. [总结](#总结)

---

## 1. YARN 资源分配模型

### Container → Executor → Threads 的层级关系

```
YARN 集群资源
    ↓
┌─────────────────────────────────────┐
│   YARN NodeManager (物理机器)       │
│   总资源: 128G 内存, 32 核 CPU      │
└─────────────────────────────────────┘
    ↓ (资源请求)

应用程序请求资源
--executor-memory 8G
--num-executors 4
--executor-cores 4
    ↓

YARN 分配 Container (JVM 进程)
┌──────────────────────────────┐
│  Container 1 (Executor 1)    │
│  ├─ 内存: 8G                 │
│  ├─ CPU 核心: 4个            │
│  └─ JVM 进程: spark-executor │
└──────────────────────────────┘
    ↓ (Executor 内部)

Executor 内部线程池
┌──────────────────────────────────────┐
│  Executor JVM 进程                    │
│  ├─ 工作线程池: 4个线程 (基于cores)   │
│  │   ├─ Thread-1: 处理 Task 1        │
│  │   ├─ Thread-2: 处理 Task 2        │
│  │   ├─ Thread-3: 处理 Task 3        │
│  │   └─ Thread-4: 处理 Task 4        │
│  ├─ 通信线程: Netty 线程池            │
│  ├─ Block Manager 线程                │
│  └─ 心跳线程                          │
└──────────────────────────────────────┘
```

---

## 2. 核心配置参数详解

### executor-cores：并行度的核心

```yaml
executor:
  memory: 8G
  executors: 4
  cores: 4      # ← 关键参数
```

**cores 决定了什么：**

```
executor-cores = 4 意味着：

1. 线程池大小
   └─ Executor 创建 4 个工作线程

2. 并行任务数
   └─ 同时可以运行 4 个 Task

3. CPU 资源预留
   └─ YARN 为该 Container 预留 4 个 CPU 核心
```

### 完整的资源计算

```
配置：
--num-executors 4
--executor-cores 4
--executor-memory 8G

实际资源需求：
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
总 CPU 核心数: 4 × 4 = 16 核
总内存需求:   4 × 8G = 32G
    ├─ Executor 堆内存: 8G × 4 = 32G
    ├─ Executor 堆外内存: ~3.2G (spark.executor.memoryOverhead)
    └─ 实际占用: ~35G

如果集群只有 12 核 CPU 可用：
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
请求 16 核 > 可用 12 核
→ YARN 无法满足
→ 可能的结果：
   ① 只分配 3 个 Executor (12÷4=3)
   ② 等待资源释放
   ③ 降低每个 Executor 的 cores
```

---

## 3. 线程与数据分区的关系

### Task 调度机制

```scala
// 假设 DataFrame 有 200 个分区
val df = spark.read.table("xxx")  // 200 分区
df.cache()

// Spark 如何调度这 200 个分区？
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

配置: 4 Executor × 4 cores = 16 个并行 Slot

调度过程：
┌─────────────────────────────────────┐
│  Driver: 分发 Task                  │
│  200 个分区 → 200 个 Task           │
└─────────────────────────────────────┘
         ↓

Round 1: 处理前 16 个 Task (并行)
┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│ Executor 1   │  │ Executor 2   │  │ Executor 3   │  │ Executor 4   │
│ ├─Thread-1   │  │ ├─Thread-1   │  │ ├─Thread-1   │  │ ├─Thread-1   │
│ │  Task 1    │  │ │  Task 5    │  │ │  Task 9    │  │ │  Task 13   │
│ ├─Thread-2   │  │ ├─Thread-2   │  │ ├─Thread-2   │  │ ├─Thread-2   │
│ │  Task 2    │  │ │  Task 6    │  │ │  Task 10   │  │ │  Task 14   │
│ ├─Thread-3   │  │ ├─Thread-3   │  │ ├─Thread-3   │  │ ├─Thread-3   │
│ │  Task 3    │  │ │  Task 7    │  │ │  Task 11   │  │ │  Task 15   │
│ └─Thread-4   │  │ └─Thread-4   │  │ └─Thread-4   │  │ └─Thread-4   │
│    Task 4    │  │    Task 8    │  │    Task 12   │  │    Task 16   │
└──────────────┘  └──────────────┘  └──────────────┘  └──────────────┘

Round 2: Thread-1 完成后继续
Executor 1, Thread-1: Task 17
Executor 1, Thread-2: 还在处理 Task 2...

Round 3-13: 继续轮次...
最终处理完全部 200 个 Task
```

---

## 4. 资源竞争的影响链

### 场景对比

#### 场景A：生产环境（资源充足）

```
请求资源：
--num-executors 5
--executor-cores 4
--executor-memory 4G

YARN 状态：
集群空闲，资源充足
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
✅ 成功分配 5 个 Container
✅ 每个 Container 完整的 4G 内存
✅ 每个 Container 完整的 4 核 CPU

执行情况：
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
5 Executor × 4 cores = 20 个并行 Slot
200 个分区 ÷ 20 = 每轮 10 个分区
CPU 充足 → 线程不会阻塞
内存充足 → cache() 有足够 Storage Memory

mcnResult.cache() 执行：
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
每个 Executor 缓存 40 个分区
单分区序列化成功（Kryo buffer 够用）
Storage Memory: 2.4G
40 分区 × 50MB = 2GB < 2.4G
✅ 缓存成功！
```

#### 场景B：测试环境（资源紧张）

```
请求资源：
--num-executors 4
--executor-cores 4
--executor-memory 8G

YARN 状态：
集群繁忙，其他任务占用大量资源
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
⚠️ 只能分配 3 个 Container（资源不足）
⚠️ 每个 Container 可能被限制到 6G（而不是 8G）
⚠️ CPU 核心竞争（超分配）

执行情况：
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
实际: 3 Executor × 4 cores = 12 个并行 Slot
200 个分区 ÷ 12 = 每轮 16.7 个分区
CPU 不足 → 线程竞争，Context Switch 开销
内存受限 → Storage Memory 只有 ~3.6G

mcnResult.cache() 执行：
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
每个 Executor 缓存 67 个分区 (200÷3)
单分区序列化：需要更大的 buffer
Storage Memory: ~3.6G
67 分区 × 50MB = 3.35GB < 3.6G (勉强够)
但...

问题1: 数据倾斜
如果最大分区有 100MB：
Kryo buffer.max (64MB) < 100MB
💥 Buffer overflow

问题2: CPU 竞争导致序列化慢
4 个线程 → 但实际 CPU 被其他任务抢占
序列化阻塞 → 数据堆积在内存
JVM 堆内存不足 → GC 频繁
💥 OutOfMemoryError
```

---

## 5. 线程池与 Kryo Buffer 的关系

### 关键发现：线程共享 vs 线程独立

```java
// Spark 内部机制（简化）

class Executor {
  // 每个线程有独立的序列化器实例
  ThreadLocal<KryoSerializer> serializers =
    new ThreadLocal<KryoSerializer>() {
      @Override
      protected KryoSerializer initialValue() {
        return new KryoSerializer(conf)  // 创建独立实例
      }
    }

  // 4 个工作线程
  ExecutorService threadPool =
    Executors.newFixedThreadPool(executorCores)  // 4 个线程
}
```

**重要：每个线程有独立的 Kryo buffer**

```
Executor 1 (4 cores)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
├─ Thread-1
│  └─ KryoSerializer (buffer.max=64MB)
│     └─ 处理分区 1: 80MB 数据
│        💥 Buffer overflow!
│
├─ Thread-2
│  └─ KryoSerializer (buffer.max=64MB)
│     └─ 处理分区 2: 50MB 数据
│        ✅ 成功
│
├─ Thread-3 & Thread-4: 同理

结论：
- Thread-1 失败 → 整个任务失败
- 即使其他线程成功也没用
- 最大分区决定了是否会出错
```

---

## 6. 资源竞争的连锁反应

```
资源紧张
    ↓
YARN 分配的 Executor 数量减少
    ↓
每个 Executor 负责更多分区
    ↓
    ├─→ 更多数据需要序列化
    │   └─→ 更容易触发 Kryo buffer overflow
    │
    ├─→ Storage Memory 压力更大
    │   └─→ 更频繁的驱逐和重新计算
    │
    └─→ CPU 线程竞争
        └─→ 序列化变慢，数据堆积
            └─→ JVM 内存压力
                └─→ GC 频繁
                    └─→ 💥 OOM
```

---

## 7. 最佳配置建议

### 配置1：平衡型（推荐）

```yaml
executor:
  memory: 6G          # 适中的内存
  executors: 5        # 更多的 Executor
  cores: 4            # 适中的并行度
```

**优点：**
- ✅ 分区分散到更多 Executor
- ✅ 单 Executor 压力小
- ✅ 容错性好（一个失败不影响全局）

### 配置2：高并行型

```yaml
executor:
  memory: 4G
  executors: 8        # 更多 Executor
  cores: 3            # 较少 cores
```

**优点：**
- ✅ 更高的并行度 (8×3=24 slots)
- ✅ 每个 Executor 负责更少分区
- ⚠️ 通信开销增加

### 配置3：大内存型（不推荐）

```yaml
executor:
  memory: 16G         # 大内存
  executors: 2        # 少 Executor
  cores: 8            # 多 cores
```

**缺点：**
- ❌ 资源竞争时更难分配
- ❌ 单点压力大
- ❌ 容错性差

---

## 8. 代码层面的优化

```scala
override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

  // 获取实际资源
  val executorCount = spark.sparkContext.getExecutorMemoryStatus.size - 1
  val coresPerExecutor = spark.conf.get("spark.executor.cores").toInt
  val totalCores = executorCount * coresPerExecutor

  println(s"总并行度: $totalCores")

  val mcnData = spark.read.table("to_ecology_uf_mcndrswgx")
  val mcnResult = handleMcnData(mcnData)

  // 根据实际资源调整分区数
  // 建议：分区数 = 总核心数 × 2-3
  val targetPartitions = totalCores * 2
  val repartitionedResult = if (mcnResult.rdd.getNumPartitions < targetPartitions) {
    mcnResult.repartition(targetPartitions)
  } else {
    mcnResult.coalesce(targetPartitions)
  }

  // 使用稳定的持久化策略
  repartitionedResult.persist(StorageLevel.MEMORY_AND_DISK)

  // 诊断信息
  println(s"调整后分区数: ${repartitionedResult.rdd.getNumPartitions}")
  println(s"每个 Executor 平均负责: ${repartitionedResult.rdd.getNumPartitions / executorCount} 个分区")

  // ...
}
```

---

## 总结

### 核心概念映射表

| 维度 | 配置参数 | 影响 |
|-----|---------|------|
| **资源分配** | num-executors | Executor 数量（JVM 进程数） |
| **并行度** | executor-cores | 每个 Executor 的工作线程数 |
| **内存容量** | executor-memory | Storage Memory 大小 |
| **序列化能力** | kryoserializer.buffer.max | 单次序列化上限 |
| **数据分布** | repartition/coalesce | 每个 Executor 负责的分区数 |

### 关键理解

1. **资源竞争的影响链**
   ```
   资源竞争
   → Executor 数量减少
   → 每个 Executor 负责更多分区
   → 更容易触发 Kryo/内存问题
   ```

2. **增加 cores 不能解决问题**
   - 线程多了但分区还是那么多
   - 单个分区的数据量不会因为线程多而变小

3. **增加 executors 才是关键**
   - 分散压力到更多 JVM 进程
   - 每个进程负责更少的数据

4. **终极方案**
   ```scala
   persist(StorageLevel.MEMORY_AND_DISK)  // 让磁盘兜底
   ```

### cache() vs persist(MEMORY_AND_DISK) 对比

| 特性 | cache() | persist(MEMORY_AND_DISK) |
|-----|---------|--------------------------|
| **存储位置** | 仅内存 | 内存 + 磁盘 |
| **Kryo buffer 需求** | 必须足够大 | 较小即可（流式写磁盘） |
| **资源紧张时** | ❌ 容易失败 | ✅ 稳定运行 |
| **数据倾斜时** | ❌ 大分区放不下 | ✅ 大分区写磁盘 |
| **性能** | 最快（全内存） | 稍慢（可能用磁盘） |
| **可靠性** | 低 | 高 |

---

## 附录：常见错误与解决方案

### 错误1：KryoException: Buffer overflow

**原因：**
- 单个分区数据 > Kryo buffer.max
- 资源紧张导致每个 Executor 负责更多分区

**解决方案：**
```scala
// 方案1: 增大 Kryo buffer（治标）
spark.conf.set("spark.kryoserializer.buffer.max", "256m")

// 方案2: 使用 MEMORY_AND_DISK（治本）
df.persist(StorageLevel.MEMORY_AND_DISK)

// 方案3: 增加分区数（减小单分区大小）
df.repartition(400).persist(StorageLevel.MEMORY_AND_DISK)
```

### 错误2：OutOfMemoryError

**原因：**
- Storage Memory 不足
- Executor 数量太少，单个 Executor 负责太多数据

**解决方案：**
```yaml
# 方案1: 增加 Executor 数量
executor:
  executors: 8  # 从 4 增加到 8

# 方案2: 使用序列化存储（节省内存）
```
```scala
df.persist(StorageLevel.MEMORY_AND_DISK_SER)
```

### 错误3：任务执行缓慢

**原因：**
- CPU 资源竞争
- 实际分配的 Executor 数 < 请求数

**诊断方法：**
```scala
val sc = spark.sparkContext
println(s"请求的 Executor: ${sc.getConf.get("spark.executor.instances")}")
println(s"实际的 Executor: ${sc.getExecutorMemoryStatus.size - 1}")
```

---

**文档版本：** 1.0
**创建时间：** 2025-12-22
**适用场景：** Spark on YARN，生产环境调优
