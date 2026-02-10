package com.junbo.dw.scope.salecard.notification

import com.fasterxml.jackson.annotation.JsonProperty
import com.junbo.dw.analytics.util.{DateTimeUtil, HttpUtil, MediaType}
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.goodnumber.GoodNumberRevenueNewService
import com.junbo.dw.service.salecard.di.{FlowService, IncomeService}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object ScopeBasicsReportNotice extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "告警-基础报表告警-伍将"

  private def logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    val startDay = DateTimeUtil.getDateStr("yyyyMMdd", -8)
    val endDay = DateTimeUtil.getDateStr("yyyyMMdd", -1)

    logger.info("正在处理酬金营销日报表数据...")
    val saleCardData = getSaleCardRevenueReport(startDay, endDay)
    handle(saleCardData, endDay, "酬金营销日报表")

    logger.info("正在处理靓号营销日报表数据...")
    val goodNumberData = getGoodNumberRevenueReport(startDay, endDay)
    handle(goodNumberData, endDay, "靓号营销日报表")

    logger.info("正在处理组合包&卡券日表数据...")
    val flowData = getFlowRevenueReport(startDay, endDay)
    handle(flowData, endDay, "组合包&卡券日表")
  }

  /**
   * 处理数据
   *
   * @param data
   * @param dataDay
   * @param dataName
   * @param cost
   * @param spark
   */
  private def handle(data: DataFrame, dataDay: String, dataName: String)(implicit spark: SparkSession): Unit = {

    val getABS = udf((historyAvgCost: Double, avgCost: Double) => {
      (historyAvgCost - avgCost).abs
    })

    val nowData = data.filter(col("pt_day").equalTo(dataDay))
      .groupBy("MEDIA_NAME")
      .agg(
        sum("INCOME").as("INCOME"),
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("COST").as("COST")
      )
      .withColumn("AVG_COST", when(col("EFFECTIVE_CNT").gt(0), col("COST") / col("EFFECTIVE_CNT")).otherwise(0D))
      .withColumn("AVG_COST", col("AVG_COST").cast("decimal(10,2)"))
      .withColumn("INCOME", col("INCOME").cast("decimal(10,2)"))
      .select("MEDIA_NAME", "AVG_COST", "INCOME")

    val history = data.filter(col("pt_day").lt(dataDay))
      .groupBy("MEDIA_NAME")
      .agg(
        sum("INCOME").as("INCOME"),
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("COST").as("COST")
      )
      .withColumn("HISTORY_AVG_COST", when(col("EFFECTIVE_CNT").gt(0), col("COST") / col("EFFECTIVE_CNT")).otherwise(0D))
      .withColumn("HISTORY_AVG_COST", col("HISTORY_AVG_COST").cast("decimal(10,2)"))
      .withColumn("HISTORY_INCOME", (col("INCOME") / 7).cast("decimal(10,2)"))
      .select("MEDIA_NAME", "HISTORY_AVG_COST", "HISTORY_INCOME")

    val result = nowData.join(history, Seq("MEDIA_NAME"), "full")
      .na.fill(0D)
      .withColumn("COST", getABS(col("HISTORY_AVG_COST"), col("AVG_COST")).cast("decimal(10,2)"))

    result.cache()
    result.show(false)

    var content = dataName + ":未匹配到数据"
    if (result.count() > 0) {
      content = dataName + ": "

      val message = result.rdd.map(row => {
        val media_name = row.getAs[String]("MEDIA_NAME")
        val history_avg_cost = row.getAs[java.math.BigDecimal]("HISTORY_AVG_COST")
        val AVG_COST = row.getAs[java.math.BigDecimal]("AVG_COST")
        val HISTORY_INCOME = row.getAs[java.math.BigDecimal]("HISTORY_INCOME")
        val INCOME = row.getAs[java.math.BigDecimal]("INCOME")

        val result = ("\\n[" + media_name + "：昨日收入：" + INCOME + "，昨日成本：" + AVG_COST + "，历史成本：" + history_avg_cost + "] ")

        result
      }).collect()

      content += message.mkString(",")
      pushNotice(content)
    }
  }

  /**
   * 发送通知
   *
   * @param content
   * @param spark
   */
  def pushNotice(content: String)(implicit spark: SparkSession): Unit = {

    val apiUrl = notifyUrl
    val request = "{\"sendId\":221,\"title\":\"中台底表数据告警\",\"content\":\"" + content + "\",\"atMobiles\":[]}"

    println("request:" + request)
    val post = HttpUtil.post(apiUrl, request, MediaType.APPLICATION_JSON_UTF8_VALUE, null)
    if (post != null) {
      logger.info(s"基础报表告警，返回值：${post}")
    }
    else {
      logger.info(s"基础报表告警失败，没有返回值")
    }

  }

  /**
   * 获取号卡营销日报表数据
   *
   * @param startDay
   * @param endDay
   * @param spark
   */
  private def getSaleCardRevenueReport(startDay: String, endDay: String)(implicit spark: SparkSession): DataFrame = {

    val result = new IncomeService().getDF()
      .filter(col("pt_day").between(startDay, endDay))
      .filter(col("MEDIA_NAME").isin(List("今日头条", "头条小程序", "广点通"): _*))
      .withColumn("MEDIA_NAME", when(col("MEDIA_NAME").contains("头条"), lit("今日头条"))
        .otherwise(col("MEDIA_NAME")))
      .select("pt_day", "MEDIA_NAME", "TRACED_EFFECTIVE_CNT", "CONSUME", "ACTIVATE_INCOME")
      .groupBy("pt_day", "MEDIA_NAME")
      .agg(
        sum("TRACED_EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("CONSUME").as("COST"),
        sum("ACTIVATE_INCOME").as("INCOME")
      )

    result
  }

  /**
   * 获取靓号营销日报表数据
   *
   * @param startDay
   * @param endDay
   * @param spark
   */
  private def getGoodNumberRevenueReport(startDay: String, endDay: String)(implicit spark: SparkSession): DataFrame = {

    val result = new GoodNumberRevenueNewService().getDF()
      .filter(col("pt_day").between(startDay, endDay))
      .filter(col("MEDIA_NAME").isin(List("今日头条", "头条小程序", "广点通"): _*))
      .withColumn("MEDIA_NAME", when(col("MEDIA_NAME").contains("头条"), lit("今日头条"))
        .otherwise(col("MEDIA_NAME")))
      .select("pt_day", "MEDIA_NAME", "EFFECTIVE_CNT", "REAL_COST", "COMMISSION", "REAL_CHOOSE_COST")
      .groupBy("pt_day", "MEDIA_NAME")
      .agg(
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("REAL_COST").as("COST"),
        sum(col("COMMISSION") + col("REAL_CHOOSE_COST")).as("INCOME")
      )

    result
  }

  /**
   * 获取组合包&卡券日表日报表数据
   *
   * @param startDay
   * @param endDay
   * @param spark
   */
  private def getFlowRevenueReport(startDay: String, endDay: String)(implicit spark: SparkSession): DataFrame = {

    val result = new FlowService().getDF()
      .filter(col("pt_day").between(startDay, endDay))
      .filter(col("MEDIA_NAME").isin(List("今日头条", "头条小程序", "广点通"): _*))
      .withColumn("MEDIA_NAME", when(col("MEDIA_NAME").contains("头条"), lit("今日头条"))
        .otherwise(col("MEDIA_NAME")))
      .select("pt_day", "MEDIA_NAME", "ORDER_CNT", "REAL_COST", "INCOME")
      .groupBy("pt_day", "MEDIA_NAME")
      .agg(
        sum("ORDER_CNT").as("EFFECTIVE_CNT"),
        sum("REAL_COST").as("COST"),
        sum("INCOME").as("INCOME")
      )

    result
  }


  class NoticeRequest {

    @JsonProperty("title")
    var title: String = _

    @JsonProperty("content")
    var content: String = _

    @JsonProperty("atMobiles")
    var atMobiles: Array[Integer] = _
  }
}




