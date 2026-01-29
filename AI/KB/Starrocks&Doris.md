目录
一、StarRocks 3.2关键技术特性
1.1 增强易用性
1.2 共享数据架构优化
1.3 强大的数据湖分析能力
1.4 强大易用的物化视图
二、Doris 2.1关键技术特性
2.1 异步物化视图
2.2 分区设计
2.3 透明改写机制
三、性能对比与案例分析
3.1 查询性能
3.2 数据写入性能
3.3 SQL功能支持
四、应用场景选择建议
五、示例代码展示
5.1 StarRocks创建物化视图示例
5.2 Doris创建异步物化视图示例
六、StarRocks 3.2与Doris 2.1架构对比
6.1 存储架构
StarRocks 3.2存储架构
Doris 2.1存储架构
6.2 计算引擎
StarRocks 3.2计算引擎
Doris 2.1计算引擎
七、数据一致性与可靠性保障
7.1 StarRocks 3.2的数据一致性与可靠性
7.2 Doris 2.1的数据一致性与可靠性
八、扩展性与运维成本
8.1 StarRocks 3.2的扩展性与运维成本
8.2 Doris 2.1的扩展性与运维成本
一、StarRocks 3.2关键技术特性
1.1 增强易用性
StarRocks 3.2通过多项特性简化操作流程。随机分桶（Random Bucketing）依据集群信息和加载方法自动优化桶数量，减少内存使用和I/O开销，如在大规模数据导入时，能智能分配数据存储，提升存储和读取效率。OPTIMIZE TABLE可根据查询模式变化调整表结构和数据分布，确保系统性能稳定。快速模式演进（Fast Schema Evolution）能在几毫秒内轻松添加或删除列，适应业务需求的快速变化。自动存储冷却（Automatic Storage Cooldown）将数据从SSD转移到HDD，实现冷热数据的高效管理，降低存储成本。

在数据加载与卸载方面，持续管道加载（Continuous Pipe Loading）可从S3或HDFS等云存储持续摄入数据，为实时数据处理提供支持。增强的文件表函数（Enhanced Files Table Function）能够从Azure和GCP的Parquet/Orc文件加载数据，提取路径中的字段信息，处理复杂数据类型并无缝进行模式合并。统一的数据加载语法（Unified Syntax for Data Loading）使用INSERT FROM FILES和INSERT INTO FILES进行加载和卸载操作，行为一致，降低学习成本。

1.2 共享数据架构优化
在共享数据架构方面，主键表的持久索引（Persistent Indexes for Primary Key Tables）减少了内存使用，避免索引重建导致的性能波动，提升查询效率。参数化存储卷配置（Parameterized Storage Volume Configurations）简化了HDFS访问，可在集群内管理多种HDFS类型，方便不同存储需求的业务场景。均匀数据缓存分布（Even Data Cache Distribution）优化了本地磁盘的资源利用，提高数据读取速度。

1.3 强大的数据湖分析能力
StarRocks 3.2针对多种数据格式（orc/parquet/csv）优化了查询性能，统一目录（Unified Catalog）实现了对不同数据源的无缝访问，还支持向Apache Hive写入数据。在处理数据湖中的大规模Parquet格式数据时，能快速进行查询分析，并将结果写入Hive供其他系统使用。

1.4 强大易用的物化视图
物化视图在StarRocks 3.2中得到进一步增强。分区级增量刷新扩展到Apache Iceberg和Apache Paimon目录，自动激活确保视图有效，增强的数据一致性提升了性能和可靠性。例如，在电商数据统计场景中，按商品和时间分区的物化视图，通过分区级增量刷新，能实时反映数据变化，快速提供销售统计结果。

二、Doris 2.1关键技术特性
2.1 异步物化视图
Doris 2.1的异步物化视图是提升查询性能的关键特性。它本质是预计算表，存储预先定义的聚合计算结果，如同“智能缓存”。在电商场景中，统计每个商品在不同时间维度（天、周、月）的销售情况时，创建基于商品和时间维度的异步物化视图，提前计算聚合结果，查询响应速度可提升10倍以上。

异步物化视图支持复杂多表JOIN场景，能物化多表JOIN后的结果，降低即时计算压力。其刷新方式灵活，可手动、定时或自动触发刷新。例如在零售业务中，涉及商品、订单、客户等多表的复杂查询，通过异步物化视图提前计算并定期刷新，大大提高查询效率。

2.2 分区设计
Doris 2.1异步物化视图的分区设计灵活多样。多列分区允许按多个维度进行数据切分，如在数据湖场景中，可按时间和地区两个维度建立分区，方便数据管理和查询。部分分区能只关注“热”数据，如保留最近30天的数据分区，节省存储空间并提升查询效率。分区上卷可将基表的细粒度分区智能合并成粗粒度分区，例如将按天分区的基表数据合并为按月分区，减少分区数量，提高查询性能。

2.3 透明改写机制
Doris 2.1的异步物化视图具备透明改写机制。第一步是结构匹配，分析查询模式是否能对应已有的物化视图，如查询包含orders和lineitem两张表的JOIN，系统优先考虑使用包含该JOIN结果的物化视图。第二步是条件补偿，当查询条件比物化视图更严格时，自动补充过滤条件。第三步是聚合改写，系统基于物化视图的预计算结果推导出查询需要的聚合结果，例如将month级别的汇总数据转换为day级别的明细。

三、性能对比与案例分析
3.1 查询性能
在查询性能方面，StarRocks凭借向量化执行引擎和优化的存储结构表现出色。在TPCH性能测试中，相比Doris有大约50%的性能提升。例如，在处理复杂的多表关联查询时，StarRocks的CBO优化器能选择更优的执行计划，快速返回结果。以电商订单分析为例，涉及订单表、商品表、用户表等多表关联查询商品销售趋势，StarRocks查询响应时间更短。

3.2 数据写入性能
StarRocks在数据写入方面也具有优势，支持多种高效的数据导入方式，如Broker Load、Stream Load等。在处理超大规模数据写入时，表现优于Doris。例如在日志数据实时写入场景中，StarRocks能够快速将大量日志数据导入数据库进行后续分析。

3.3 SQL功能支持
两者都支持标准SQL查询，但在特定功能上存在差异。StarRocks在实时数据分析方面表现突出，支持数据的实时更新和删除操作，适合频繁更新数据的场景。Doris在实时性上略逊一筹，但物化视图语法灵活，在实时数仓场景构建实时宽表/加速层非常有效。例如在金融交易数据处理中，StarRocks能实时更新交易数据并进行分析；而在电商实时数仓构建中，Doris的物化视图可快速构建实时宽表加速查询。

四、应用场景选择建议
如果需要完全开源、无vendor lock - in风险的解决方案，预算有限或依赖活跃开源社区获取支持和功能迭代，且物化视图加速是核心需求，那么Apache Doris可能更合适。例如创业公司或对成本敏感的企业，使用Doris能充分利用其开源社区资源，满足业务需求。

如果预算充足，需要企业级SLA保障和专业支持服务，存算分离是刚性需求，对湖上数据查询性能有极致要求，且需要处理复杂多表关联Ad - hoc查询，那么StarRocks（尤其是商业版）可能更适合。例如大型企业的数据仓库项目，对性能、功能和服务有较高要求，StarRocks商业版能提供更强大的功能和保障。

五、示例代码展示
5.1 StarRocks创建物化视图示例
-- 创建按商品和时间分区的物化视图
CREATE MATERIALIZED VIEW product_sales_by_time
ENGINE = olap
AGGREGATE KEY(product_id, sale_time)
COMMENT "商品销售按时间汇总"
PARTITION BY RANGE(sale_time)
(
    PARTITION p202401 VALUES LESS THAN ('2024-02-01'),
    PARTITION p202402 VALUES LESS THAN ('2024-03-01')
)
AS
SELECT
    product_id,
    sale_time,
    SUM(sale_amount) AS total_sale_amount,
    COUNT(*) AS sale_count
FROM
    sales_table
GROUP BY
    product_id,
    sale_time;

5.2 Doris创建异步物化视图示例
-- 创建异步物化视图统计商品不同时间维度销售情况
CREATE MATERIALIZED VIEW product_sales_statistics
BUILD IF NOT EXISTS
REFRESH ASYNC
ON SCHEDULE EVERY 1 HOUR
AS
SELECT
    product_id,
    DATE_TRUNC('day', sale_time) AS sale_day,
    DATE_TRUNC('week', sale_time) AS sale_week,
    DATE_TRUNC('month', sale_time) AS sale_month,
    SUM(sale_amount) AS total_sale_amount
FROM
    orders
GROUP BY
    product_id,
    DATE_TRUNC('day', sale_time),
    DATE_TRUNC('week', sale_time),
    DATE_TRUNC('month', sale_time);

六、StarRocks 3.2与Doris 2.1架构对比
6.1 存储架构
StarRocks 3.2存储架构
StarRocks 3.2采用存算分离架构，计算节点与存储节点完全解耦。存储层支持多种存储介质，包括本地磁盘、S3、HDFS等，通过统一的元数据管理实现数据的灵活存储和访问。这种架构使得计算资源可以根据业务需求弹性扩展，当数据量激增时，只需增加存储节点而无需调整计算节点，反之亦然。

案例：某互联网公司的用户行为分析平台，每日产生PB级别的日志数据。采用StarRocks 3.2的存算分离架构后，将历史日志数据存储在低成本的HDFS中，实时产生的日志数据暂存于本地SSD，计算节点根据查询请求动态调度资源，既降低了存储成本，又保证了实时查询的性能。

Doris 2.1存储架构
Doris 2.1采用存算一体架构，每个节点既负责数据存储又承担计算任务。数据以 Tablet 为基本单位进行存储，每个 Tablet 包含多个副本，分布在不同节点上，通过副本机制保证数据的高可用性。这种架构在小规模集群下部署和维护简单，性能表现稳定。

案例：某传统企业的内部报表系统，数据量在百TB级别，查询场景相对固定。采用Doris 2.1的存算一体架构，无需复杂的存储配置和管理，集群部署后即可稳定运行，满足企业日常报表查询需求。

6.2 计算引擎
StarRocks 3.2计算引擎
StarRocks 3.2的计算引擎基于向量化执行技术，能够一次性处理一批数据，大幅减少函数调用次数和数据传输开销。同时，其优化器采用了CBO（Cost - Based Optimization）策略，能根据数据分布、表结构等信息计算不同执行计划的成本，选择最优方案。

案例：在电商平台的商品推荐系统中，需要对用户的历史购买记录、浏览行为等多维度数据进行复杂的关联和聚合计算。StarRocks 3.2的向量化执行引擎和CBO优化器协同工作，将原本需要数分钟的查询缩短至秒级，为实时推荐提供了数据支持。

示例代码：

-- 计算用户对不同品类商品的平均购买金额
SELECT
    user_id,
    category_id,
    AVG(purchase_amount) AS avg_purchase_amount
FROM
    user_purchase_history
JOIN
    product_info ON user_purchase_history.product_id = product_info.product_id
GROUP BY
    user_id,
    category_id
HAVING
    avg_purchase_amount > 100;

Doris 2.1计算引擎
Doris 2.1的计算引擎同样支持向量化执行，并且针对物化视图进行了专门优化。当查询命中物化视图时，计算引擎可以直接使用预计算的结果，避免重复计算，显著提升查询效率。

案例：某金融机构的风险监控系统，需要实时统计不同地区的贷款逾期率。通过创建基于地区和时间的物化视图，Doris 2.1的计算引擎在处理查询时直接调用物化视图中的预计算结果，将查询响应时间从分钟级降至毫秒级，满足了实时监控的需求。

示例代码：

-- 创建贷款逾期率物化视图
CREATE MATERIALIZED VIEW loan_overdue_rate
REFRESH ASYNC
ON SCHEDULE EVERY 10 MINUTES
AS
SELECT
    region,
    DATE_TRUNC('hour', loan_time) AS loan_hour,
    SUM(CASE WHEN is_overdue = 1 THEN 1 ELSE 0 END) / COUNT(*) AS overdue_rate
FROM
    loan_records
GROUP BY
    region,
    DATE_TRUNC('hour', loan_time);

-- 查询某地区的贷款逾期率
SELECT
    loan_hour,
    overdue_rate
FROM
    loan_overdue_rate
WHERE
    region = '华东地区';

七、数据一致性与可靠性保障
7.1 StarRocks 3.2的数据一致性与可靠性
StarRocks 3.2通过多副本机制保证数据的可靠性，每个数据分片默认存储3个副本，分布在不同的节点上，当某个节点发生故障时，系统能自动切换到其他副本，确保数据不丢失。在数据写入过程中，采用两阶段提交协议，保证数据的原子性，要么全部写入成功，要么全部失败，避免数据不一致的情况。

案例：某在线教育平台的课程学习记录存储，采用StarRocks 3.2作为数据存储引擎。当其中一个存储节点意外宕机时，系统自动切换到其他副本，用户的学习记录数据未丢失，课程学习业务也未受影响，保障了数据的可靠性和业务的连续性。

7.2 Doris 2.1的数据一致性与可靠性
Doris 2.1同样采用多副本存储策略，通过副本复制机制保证数据的可靠性。在数据更新和删除操作中，采用MVCC（Multi - Version Concurrency Control）机制，确保读写操作的隔离性和一致性，多个事务可以同时对数据进行操作而不会相互干扰。

案例：某电商平台的订单管理系统，使用Doris 2.1存储订单数据。在订单支付和发货等并发操作场景中，MVCC机制保证了不同事务对订单状态的更新不会相互覆盖，确保了订单数据的一致性，避免了订单状态混乱的问题。

八、扩展性与运维成本
8.1 StarRocks 3.2的扩展性与运维成本
StarRocks 3.2支持水平扩展，通过增加节点可以线性提升系统的存储和计算能力。其自动化运维能力较强，提供了完善的监控指标和告警机制，管理员可以通过监控面板实时了解系统的运行状态。但由于采用存算分离架构，初期部署和配置相对复杂，需要专业的运维人员进行管理，运维成本相对较高。

案例：某大型互联网公司的数据分析平台，随着业务的增长，数据量和查询请求不断增加。通过为StarRocks 3.2集群增加计算节点和存储节点，系统的处理能力得到了显著提升，满足了业务增长的需求。同时，借助监控告警机制，运维人员及时发现并解决了潜在的性能问题。

8.2 Doris 2.1的扩展性与运维成本
Doris 2.1也支持水平扩展，扩展过程相对简单，只需在集群中添加新节点并进行简单配置即可。其存算一体的架构使得运维相对简单，适合中小型企业或运维资源有限的团队。但在大规模集群下，运维的复杂度会有所增加。

案例：某初创公司的业务分析系统，初期数据量较小，采用小规模的Doris 2.1集群。随着业务的发展，数据量逐渐增大，通过添加新节点实现了集群的扩展，整个过程简单快捷，运维成本较低，满足了初创公司对成本控制的需求。
————————————————
版权声明：本文为CSDN博主「没事学AI」的原创文章，遵循CC 4.0 BY-SA版权协议，转载请附上原文出处链接及本声明。
原文链接：https://blog.csdn.net/ZuanShi1111/article/details/150615343