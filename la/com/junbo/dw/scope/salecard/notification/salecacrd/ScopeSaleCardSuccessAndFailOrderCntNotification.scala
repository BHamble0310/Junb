package com.junbo.dw.scope.salecard.notification.salecacrd

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.salecard.di.SalecardOrderTopicService
import org.apache.hadoop.fs.{FileSystem, Path}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, SparkSession}

/**
 * 酬金组合包订单域成功和失败订单告警
 * https://gz-junbo.feishu.cn/docx/UphzdUaLyoAZ2Ixxw7Hcj2mNnvb
 */
object ScopeSaleCardSuccessAndFailOrderCntNotification extends AppBase {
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
    //订单数阈值
    val orderCntThreshold = 500
    //占比阈值*100
    val rateThreshold = 1

    val orderWideTable = new SalecardOrderTopicService().getDF().filter(filterPtDay)
    val notificationDF = SaleCardOrderClean(orderWideTable, paramEndTimeString, orderCntThreshold, rateThreshold)
    csmNotification(notificationDF)

  }

  /**
   * 通报
   *
   * @param data
   */
  def csmNotification(data: DataFrame) = {
    val filePath = "/user/chenzy/salecard_notification/xiaoka/"
    val localTmpPath = "/local/tmp/chenzy/salecard_notification/xiaoka/"
    val notificationDF = data
      .withColumnRenamed("LAST_DAY_ORDER_CNT", "ORDER_CNT")
      .withColumnRenamed("LAST_30_DAY_RATE", "LAST_MONTH_RATE")
      .cache()
    val productNameList: Array[String] = notificationDF.select("product_name").distinct().rdd.map(r => r(0).toString).collect()
    println("产品名称列表长度==================>", productNameList.length)
    for (productName <- productNameList) {
      println("产品名称==================>", productName)
      val alarmResultDf = notificationDF.filter(col("product_name").equalTo(productName))
      val textBodyMap = Map("monitorId" -> "202309131526001", "title" -> productName)
      if (alarmResultDf != null) {
        val hdfsFilePath = filePath + productName
        println("通报的产品名称hdfs地址", hdfsFilePath)
        alarmResultDf.coalesce(1).orderBy(desc("last_day_order_cnt")).write.option("header", true).mode("overwrite").csv(hdfsFilePath)
        val response = cmsNotification(notifyUrl, hdfsFilePath, localTmpPath, textBodyMap)
        println(response, "<==================")
        Thread.sleep(6000)
      }
    }
  }

  def SaleCardOrderClean(order: DataFrame, endDay: String, orderCntThreshold: Integer, rateThreshold: Integer): DataFrame = {
    val faileStatus = List("校验无效", "下单失败")

    //聚合数据
    val orderSummary = order
      .filter(col("PRODUCT_TYPE_STR").equalTo("号卡") and col("sys_order_status_str").notEqual("骏伯校验无效"))
      .withColumn("sys_order_status_str", when(col("sys_order_status_str").isin(faileStatus: _*), "下单失败")
        .otherwise("下单成功"))
      .na.fill("")
      .groupBy("pt_day", "sys_order_status_str", "MSG", "product_name")
      .agg(count("sys_order_id").as("order_cnt"))

    orderSummary.cache()
    //获取前七天日期
    val lastSevenDay = DateTimeUtil.getDateString(endDay, -7, "yyyy-MM-dd").replace("-", "")
    val lastDay = endDay.replace("-", "")
    //获取本月产品订单数大于500的产品名称
    val lastDayProductName = orderSummary
      .filter(col("pt_day").between(lastSevenDay, lastDay)) //本月数据
      .groupBy("product_name")
      .agg(sum("order_cnt").as("order_cnt"))
      .filter(col("order_cnt").gt(orderCntThreshold))
      .select("product_name")

    //获取产品订单数大于500的订单
    val lastMonthFlowOrder = orderSummary
      .join(lastDayProductName, Seq("product_name"))

    //结束日期的所属月份
    val month = getMonth(endDay: String)
    //获取本月订单数大于500的订单
    val thisMonthOrder = lastMonthFlowOrder
      .filter(col("pt_day").between(month + "01", month + "31"))

    //获取本月的订单聚合数据
    val thisMonthDF = FlowOrderSummary(thisMonthOrder)
      .withColumnRenamed("order_cnt", "last_day_order_cnt")
      .withColumnRenamed("flow_order_cnt_all", "last_day_flow_order_cnt_all")

    //获取近30天的订单聚合数据
    val last30DayDF = FlowOrderSummary(lastMonthFlowOrder)
      .withColumnRenamed("order_cnt", "last_30_day_order_cnt")
      .withColumnRenamed("flow_order_cnt_all", "last_30_day_flow_order_cnt_all")

    //本月占比计算公式
    val rateFormula = when(col("last_day_flow_order_cnt_all").equalTo(0), lit(0)).otherwise((col("last_day_order_cnt") * 100 / col("last_day_flow_order_cnt_all")).cast("decimal(10,2)"))
    val result = thisMonthDF.join(last30DayDF, Seq("MSG", "sys_order_status_str", "product_name"), "full")
      .na.fill(0)
      .na.fill("")
      .withColumn("LAST_DAY_RATE", rateFormula)
      //下单状态 = ”校验无效、下单失败”的订单中备注内容，其中失败原因展示上述“占比” > 1%，小于的归为“其他”
      .withColumn("MSG", when(col("LAST_DAY_RATE").leq(rateThreshold) and col("MSG").notEqual("下单成功"), lit("其他")).otherwise(col("MSG")))
      //归类后重新聚合
      .groupBy("product_name", "msg", "sys_order_status_str")
      .agg(
        sum("last_day_order_cnt").as("last_day_order_cnt"),
        max("last_day_flow_order_cnt_all").as("last_day_flow_order_cnt_all"),
        sum("last_30_day_order_cnt").as("last_30_day_order_cnt"),
        max("last_30_day_flow_order_cnt_all").as("last_30_day_flow_order_cnt_all"))
      //转化为百分比
      .withColumn("LAST_DAY_RATE", rateFormula)
      .withColumn("LAST_30_DAY_RATE", when(col("last_30_day_flow_order_cnt_all").equalTo(0), lit(0)).otherwise((col("last_30_day_order_cnt") * 100 / col("last_30_day_flow_order_cnt_all")).cast("decimal(10,2)")))
      .withColumn("LAST_DAY_RATE", concat(col("LAST_DAY_RATE"), lit("%")))
      .withColumn("LAST_30_DAY_RATE", concat(col("LAST_30_DAY_RATE"), lit("%")))
      .select("PRODUCT_NAME", "MSG", "SYS_ORDER_STATUS_STR", "LAST_DAY_ORDER_CNT", "LAST_DAY_FLOW_ORDER_CNT_ALL", "LAST_DAY_RATE", "LAST_30_DAY_ORDER_CNT", "LAST_30_DAY_FLOW_ORDER_CNT_ALL", "LAST_30_DAY_RATE")
    result

  }

  def FlowOrderSummary(df: DataFrame): DataFrame = {
    //获取本月的订单总数
    val flowOrderCnt = df
      .groupBy("product_name")
      .agg(sum("order_cnt").as("flow_order_cnt_all"))
    //获取本月的成功订单数据
    val flowSucessAndFailData = df
      .withColumn("MSG", regexp_replace(col("MSG"), ",|\n", "，"))
      .withColumn("MSG", when(col("sys_order_status_str").equalTo("下单成功"), lit("下单成功")).otherwise(col("MSG")))
      .groupBy("sys_order_status_str", "MSG", "product_name")
      .agg(sum("order_cnt").as("order_cnt"))
      .join(flowOrderCnt, Seq("product_name"), "left")
      .select("product_name", "sys_order_status_str", "MSG", "order_cnt", "flow_order_cnt_all")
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

  /**
   * 根据paramEndTimeString获取月份
   */
  def getMonth(paramEndTimeString: String): String = {
    val month = paramEndTimeString.substring(0, 7).replace("-", "")
    month
  }
}
