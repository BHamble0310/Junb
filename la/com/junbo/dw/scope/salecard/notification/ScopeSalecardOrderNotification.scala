package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions.{col, concat, desc, lit}
import org.slf4j.{Logger, LoggerFactory}

object ScopeSalecardOrderNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-号卡订单告警"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    //酬金
    val cj = spark.sql(
      """
        |select
        |    OPERATOR_NAME,
        |    PRODUCT_NAME,
        |    MEDIA_NAME,
        |    sum(EFFECTIVE_CNT) as EFFECTIVE_CNT,
        |    Round(sum(CONSUME) / NULLIF(sum(EFFECTIVE_CNT),0),2) AS SINGLE_COST,
        |    Round(sum(EFFECTIVE_CNT)/ NULLIF(sum(FILL_CNT),0)* 100,2) as EFFECTIVE_RATE,
        |    Round(sum(ORDER_CNT)/ NULLIF(sum(EFFECTIVE_CNT),0)* 100,2) as ORDER_RATE,
        |    Round(sum(DELIVERIES_CNT)/ NULLIF(sum(ORDER_CNT),0)* 100,2) as DILIVER_RATE,
        |    Round(sum(SIGN_CNT)/ NULLIF(sum(DELIVERIES_CNT),0)* 100,2) as SIGN_RATE,
        |    Round(sum(PRED_ACTIVE_CNT)/ NULLIF(sum(ORDER_CNT),0)* 100,2) as PRED_ACTIVE_RATE
        |from TO_SALECARD_REVENUE_REPORT_DI_20200205
        |where pt_day = date_format(date_add(now(),-1),"yyyyMMdd")
        |and EFFECTIVE_CNT > 50
        |and (MEDIA_NAME IN ('今日头条','广点通','拼多多店铺','头条小程序','星图') or MEDIA_NAME like '%外呼%' or MEDIA_NAME like '%召回%')
        |and (operator_name like '%联通%' or operator_name like '%电信%' or operator_name like '%集运%')
        |group by OPERATOR_NAME,PRODUCT_NAME,MEDIA_NAME
        |""".stripMargin)
      .orderBy(desc("MEDIA_NAME"), desc("PRODUCT_NAME"), desc("OPERATOR_NAME"))

    //两天前数据
    val cj2 = spark.sql(
      """
        |select
        |    MEDIA_NAME,
        |    OPERATOR_NAME,
        |    PRODUCT_NAME,
        |    sum(EFFECTIVE_CNT) as EFFECTIVE_CNT2,
        |    Round(sum(CONSUME) / NULLIF(sum(EFFECTIVE_CNT),0),2) AS SINGLE_COST2,
        |    Round(sum(EFFECTIVE_CNT)/ NULLIF(sum(FILL_CNT),0)* 100,2) as EFFECTIVE_RATE2,
        |    Round(sum(ORDER_CNT)/ NULLIF(sum(EFFECTIVE_CNT),0)* 100,2) as ORDER_RATE2,
        |    Round(sum(DELIVERIES_CNT)/ NULLIF(sum(ORDER_CNT),0)* 100,2) as DILIVER_RATE2,
        |    Round(sum(SIGN_CNT)/ NULLIF(sum(DELIVERIES_CNT),0)* 100,2) as SIGN_RATE2,
        |    Round(sum(PRED_ACTIVE_CNT)/ NULLIF(sum(ORDER_CNT),0)* 100,2) as PRED_ACTIVE_RATE2
        |from TO_SALECARD_REVENUE_REPORT_DI_20200205
        |where pt_day = date_format(date_add(now(),-2),"yyyyMMdd")
        |and EFFECTIVE_CNT > 50
        |and (MEDIA_NAME IN ('今日头条','广点通','拼多多店铺','头条小程序','星图') or MEDIA_NAME like '%外呼%' or MEDIA_NAME like '%召回%')
        |and (operator_name like '%联通%' or operator_name like '%电信%' or operator_name like '%集运%')
        |group by OPERATOR_NAME,PRODUCT_NAME,MEDIA_NAME
        |""".stripMargin)

    val cjCompare = cj.join(cj2, Seq("OPERATOR_NAME", "PRODUCT_NAME", "MEDIA_NAME"), "INNER").na.fill(0)
      .withColumn("EFFECTIVE_CNT", (((col("EFFECTIVE_CNT") - col("EFFECTIVE_CNT2")) * 100) / col("EFFECTIVE_CNT2")).cast("decimal(10,2)"))
      .withColumn("SINGEL_COST", (((col("SINGLE_COST") - col("SINGLE_COST2")) * 100) / col("SINGLE_COST2")).cast("decimal(10,2)"))
      .withColumn("ORDER_RATE", (((col("ORDER_RATE") - col("ORDER_RATE2")) * 100) / col("ORDER_RATE2")).cast("decimal(10,2)"))
      .withColumn("DILIVER_RATE", (((col("DILIVER_RATE") - col("DILIVER_RATE2")) * 100) / col("DILIVER_RATE2")).cast("decimal(10,2)"))
      .withColumn("SIGN_RATE", (((col("SIGN_RATE") - col("SIGN_RATE2")) * 100) / col("SIGN_RATE2")).cast("decimal(10,2)"))
      .withColumn("PRED_ACTIVE_RATE", (((col("PRED_ACTIVE_RATE") - col("PRED_ACTIVE_RATE2")) * 100) / col("PRED_ACTIVE_RATE2")).cast("decimal(10,2)"))
      .filter(
        col("EFFECTIVE_CNT").gt("20") or col("EFFECTIVE_CNT").lt("-20")
          or col("SINGEL_COST").gt("20") or col("SINGEL_COST").lt("-20")
          or col("ORDER_RATE").gt("20") or col("ORDER_RATE").lt("-20")
          or col("DILIVER_RATE").gt("20") or col("DILIVER_RATE").lt("-20")
          or col("SIGN_RATE").gt("20") or col("SIGN_RATE").lt("-20")
          or col("PRED_ACTIVE_RATE").gt("20") or col("PRED_ACTIVE_RATE").lt("-20")
      )
      .withColumn("EFFECTIVE_CNT", concat(col("EFFECTIVE_CNT"), lit("%")))
      .withColumn("SINGEL_COST", concat(col("SINGEL_COST"), lit("%")))
      .withColumn("EFFECTIVE_RATE", concat(col("EFFECTIVE_RATE"), lit("%")))
      .withColumn("ORDER_RATE", concat(col("ORDER_RATE"), lit("%")))
      .withColumn("DILIVER_RATE", concat(col("DILIVER_RATE"), lit("%")))
      .withColumn("SIGN_RATE", concat(col("SIGN_RATE"), lit("%")))
      .withColumn("PRED_ACTIVE_RATE", concat(col("PRED_ACTIVE_RATE"), lit("%")))
      .select("MEDIA_NAME", "OPERATOR_NAME", "PRODUCT_NAME", "EFFECTIVE_CNT", "SINGEL_COST", "EFFECTIVE_RATE", "ORDER_RATE", "DILIVER_RATE", "SIGN_RATE", "PRED_ACTIVE_RATE")
      .orderBy(desc("MEDIA_NAME"), desc("PRODUCT_NAME"), desc("OPERATOR_NAME"))
    //存量
    val cl = spark.sql(
      """
        |select
        |    MEDIA_NAME,
        |    OPERATOR_NAME,
        |    PRODUCT_NAME,
        |    SUM(ORDER_CNT) AS ORDER_CNT,
        |    Round(sum(real_cost) / NULLIF(sum(ORDER_CNT),0),2) as SINGLE_COST,
        |    concat(Round(sum(ORDER_CNT) / NULLIF(sum(FILL_CNT),0) * 100,2),'%') AS ORDER_RATE
        |from TD_FLOW_ANALYSIS_DI
        |where pt_day = date_format(date_add(now(),-2),"yyyyMMdd")
        |and ORDER_CNT> 50
        |and MEDIA_NAME IN ('今日头条','广点通','拼多多店铺','头条小程序')
        |group by MEDIA_NAME,PRODUCT_NAME,OPERATOR_NAME
        |""".stripMargin)
      .orderBy(desc("MEDIA_NAME"), desc("PRODUCT_NAME"))

    //投放平台告警接口(不用改)
    val url = "https://cms-admin.jetmobo.com/api/monitor/senMonitorData"
    //hdfs告警文件所在目录
    val cjhdfs = "/user/shuyw/salecardOrderCjTb/"
    val clhdfs = "/user/shuyw/salecardOrderClTb/"
    val cjComparehdfs = "/user/shuyw/salecardOrderCjCompareTb/"
    //本地临时文件目录
    val localTmpPath = s"/tmp/syw-test/csv"

    cj.withColumn("EFFECTIVE_RATE", concat(col("EFFECTIVE_RATE"), lit("%")))
      .withColumn("ORDER_RATE", concat(col("ORDER_RATE"), lit("%")))
      .withColumn("DILIVER_RATE", concat(col("DILIVER_RATE"), lit("%")))
      .withColumn("SIGN_RATE", concat(col("SIGN_RATE"), lit("%")))
      .withColumn("PRED_ACTIVE_RATE", concat(col("PRED_ACTIVE_RATE"), lit("%")))
      .repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/salecardOrderCjTb/")

    cl.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/salecardOrderClTb/")
    cjCompare.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/salecardOrderCjCompareTb/")
    //其他文本参数
    val cjtextBodyMap = Map("monitorId" -> "202210250959001")
    val cltextBodyMap = Map("monitorId" -> "202210250959002")
    val cjComparetextBodyMap = Map("monitorId" -> "202210250959003")
    //执行告警
    cmsNotification(url, cjhdfs, localTmpPath, cjtextBodyMap)
    cmsNotification(url, clhdfs, localTmpPath, cltextBodyMap)
    cmsNotification(url, cjComparehdfs, localTmpPath, cjComparetextBodyMap)
  }
}
