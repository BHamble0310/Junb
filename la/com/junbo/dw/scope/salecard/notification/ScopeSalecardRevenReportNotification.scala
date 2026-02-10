package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.fourelments.UserAssetsApi
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.goodnumber.GoodNumberOrderService
import com.junbo.dw.service.salecard.di.PhonePrefixService
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._


object ScopeSalecardRevenReportNotification extends AppBase{

  override val appName: String = "酬金-下单数统计数据对比告警-近4天"


  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    val day: String = getDateNow()

    val startTime = DateTimeUtil.getDateString(day, -3).replace("-", "")
    val endTime = DateTimeUtil.getDateString(day, -3).replace("-", "")
    val lianghao = new GoodNumberOrderService().getDF().withColumn("USER_ID", col("NUMBER_USER_ID"))
      .where(col("pt_day").between(startTime, endTime)
        and col("order_status").isin(1, 6, 13))

    val phonePrefixDf = new PhonePrefixService().getDF()(spark)
    val returnDf = UserAssetsApi.executeGetApiDimension(lianghao, phonePrefixDf)
    returnDf.createTempView("lianghao")


    val orderAlarm: DataFrame = spark.sql(
      """
        |with t1 as (
        |    select a.pt_day,a.sys_order_id,operator_order_code as `order_code`,sys_order_status,business_type,pid,msg
        |    from to_junbo_junbo_order a
        |    WHERE a.pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
        |),
        |t2 as (
        |    select b.pt_day,b.sys_order_id,complaint_status
        |    from to_junbo_order_flow_ext b
        |    WHERE b.pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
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
        |quanyi_cnt as(
        |     select
        |     pt_day,
        |     pid,
        |     '卡券' as BUSINESS_NAME,
        |    (sum(if(SYS_ORDER_STATUS in (7, 20, 21), 1, 0))
        |    + sum(if(((SYS_ORDER_STATUS= 14 or complaint_status = 20 and SYS_ORDER_STATUS not in (22)) and ! if(order_code = ''or order_code is null,'',order_code) like 'CC%'),1,0))
        |    + sum(if((SYS_ORDER_STATUS = 22 and ! if(order_code = ''or order_code is null,'',order_code) like 'CC%'),1,0))) as ORDER_CNT,
        |    '0' AS ACTIVE_CNT
        |    from t3
        |    where business_type = 3 and msg !='支付宝夜间延迟扣费（未扣费）'
        |    group by pt_day,pid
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
        |    --pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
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
        |        BUSINESS_NAME,
        |        ORDER_CNT,
        |        ACTIVE_CNT
        |    from quanyi_cnt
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
        |    pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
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
        |      pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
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
        |   select
        |      pt_day,
        |      channel as pid,
        |      sum(case when is_order_success in(1,2) then 1 else 0 end) as order_cnt,
        |      '0' AS ACTIVE_CNT,
        |      PRODUCT_TYPE_STR as BUSINESS_NAME
        |    from
        |      TD_SALECARD_ORDER_TOPIC
        |    where
        |      pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
        |      and PRODUCT_TYPE_STR = "卡券"
        |    group by
        |      pt_day,
        |      channel,
        |      PRODUCT_TYPE_STR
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
        |      pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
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
        |      pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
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
        |      pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
        |      and channel not in(94397)
        |      and product_type_str="组合包"
        |    group by
        |      pt_day,
        |      product_type_str,
        |      channel
        |    union
        |    select
        |      pt_day,
        |      channel as pid,
        |      sum(ORDER_CNT) as ORDER_CNT,
        |      "0" as active_cnt,
        |      product_type_str as BUSINESS_NAME
        |    from
        |       TD_FLOW_ANALYSIS_DI
        |      where
        |        pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
        |        and channel not in(94397)
        |        and product_type_str="卡券"
        |      group by
        |        pt_day,
        |        product_type_str,
        |        channel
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
        |        pt_day between date_format(date_add(now(), -3), "yyyyMMdd") and date_format(date_add(now(), 0), "yyyyMMdd")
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
  }


  /**
   * 推送数据
   *
   * @param data
   * @param spark
   */
  def pushData(orderAlarm: DataFrame)(implicit spark: SparkSession) {

    val hdfsFilePath = "/user/shuyw/ordercntAlarm/Azkaban"
    val localTmpPath = "/local/tmp/user/ordercntAlarm/Azkaban/"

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

    val titleName = "近4天-运营商业务三大营收报表下单数告警"

    println("notifyUrl:" + notifyUrl)

    val textBodyMap = Map("monitorId" -> "202504251012001", "titleName" -> titleName)
    val response = cmsNotification(notifyUrl, hdfsFilePath, localTmpPath, textBodyMap)

    println("告警结果：" + response)
  }
}
