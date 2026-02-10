package com.junbo.dw.scope.salecard.notification.flow

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.salecard.di.ToFlowOrderService
import com.junbo.dw.service.salecard.td.TdSalecardProductWideTableService
import org.apache.hadoop.fs.{FileSystem, Path}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, Dataset, Row, SparkSession}

/**
 * 酬金组合包订单域成功和失败订单告警
 */
object ScopeFlowSuccessAndFailOrderCntNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "组合流量包-成功和失败订单告警"

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val checkPointDir: String = "/user/chenzy/salecard_notification/checkpoint"
    spark.sparkContext.setCheckpointDir(checkPointDir)
    spark.conf.set("spark.sql.legacy.setCommandRejectsSparkCoreConfs", false)
    spark.conf.set("spark.cleaner.referenceTracking.cleanCheckpoints", "true")
    //订单数阈值
    val orderCntThreshold = 500
    val flowOrder = new ToFlowOrderService().getDF().filter(filterPtDay)
    val project = new TdSalecardProductWideTableService().getDF()
    val notificationDF = FlowOrderClean(flowOrder, project, paramEndTimeString, orderCntThreshold)
    csmNotification(notificationDF)
    deleteFilesByPath(checkPointDir)

  }

  /**
   * 通报
   *
   * @param data
   */
  def csmNotification(data: DataFrame) = {
    val filePath = "/user/chenzy/salecard_notification/flow/"
    val localTmpPath = "/local/tmp/chenzy/salecard_notification/flow/"
    val notificationDF = data
      .withColumnRenamed("REMARK", "MSG")
      .withColumnRenamed("LAST_DAY_ORDER_CNT", "ORDER_CNT")
      .withColumnRenamed("LAST_30_DAY_RATE", "LAST_MONTH_RATE")
      .cache()
    val productNameList: Array[String] = notificationDF.select("product_name").distinct().rdd.map(r => r(0).toString).collect()
    for (productName <- productNameList) {
      println("产品名称==================>", productName)
      val alarmResultDf = notificationDF.filter(col("product_name").equalTo(productName))
      val textBodyMap = Map("monitorId" -> "202308171113001", "title" -> productName)
      if (alarmResultDf != null) {
        val hdfsFilePath = filePath + productName
        println("通报的产品名称hdfs地址", hdfsFilePath)
        alarmResultDf.coalesce(1).orderBy(desc("last_day_order_cnt")).write.option("header", true).mode("overwrite").csv(hdfsFilePath)
        val response = cmsNotification(notifyUrl, hdfsFilePath, localTmpPath, textBodyMap)
        println(response)
        Thread.sleep(6000)
      }
    }
  }

  def FlowOrderClean(order: DataFrame, project: DataFrame, endday: String, orderCntThreshold: Integer): DataFrame = {
    //组合包产品
    val product = project
      .filter(col("product_type").equalTo("2"))
      .select("product_code")

    //获取昨天日期
    val lastDay = DateTimeUtil.getDateString(endday, 0, "yyyy-MM-dd").replace("-", "")
    //聚合数据
    val orderSummary = order
      .join(product, Seq("product_code"))
      .withColumn("sys_order_status_str", when(col("sys_order_status_str").equalTo("下单成功"), "下单成功").otherwise("下单失败"))
      .na.fill("")
      .groupBy("pt_day", "sys_order_status_str", "remark", "product_name")
      .agg(count("sys_order_id").as("order_cnt"))
    val checkpoint: Dataset[Row] = orderSummary.checkpoint(true)
    checkpoint.cache()
    //获取昨天产品订单数大于500的产品名称
    val lastDayProductName = checkpoint
      .filter(col("pt_day").equalTo(lastDay) and col("sys_order_status_str").equalTo("下单成功"))
      .groupBy("product_name")
      .agg(sum("order_cnt").as("order_cnt"))
      .filter(col("order_cnt").gt(orderCntThreshold))
      .select("product_name")

    //获取产品订单数大于500的订单
    val lastMonthFlowOrder = checkpoint
      .join(lastDayProductName, Seq("product_name"))

    //获取昨天订单数大于500的订单
    val lastDayOrder = lastMonthFlowOrder
      .filter(col("pt_day").equalTo(lastDay))

    //获取昨天的订单聚合数据
    val lastDayDF = FlowOrderSummary(lastDayOrder)
      .withColumnRenamed("order_cnt", "last_day_order_cnt")
      .withColumnRenamed("flow_order_cnt_all", "last_day_flow_order_cnt_all")

    //获取近30天的订单聚合数据
    val last30DayDF = FlowOrderSummary(lastMonthFlowOrder)
      .withColumnRenamed("order_cnt", "last_30_day_order_cnt")
      .withColumnRenamed("flow_order_cnt_all", "last_30_day_flow_order_cnt_all")

    //聚合得到汇总数据
    val orderWin = Window.partitionBy("sys_order_status_str", "product_name").orderBy(desc("last_day_order_cnt"))
    val result = lastDayDF.join(last30DayDF, Seq("remark", "sys_order_status_str", "product_name"), "full")
      .withColumn("rank", row_number().over(orderWin))
      .withColumn("REMARK", when(col("rank").leq(5), col("REMARK")).otherwise(lit("其他")))
      .groupBy("product_name", "remark", "sys_order_status_str")
      .agg(
        sum("last_day_order_cnt").as("last_day_order_cnt"),
        max("last_day_flow_order_cnt_all").as("last_day_flow_order_cnt_all"),
        sum("last_30_day_order_cnt").as("last_30_day_order_cnt"),
        max("last_30_day_flow_order_cnt_all").as("last_30_day_flow_order_cnt_all"))
      .na.fill(0)
      .na.fill("")
      .withColumn("LAST_DAY_RATE", when(col("last_day_flow_order_cnt_all").equalTo(0), lit("0%")).otherwise(concat((col("last_day_order_cnt") * 100 / col("last_day_flow_order_cnt_all")).cast("decimal(10,2)"), lit("%"))))
      .withColumn("LAST_30_DAY_RATE", when(col("last_30_day_flow_order_cnt_all").equalTo(0), lit("0%")).otherwise(concat((col("last_30_day_order_cnt") * 100 / col("last_30_day_flow_order_cnt_all")).cast("decimal(10,2)"), lit("%"))))
      .select("PRODUCT_NAME", "REMARK", "SYS_ORDER_STATUS_STR", "LAST_DAY_ORDER_CNT", "LAST_DAY_FLOW_ORDER_CNT_ALL", "LAST_DAY_RATE", "LAST_30_DAY_ORDER_CNT", "LAST_30_DAY_FLOW_ORDER_CNT_ALL", "LAST_30_DAY_RATE")
    result
  }

  def FlowOrderSummary(df: DataFrame): DataFrame = {
    //获取昨天的订单总数
    val flowOrderCnt = df
      .groupBy("product_name")
      .agg(sum("order_cnt").as("flow_order_cnt_all"))
    //获取昨天的成功订单数据
    val flowSucessAndFailData = df
      .filter(col("sys_order_status_str").isin("下单成功", "下单失败"))
      .withColumn("remark", regexp_replace(col("remark"), ",|\n", "。"))
      .withColumn("remark", when(col("sys_order_status_str").equalTo("下单成功"), lit("下单成功")).otherwise(col("remark")))
      .groupBy("sys_order_status_str", "remark", "product_name")
      .agg(sum("order_cnt").as("order_cnt"))
      .join(flowOrderCnt, Seq("product_name"), "left")
      .select("product_name", "sys_order_status_str", "remark", "order_cnt", "flow_order_cnt_all")
    flowSucessAndFailData
  }


  /**
   * 删除hdfs文件路径下的文件
   *
   * @param filePath hdfs目录中的文件路径
   */
  def deleteFilesByPath(filePath: String)(implicit spark: SparkSession): Any = {
    val hdfs: FileSystem = FileSystem.get(spark.sparkContext.hadoopConfiguration)
    val path = new Path(filePath)
    hdfs.listStatus(path).foreach(file => {
      hdfs.delete(file.getPath, true)
    })
  }
}
