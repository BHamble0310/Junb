package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.salecard.di.IncomeService
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.IntegerType
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

/**
 * 酬金营收日报表告警
 */
object ScopeSalecardRevenNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-营收日报表告警"
  //告警接口
  val url = "https://cms-admin.jetmobo.com/api/monitor/senMonitorData"
  //linux临时路径
  val localTmpPath = s"/tmp/chenzy-reven/csv/"
  //hdfs文件路径
  val filePath = "/user/chenzy/notification/salecardReven/"
  val cleanOperator = udf((operatorName: String, productName: String) => {
    if (operatorName == null) {
      ""
    } else if (operatorName.contains("中国移动集运中心")) {
      "中国移动集运中心"
    } else if (operatorName.contains("江苏移动")) {
      "江苏移动"
    } else if (operatorName.contains("广东广州移动")) {
      "广东广州移动"
    } else if (operatorName.contains("湖南电信")) {
      "湖南电信"
    } else if (operatorName.contains("中国电信")) {
      "中国电信"
    } else if (operatorName.contains("广东电信")) {
      "广东电信"
    } else if (productName.contains("联通") && productName.contains("K")) {
      "联通K计划"
    } else if (productName.contains("深圳联通") && productName.contains("L")) {
      productName
    } else if (productName.contains("长沙联通") && productName.contains("L")) {
      productName
    } else {
      ""
    }
  })
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    //获取营收日报表
    val incomeDF = new IncomeService().getDF().filter(filterPtDay)
    //触发告警数据
    pushData(incomeDF: DataFrame)

  }

  /**
   * 将不同产品数据进行推送通报
   *
   * @param spark
   */
  def pushData(incomeDF: DataFrame)(implicit spark: SparkSession) = {
    val incomeSelectColDF = incomeDF
      .withColumn("PRODUCT_NAME", cleanOperator(col("OPERATOR_NAME"), col("PRODUCT_NAME")))
      .filter(col("PRODUCT_NAME").notEqual(""))
      //选择计算字段
      .select("ST_TM", "PRODUCT_NAME", "DATA_AFFILIATION_NAME", "CONSUME", "DIY_TRACED_EFFECTIVE_CNT",
        "DIY_EFFECTIVE_CNT", "EFFECTIVE_CNT", "FILL_CNT", "ORDER_CNT", "DELIVERIES_CNT", "SIGN_CNT", "ACTIVE_CNT", "RECHARGE_CNT", "pt_day")
      .na.fill(0)
      .cache()

    val productNameList: Array[String] = incomeSelectColDF.select("product_name").distinct().rdd.map(r => r(0).toString).collect()
    for (productName <- productNameList) {
      val (notificationDataAffiliation, notificationDataAll) = incomeNotificationData(incomeSelectColDF: DataFrame, productName: String)
      println("产品名称==================>", productName)
      if (notificationDataAffiliation != null) {
        var hdfsFilePath = ""
        //============================推送数据归属维度数据====================================
        hdfsFilePath = filePath + productName + "affiliation/"
        println("通报数据归属维度的产品名称hdfs地址", hdfsFilePath)
        notificationDataAffiliation.coalesce(1).orderBy(desc("ST_TM")).write.option("header", true).mode("overwrite").csv(hdfsFilePath)
        val textBodyMap1 = Map("monitorId" -> "202301111709001", "title" -> productName)
        val response1 = cmsNotification(url, hdfsFilePath, localTmpPath + "affiliation/", textBodyMap1)
        println(response1)
        Thread.sleep(6000)
        //============================推送总维度数据====================================
        hdfsFilePath = filePath + productName + "all/"
        println("通报总维度的产品名称hdfs地址", hdfsFilePath)
        notificationDataAll.coalesce(1).orderBy(desc("ST_TM")).write.option("header", true).mode("overwrite").csv(hdfsFilePath)
        val textBodyMap2 = Map("monitorId" -> "202301111709002", "title" -> productName)
        val response2 = cmsNotification(url, hdfsFilePath, localTmpPath + "all/", textBodyMap2)
        println(response2)
        Thread.sleep(6000)
      }
    }
    logger.info("通报csv文件写入hdfs完毕！")

  }

  /**
   * 营收日报表告警数据
   *
   * @param incomeDF 酬金营收日报表
   * @return
   */
  def incomeNotificationData(incomeDF: DataFrame, productName: String): (DataFrame, DataFrame) = {
    var affiliationNotification: DataFrame = null
    var allNotification: DataFrame = null
    val today = DateTimeUtil.getDateStr("yyyyMMdd")
    //三天前
    val lastThreeDay = DateTimeUtil.getDateString(today, -3, "yyyyMMdd")
    println("lastThreeDay=", lastThreeDay)
    val incomeDFClean = incomeDF.filter(col("PRODUCT_NAME").equalTo(productName))
    val notificationDataAffiliation = incomeDFClean
      .groupBy("ST_TM", "DATA_AFFILIATION_NAME", "pt_day")
      .agg(
        sum("CONSUME").as("CONSUME"),
        sum("DIY_TRACED_EFFECTIVE_CNT").as("DIY_TRACED_EFFECTIVE_CNT"),
        sum("DIY_EFFECTIVE_CNT").as("DIY_EFFECTIVE_CNT"),
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("FILL_CNT").as("FILL_CNT"),
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("DELIVERIES_CNT").as("DELIVERIES_CNT"),
        sum("ACTIVE_CNT").as("ACTIVE_CNT"),
        sum("SIGN_CNT").as("SIGN_CNT"),
        sum("RECHARGE_CNT").as("RECHARGE_CNT")
      )

    val lastThreeDayDf = notificationDataAffiliation.filter(col("pt_day").geq(lastThreeDay) and col("DIY_EFFECTIVE_CNT").gt(50))
    if (lastThreeDayDf.count() > 0) {
      //分数据归属告警数据
      affiliationNotification = notificationDataAffiliation
        .withColumn("JOINABLE_COST", (when(col("DIY_TRACED_EFFECTIVE_CNT").equalTo(0), 0).otherwise(col("CONSUME") / col("DIY_TRACED_EFFECTIVE_CNT"))).cast("decimal(10,2)"))
        .withColumn("DIY_EFFECTIVE_CNT", col("DIY_EFFECTIVE_CNT").cast(IntegerType))
        .withColumn("EFFECTIVE_RATE", concat((when(col("FILL_CNT").equalTo(0), 0).otherwise(col("EFFECTIVE_CNT") / col("FILL_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("ORDER_RATE", concat((when(col("EFFECTIVE_CNT").equalTo(0), 0).otherwise(col("ORDER_CNT") / col("EFFECTIVE_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("DELIVERIES_RATE", concat((when(col("ORDER_CNT").equalTo(0), 0).otherwise(col("DELIVERIES_CNT") / col("ORDER_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("SIGN_RATE", concat((when(col("DELIVERIES_CNT").equalTo(0), 0).otherwise(col("SIGN_CNT") / col("DELIVERIES_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("ACTIVE_RATE", concat((when(col("DIY_EFFECTIVE_CNT").equalTo(0), 0).otherwise(col("ACTIVE_CNT") / col("DIY_EFFECTIVE_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("RECHARGE_RATE", concat((when(col("ACTIVE_CNT").equalTo(0), 0).otherwise(col("RECHARGE_CNT") / col("ACTIVE_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .select("ST_TM", "DATA_AFFILIATION_NAME", "JOINABLE_COST", "DIY_EFFECTIVE_CNT", "EFFECTIVE_RATE", "ORDER_RATE", "DELIVERIES_RATE", "SIGN_RATE", "ACTIVE_RATE", "RECHARGE_RATE")
        .withColumnRenamed("DIY_EFFECTIVE_CNT", "EFFECTIVE_CNT")
      //汇总告警数据
      allNotification = incomeDFClean
        .groupBy("ST_TM")
        .agg(
          sum("CONSUME").as("CONSUME"),
          sum("DIY_TRACED_EFFECTIVE_CNT").as("DIY_TRACED_EFFECTIVE_CNT"),
          sum("DIY_EFFECTIVE_CNT").as("DIY_EFFECTIVE_CNT"),
          sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
          sum("FILL_CNT").as("FILL_CNT"),
          sum("ORDER_CNT").as("ORDER_CNT"),
          sum("DELIVERIES_CNT").as("DELIVERIES_CNT"),
          sum("ACTIVE_CNT").as("ACTIVE_CNT"),
          sum("SIGN_CNT").as("SIGN_CNT"),
          sum("RECHARGE_CNT").as("RECHARGE_CNT")
        )
        .withColumn("JOINABLE_COST", (when(col("DIY_TRACED_EFFECTIVE_CNT").equalTo(0), 0).otherwise(col("CONSUME") / col("DIY_TRACED_EFFECTIVE_CNT"))).cast("decimal(10,2)"))
        .withColumn("DIY_EFFECTIVE_CNT", col("DIY_EFFECTIVE_CNT").cast(IntegerType))
        .withColumn("EFFECTIVE_RATE", concat((when(col("FILL_CNT").equalTo(0), 0).otherwise(col("EFFECTIVE_CNT") / col("FILL_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("ORDER_RATE", concat((when(col("EFFECTIVE_CNT").equalTo(0), 0).otherwise(col("ORDER_CNT") / col("EFFECTIVE_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("DELIVERIES_RATE", concat((when(col("ORDER_CNT").equalTo(0), 0).otherwise(col("DELIVERIES_CNT") / col("ORDER_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("SIGN_RATE", concat((when(col("DELIVERIES_CNT").equalTo(0), 0).otherwise(col("SIGN_CNT") / col("DELIVERIES_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("ACTIVE_RATE", concat((when(col("DIY_EFFECTIVE_CNT").equalTo(0), 0).otherwise(col("ACTIVE_CNT") / col("DIY_EFFECTIVE_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .withColumn("RECHARGE_RATE", concat((when(col("ACTIVE_CNT").equalTo(0), 0).otherwise(col("RECHARGE_CNT") / col("ACTIVE_CNT")) * lit(100)).cast("decimal(10,2)"), lit("%")))
        .select("ST_TM", "JOINABLE_COST", "DIY_EFFECTIVE_CNT", "EFFECTIVE_RATE", "ORDER_RATE", "DELIVERIES_RATE", "SIGN_RATE", "ACTIVE_RATE", "RECHARGE_RATE")
        .withColumnRenamed("DIY_EFFECTIVE_CNT", "EFFECTIVE_CNT")
    }

    (affiliationNotification, allNotification)
  }
}
