package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.fourelments.UserAssetsApi
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.notification.ScopeMediaNotification.getDateNow
import com.junbo.dw.scope.salecard.notification.ScopeSalecardRevenReportNotification.{cmsNotification, notifyUrl, pushData}
import com.junbo.dw.service.goodnumber.GoodNumberOrderService
import com.junbo.dw.service.salecard.di.PhonePrefixService
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions.col
import org.slf4j.{Logger, LoggerFactory}
import org.apache.spark.sql.functions._
import org.apache.spark.storage.StorageLevel
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.types._
import org.apache.spark.sql.expressions.UserDefinedFunction
import org.apache.spark.sql.{Column, DataFrame, SparkSession}

object ScopeSpiderNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-爬虫统计数据对比告警"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    //投放平台告警接口(不用改)
    val url = "https://cms-admin.jetmobo.com/api/monitor/senMonitorData"
    //val url = "http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData"
    //本地临时文件目录
    val localTmpPath = s"/tmp/syw-test/csv"

    //媒体域到四大营收报表(小卡，存量，靓号，宽表)媒体侧消耗数据监控告警脚本
    spark.sql("refresh table TD_MEDIA_CREATIVE_COST_REPORT_DI")
    spark.sql("refresh table TM_SALECARD_CONSUME_DI")
    spark.sql("refresh table TM_SALECARD_UNIVERSAL_DI_20200205")
    spark.sql("refresh table TO_SALECARD_REVENUE_REPORT_DI_20200205")
    spark.sql("refresh table TD_FLOW_ANALYSIS_DI")
    spark.sql("refresh table TD_GOOD_NUMBER_REVENUE_REPORT_NEW_DI")
    spark.sql("refresh table TM_PUB_MEDIA_ACCOUNT_NF")
    spark.sql("refresh table TD_BROADBAND_ANALYSIS_DI")
    spark.sql("refresh table TD_SALECARD_PRODUCT_WIDE_TABLE")
    spark.sql("refresh table TD_CHANNEL_INFO_WIDE_TABLE")


    val product = spark.read.table("TD_SALECARD_PRODUCT_WIDE_TABLE")
    val channel = spark.read.table("TD_CHANNEL_INFO_WIDE_TABLE")

    val dimension = channel.drop("optimizer", "operator_name", "media_code", "product_name", "media_name")
      .join(product, Seq("PRODUCT_CODE"), "left")
      .withColumnRenamed("ACCOUNT_ID", "ACCOUNT_ID_CHANNEL")
      .drop("CUST_NAME", "ACCOUNT_ID", "ACCOUNT_OPERATE_TYPE")
      .distinct()

    val getBusinessNameToProductType = udf((productType: String) => {
      productType match {
        case "流量包" => "组合包"
        case "卡券业务" => "卡券"
        case "酬金业务" => "号卡"
        case "靓号业务" => "靓号"
        case "物联网卡" => "互联通讯"
        case "宽带业务" => "宽带"
        case _ => "待添加映射"
      }
    })

    val getProductTypeStr = udf((productType: String) => {
      productType match {
        case "1" => "号卡"
        case "2" => "组合包"
        case "3" => "宽带"
        case "6" => "靓号"
        case "9" => "卡券"
        case "10" => "互联通讯"
        case _ => "待录入类型"
      }
    })
    val day: String = getDateNow()

    val StartTime = DateTimeUtil.getDateString(day, -3).replace("-", "")
    val endTime = DateTimeUtil.getDateString(day, -1).replace("-", "")

    val filterPtDay = col("pt_day").between(StartTime, endTime)
    val unit_cost="decimal(18,6)"

    //读取运营商消耗表帐号消耗数据
    val ConsumeResult = spark.read.table("TM_SALECARD_CONSUME_DI")
      .filter(filterPtDay and !col("PRODUCT_TYPE_STR").equalTo("互联通讯"))
      //.filter(filterPtDay)
      .groupBy("pt_day", "ACCOUNT_ID")
      .agg((sum("stat_cost").cast(unit_cost)).as("CONSUME_COST"))
    //.show(10,false)

    //获取酬金万能日报表帐号消耗数据
    val UniversalResult = spark.read.table("TM_SALECARD_UNIVERSAL_DI_20200205")
      .filter(filterPtDay)
      .withColumn("BUSINESS_NAME", getBusinessNameToProductType(col("BUSINESS_NAME")))
      .withColumnRenamed("BUSINESS_NAME", "PRODUCT_TYPE_STR")
      .groupBy("pt_day", "ACCOUNT_ID")
      .agg((sum("real_consume").cast(unit_cost)).as("UNIVERSAL_COST"))

    // //获取小卡营收日报表消耗
    val SalecardReport = spark.read.table("TO_SALECARD_REVENUE_REPORT_DI_20200205")
      .filter(filterPtDay)
      .drop("ACCOUNT_ID")
      .withColumnRenamed("OLD_ACCOUNT_ID", "ACCOUNT_ID")
      .withColumn("PRODUCT_TYPE_STR", lit("号卡"))
      .groupBy("pt_day", "ACCOUNT_ID")
      .agg(sum("NEW_ACCOUNT_COST").as("COST"))

    //获取存量业务营收日报表消耗
    //20240611增加排除导入消耗数据
    val FlowDiReport = spark.read.table("TD_FLOW_ANALYSIS_DI")
      .filter(filterPtDay and !col("media_name").isin("场景化运营-今日头条") and col("PRODUCT_TYPE_STR").equalTo("组合包"))
      .drop("ACCOUNT_ID")
      .withColumnRenamed("OLD_ACCOUNT_ID", "ACCOUNT_ID")
      .withColumn("PRODUCT_TYPE_STR", getProductTypeStr(col("PRODUCT_TYPE")))
      .groupBy("pt_day", "ACCOUNT_ID")
      .agg(sum("stat_cost").as("COST"))

    //获取卡券业务营收日报表消耗
    val KaQuanDiReport = spark.read.table("TD_FLOW_ANALYSIS_DI")
      .filter(filterPtDay and !col("media_name").isin("场景化运营-今日头条") and col("PRODUCT_TYPE_STR").equalTo("卡券"))
      .drop("ACCOUNT_ID")
      .withColumnRenamed("OLD_ACCOUNT_ID", "ACCOUNT_ID")
      .withColumn("PRODUCT_TYPE_STR", getProductTypeStr(col("PRODUCT_TYPE")))
      .groupBy("pt_day", "ACCOUNT_ID")
      .agg(sum("stat_cost").as("COST"))

    //获取高值业务营收日报表消耗
    val GoodNumberReport = spark.read.table("TD_GOOD_NUMBER_REVENUE_REPORT_NEW_DI")
      .filter(filterPtDay)
      .withColumn("PRODUCT_TYPE_STR", lit("靓号"))
      .groupBy("pt_day", "ACCOUNT_ID")
      .agg(sum("stat_cost").as("COST"))

    //获取宽带业务营收日报表消耗
    val BroadbandResult = spark.read.table("TD_BROADBAND_ANALYSIS_DI")
      .filter(filterPtDay)
      .withColumn("PRODUCT_TYPE_STR", lit("宽带"))
      .groupBy("pt_day", "ACCOUNT_ID")
      .agg(sum("stat_cost").as("COST"))
    //获取互联通讯营收日报表消耗
//    val InternetResult = spark.read.table("tm_internet_comm_rev_report")
//      .filter(filterPtDay)
//      .withColumn("PRODUCT_TYPE_STR", lit("互联通讯"))
//      .groupBy("pt_day", "ACCOUNT_ID")
//      .agg(sum("stat_cost").as("COST"))
    //几大业务营收报表进行union关联数据取消耗
    val DiResult = SalecardReport.unionByName(FlowDiReport).unionByName(KaQuanDiReport).unionByName(GoodNumberReport)//.unionByName(BroadbandResult)
      .groupBy("pt_day", "account_id")
      .agg((sum("COST").cast(unit_cost)).as("REVENUE_COST"))

    val win = Window.partitionBy("ST_TM", "final_channel").orderBy(col("STAT_COST").desc)
    //媒体域宽表消耗数据
    val MediaResult = spark.read.table("TD_MEDIA_CREATIVE_COST_REPORT_DI")
      .filter(filterPtDay and !col("DATA_AFFILIATION_NAME").isin("骏伯-自播", "直播代播")
        and !col("ACCOUNT_OPERATE_TYPE").contains("代运营") and col("BUSINESS_NAME").isin("酬金业务", "靓号业务", "流量包", "卡券业务"))
      //当一个PID存在多个账户ID数据时，开窗选取消耗大的账户ID
      .withColumn("rn", row_number().over(win))
      .withColumn("ACCOUNT_ID", when(!col("rn").equalTo(1) and !col("final_channel").equalTo("") and !col("final_channel").isNull, first("ACCOUNT_ID").over(win)).otherwise(col("ACCOUNT_ID")))
      .withColumn("ST_TM", date_format(col("ST_TM"), "yyyy-MM-dd"))
      .withColumnRenamed("final_channel", "CHANNEL")
      .join(dimension, Seq("CHANNEL"), "left")
      .withColumn("PRODUCT_TYPE_STR", getProductTypeStr(col("PRODUCT_TYPE")))
      .withColumn("BUSINESS_NAME", getBusinessNameToProductType(col("BUSINESS_NAME")))
      //当PID为空无法匹配到产品类型时，将产品类型设置为业务类型
      .withColumn("PRODUCT_TYPE_STR", when(col("PRODUCT_TYPE_STR").equalTo("") or col("PRODUCT_TYPE_STR").isNull
        or col("PRODUCT_TYPE_STR").equalTo("待录入类型"), col("BUSINESS_NAME")).otherwise(col("PRODUCT_TYPE_STR")))
      .withColumn("ACCOUNT_ID", when(col("ACCOUNT_ID_CHANNEL").isNull or col("ACCOUNT_ID_CHANNEL").equalTo(""), col("ACCOUNT_ID")).otherwise(col("ACCOUNT_ID_CHANNEL")))
      //.drop("ACCOUNT_ID")
      //.withColumnRenamed("ACCOUNT_ID_CHANNEL","ACCOUNT_ID")
      .groupBy("ACCOUNT_ID", "MEDIA_NAME", "PRODUCT_TYPE_STR", "pt_day")
      .agg((sum("STAT_COST").cast(unit_cost)).as("MEDIA_COST"))

    //各个营收报表进行关联得到各个节点的消耗数据
    //20240611增加消耗字段填充为0
    val NewResult = MediaResult
      .join(ConsumeResult, Seq("pt_day", "ACCOUNT_ID"), "left")
      .join(UniversalResult, Seq("pt_day", "ACCOUNT_ID"), "left")
      .join(DiResult, Seq("pt_day", "ACCOUNT_ID"), "left")
      .na.fill(Map("CONSUME_COST" -> 0))
      .na.fill(Map("UNIVERSAL_COST" -> 0))
      .na.fill(Map("REVENUE_COST" -> 0))

    val costAlarm = NewResult
      .withColumn("pt_day", to_date(col("pt_day").cast("string"), "yyyyMMdd"))
      .withColumn("ST_TM", date_format(col("pt_day"), "yyyy-MM-dd"))
      .drop("pt_day")
      .filter(col("MEDIA_COST").gt(0) and !col("media_name").isin("头条小程序自播", "巨量千川"))
      .withColumn("UNIVERSAL_COST", when(col("PRODUCT_TYPE_STR").equalTo("号卡"), col("UNIVERSAL_COST")).otherwise("/"))
      .withColumn("DIFF_COST", (col("MEDIA_COST") - col("REVENUE_COST")).cast(unit_cost))
      .filter(abs(col("DIFF_COST")).gt(50))
      .withColumnRenamed("product_type_str", "BUSINESS_NAME")
      //优化师（吴欣林）考虑A账户（别人转给她的）归属不到她，改绑本人PID进行投放,所以在这里作排除处理
      //增加已知帐号为实际投放与帐号绑定帐号不一致投放不改绑排除
      .filter(!col("ACCOUNT_ID").isin("39036856", "26526652", "26526659"))
      .select("ST_TM", "ACCOUNT_ID", "MEDIA_NAME", "BUSINESS_NAME", "MEDIA_COST", "CONSUME_COST", "UNIVERSAL_COST", "REVENUE_COST", "DIFF_COST")
    //costAlarm.show(100,false)

    //hdfs告警文件所在目录
    val costhdfs = "/user/shuyw/cost/"
    costAlarm
      .orderBy(col("ST_TM").desc)
      .repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/cost/")
    //其他文本参数
    val costTextBodyMap = Map("monitorId" -> "202306061608001")
    val costTextBodyMap1 = Map("monitorId" -> "202309251945001")
    //执行告警
    cmsNotification(url, costhdfs, localTmpPath, costTextBodyMap)
    cmsNotification(url, costhdfs, localTmpPath, costTextBodyMap1)


    val lianghao = new GoodNumberOrderService().getDF().withColumn("USER_ID", col("NUMBER_USER_ID"))
      .where(col("pt_day").equalTo(StartTime)
        and col("order_status").isin(1, 6, 13))

    val phonePrefixDf = new PhonePrefixService().getDF()(spark)
    val returnDf = UserAssetsApi.executeGetApiDimension(lianghao, phonePrefixDf)
    returnDf.createTempView("lianghao")

    val orderAlarm: DataFrame = spark.sql(
      """
        |with t1 as (
        |    select a.pt_day,a.sys_order_id,operator_order_code as `order_code`,sys_order_status,business_type,pid,msg
        |    from to_junbo_junbo_order a
        |    WHERE a.pt_day between date_format(date_add(now(), -20), "yyyyMMdd") and date_format(date_add(now(), -1), "yyyyMMdd")
        |),
        |t2 as (
        |    select b.pt_day,b.sys_order_id,complaint_status
        |    from to_junbo_order_flow_ext b
        |    WHERE b.pt_day between date_format(date_add(now(), -20), "yyyyMMdd") and date_format(date_add(now(), -1), "yyyyMMdd")
        |),
        |t3 as(
        |    select t1.pt_day,t1.sys_order_id,t1.order_code,t1.sys_order_status,t1.business_type,t2.complaint_status,t1.pid,t1.msg
        |    from t1
        |    left join t2 on t1.sys_order_id = t2.sys_order_id
        |),
        |salecard_cnt as (
        |  select
        |  pt_day,
        |  pid,
        |  '号卡' AS BUSINESS_NAME,
        |  COUNT(DISTINCT CASE WHEN business_type = 1 AND sys_order_status NOT IN (1, 2, 3, 5, 20, 21, 22, 23, 24) THEN sys_order_id END) AS ORDER_CNT,
        |  COUNT(DISTINCT CASE WHEN business_type = 1 AND sys_order_status IN (17, 18, 19) THEN sys_order_id END) AS ACTIVE_CNT
        |  from  t3
        |  GROUP BY pt_day,pid
        |  ),
        |flow_cnt as(
        |     select
        |    pt_day as pt_day,
        |    pid as pid,
        |    '组合包' AS BUSINESS_NAME,
        |    count(distinct SYS_ORDER_ID) AS ORDER_CNT,
        |    '0' AS ACTIVE_CNT
        |  from t3
        |  where business_type = 2
        |    and (
        |    (SYS_ORDER_STATUS in(7,14))
        |    or ((complaint_status = 20) and ! if(order_code = '' or order_code is null,'',order_code) like 'CC%')
        |    )
        |    and pid not in(94397)
        |  group by pt_day,pid
        |),
        |clean_og_goodNumber as(
        | select
        |    pt_day,
        |      pid,
        |      order_code,
        |      media_name,
        |            AAA11,
        |    row_number() over(
        |     partition by pt_day,
        |        media_name,
        |        -- AAA11
        |        PHONE
        |        order by
        |        pt_day desc
        |      ) as rn
        |    from lianghao
        |  --where
        |    --pt_day between date_format(date_add(now(), -20), "yyyyMMdd") and date_format(date_add(now(), -1), "yyyyMMdd")
        |    --and order_status in (1, 6, 13)
        |),
        |clean_og_goodNumber_filter as (
        |  select
        |    pt_day,
        |    pid,
        |    order_code
        |  from
        |    clean_og_goodNumber
        |  where
        |    rn = 1
        |),
        |og_goodNumber_cnt as(
        |select
        |  pt_day,
        |  pid,
        |  "靓号" as BUSINESS_NAME,
        |  count(distinct order_code) as ORDER_CNT,
        |  '0' AS ACTIVE_CNT
        |from
        |  clean_og_goodNumber_filter
        |group by
        |  pt_day,
        |  pid
        |),
        |og_all_cnt as(
        |    select
        |        pt_day,
        |        pid,
        |        '号卡' AS BUSINESS_NAME,
        |        ORDER_CNT,
        |        ACTIVE_CNT
        |    from salecard_cnt
        |    union
        |    select
        |        pt_day,
        |        pid,
        |        BUSINESS_NAME,
        |        ORDER_CNT,
        |        ACTIVE_CNT
        |    from flow_cnt
        |    union
        |    select
        |        pt_day,
        |        pid,
        |        business_name,
        |        order_cnt,
        |        active_cnt
        |    from og_goodNumber_cnt
        |),
        |goodNumber_data as (
        |  select
        |    pt_day,
        |    media_name,
        |    AAA11,
        |    is_order_success,
        |    channel,
        |    PRODUCT_TYPE_STR,
        |    row_number() over(
        |      partition by pt_day, media_name, AAA11
        |      order by pt_day desc
        |    ) as rn
        |  from
        |    TD_SALECARD_ORDER_TOPIC
        |  where
        |    pt_day between date_format(date_add(now(), -20), "yyyyMMdd") and date_format(date_add(now(), -1), "yyyyMMdd")
        |    and (SYS_ORDER_ID like 'GN%' or SYS_ORDER_ID like 'gn%')
        |    and PRODUCT_TYPE_STR = "靓号"
        |),
        |goodNumber_cnt_topic as (
        |  select
        |    pt_day,
        |    channel,
        |    is_order_success,
        |    PRODUCT_TYPE_STR
        |  from
        |    goodNumber_data
        |  where
        |    rn = 1
        |),
        |order_topic1_cnt as(
        |    select
        |      pt_day,
        |      channel as pid,
        |      sum(case when is_order_success =1  then 1 else 0 end) as order_cnt,
        |      sum(case when is_active =1  then 1 else 0 end) as active_cnt,
        |      PRODUCT_TYPE_STR as BUSINESS_NAME
        |    from
        |      TD_SALECARD_ORDER_TOPIC
        |    where
        |      pt_day between date_format(date_add(now(), -20), "yyyyMMdd") and date_format(date_add(now(), -1), "yyyyMMdd")
        |      and PRODUCT_TYPE_STR = "号卡"
        |    group by
        |      pt_day,
        |      channel,
        |      PRODUCT_TYPE_STR
        |    union
        |   select
        |    pt_day,
        |    channel as pid,
        |    sum(is_order_success) as order_cnt,
        |    '0' AS ACTIVE_CNT,
        |    PRODUCT_TYPE_STR as BUSINESS_NAME
        |  from
        |    goodNumber_cnt_topic
        |  group by
        |    pt_day, channel, PRODUCT_TYPE_STR
        |    union
        |    select
        |      pt_day,
        |      channel as pid,
        |      sum(case when is_order_success =1  then 1 else 0 end) as order_cnt,
        |      '0' AS ACTIVE_CNT,
        |      PRODUCT_TYPE_STR as BUSINESS_NAME
        |    from
        |      TD_SALECARD_ORDER_TOPIC
        |    where
        |      pt_day between date_format(date_add(now(), -20), "yyyyMMdd") and date_format(date_add(now(), -1), "yyyyMMdd")
        |      and PRODUCT_TYPE_STR = "组合包"
        |      and channel not in(94397)
        |    group by
        |      pt_day,
        |      channel,
        |      PRODUCT_TYPE_STR
        |    union
        |    select
        |       pt_day,
        |       channel as pid,
        |       sum(is_order_success) as order_cnt,
        |       '0' AS ACTIVE_CNT,
        |       PRODUCT_TYPE_STR as BUSINESS_NAME
        |     from
        |      goodNumber_cnt_topic
        |    group by
        |       pt_day, channel, PRODUCT_TYPE_STR
        |
        |),
        |report_order_cnt as(
        |    select
        |      pt_day,
        |      OLD_CHANNEL as pid,
        |      sum(ORDER_CNT) as ORDER_CNT,
        |      sum(active_cnt) as active_cnt,
        |      "号卡" as BUSINESS_NAME
        |    from
        |      TO_SALECARD_REVENUE_REPORT_DI_20200205
        |    where
        |      pt_day between date_format(date_add(now(), -20), "yyyyMMdd") and date_format(date_add(now(), -1), "yyyyMMdd")
        |    group by
        |      pt_day,
        |      OLD_CHANNEL
        |    union
        |    select
        |      pt_day,
        |      channel as pid,
        |      sum(ORDER_CNT) as ORDER_CNT,
        |      "0" as active_cnt,
        |      product_type_str as BUSINESS_NAME
        |    from
        |      TD_FLOW_ANALYSIS_DI
        |    where
        |      pt_day between date_format(date_add(now(), -20), "yyyyMMdd") and date_format(date_add(now(), -1), "yyyyMMdd")
        |      and channel not in(94397)
        |      and product_type_str="组合包"
        |    group by
        |      pt_day,
        |      product_type_str,
        |      channel
        |      union
        |      select
        |        pt_day,
        |        pid,
        |        sum(ORDER_CNT) as ORDER_CNT,
        |        "0" as active_cnt,
        |        "靓号" as BUSINESS_NAME
        |      from
        |        TD_GOOD_NUMBER_REVENUE_REPORT_NEW_DI
        |      where
        |        pt_day between date_format(date_add(now(), -20), "yyyyMMdd") and date_format(date_add(now(), -1), "yyyyMMdd")
        |      group by
        |        pt_day,
        |        pid
        |)
        |select
        |  CONCAT(SUBSTR(a.pt_day, 1, 4), '-', SUBSTR(a.pt_day, 5, 2), '-', SUBSTR(a.pt_day, 7, 2)) AS ST_TM,
        |  a.BUSINESS_NAME as BUSINESS_NAME,
        |  a.pid as PID,
        |  a.ORDER_CNT as ORI_ORDER,
        |  b.ORDER_CNT as DO_ORDER,
        |  a.ACTIVE_CNT as OG_ACTIVE,
        |  b.ACTIVE_CNT as DO_ACTIVE,
        |  c.ORDER_CNT as RE_ORDER,
        |  c.ACTIVE_CNT as RE_ACTIVE,
        |  c.ORDER_CNT - a.ORDER_CNT as DIFF,
        |  c.ACTIVE_CNT - a.ACTIVE_CNT as DIFF_ACTIVE
        |  from(
        |    select pt_day,pid,ORDER_CNT,ACTIVE_CNT,BUSINESS_NAME
        |    from og_all_cnt) a
        |  left join
        |  (select pt_day,pid,ORDER_CNT,ACTIVE_CNT,BUSINESS_NAME
        |    from order_topic1_cnt)b
        |  on a.pt_day = b.pt_day
        |        and a.BUSINESS_NAME = b.BUSINESS_NAME
        |        and a.pid = b.pid
        |  left join
        |  (select pt_day,pid,ORDER_CNT,ACTIVE_CNT,BUSINESS_NAME
        |    from report_order_cnt)c
        |  on a.pt_day = c.pt_day
        |        and a.BUSINESS_NAME = c.BUSINESS_NAME
        |        and a.pid = c.pid
        |  where (abs(c.ORDER_CNT - a.ORDER_CNT) > a.ORDER_CNT * 0.3 and abs(c.ORDER_CNT - a.ORDER_CNT) > 5)
        |       or (abs(c.ACTIVE_CNT - a.ACTIVE_CNT) > a.ACTIVE_CNT * 0.3 and abs(c.ACTIVE_CNT - a.ACTIVE_CNT) > 5)
        |"""
        .stripMargin)
    pushData(orderAlarm)

    //订单域数据归属为空
    val affiliationAlarm = spark.sql("select distinct(ACCOUNT_ID),DATA_AFFILIATION_NAME from TD_SALECARD_ORDER_TOPIC where pt_day >= date_format(date_add(now(), -100), 'yyyyMMdd') and DATA_AFFILIATION_NAME =''")
    //hdfs告警文件所在目录
    val affiliationhdfs = "/user/shuyw/affiliation/"
    affiliationAlarm.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/affiliation/")
    //其他文本参数
    val affiliationTextBodyMap = Map("monitorId" -> "202310260926001")
    //执行告警
    cmsNotification(url, affiliationhdfs, localTmpPath, affiliationTextBodyMap)
  }

  /**
   * 推送数据
   *
   * @param data
   * @param spark
   */
  def pushData(orderAlarm: DataFrame)(implicit spark: SparkSession) {

    val hdfsFilePath = "/user/shuyw/ordercnt/Azkaban"
    val localTmpPath = "/local/tmp/user/ordercnt/Azkaban/"

    // 查询大于两小时调度
    val result = orderAlarm
      .withColumnRenamed("ST_TM", "日期")
      .withColumnRenamed("BUSINESS_NAME", "业务类型")
      .withColumnRenamed("PID", "PID")
      .withColumnRenamed("ORI_ORDER", "源表下单数")
      .withColumnRenamed("OG_ACTIVE", "源表激活数")
      .withColumnRenamed("DO_ORDER", "订单域下单数")
      .withColumnRenamed("DO_ACTIVE", "订单域激活数")
      .withColumnRenamed("RE_ORDER", "报表下单数")
      .withColumnRenamed("RE_ACTIVE", "报表激活数")
      .withColumnRenamed("DIFF", "报表与源表下单数差异")
      .withColumnRenamed("DIFF_ACTIVE", "报表与源表激活数差异")
      .select("日期", "业务类型", "PID", "源表下单数", "源表激活数", "订单域下单数", "订单域激活数","报表下单数","报表激活数","报表与源表下单数差异","报表与源表激活数差异")
      .orderBy(col("日期").desc)

    result.coalesce(1)
      .write
      .mode("overwrite")
      .option("header", "true")
      .csv(hdfsFilePath)

    val titleName = "近20天不包含当天-运营商业务三大营收报表下单数告警"

    println("notifyUrl:" + notifyUrl)

    val textBodyMap = Map("monitorId" -> "202306061608002", "titleName" -> titleName)
    val response = cmsNotification(notifyUrl, hdfsFilePath, localTmpPath, textBodyMap)

    println("告警结果：" + response)
  }
}
