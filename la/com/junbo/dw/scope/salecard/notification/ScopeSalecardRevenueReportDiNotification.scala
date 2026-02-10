package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.salecard.di.IncomeService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, SparkSession}

object ScopeSalecardRevenueReportDiNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金日报表全业务告警"
  //告警接口
  val url = "https://cms-admin.jetmobo.com/api/monitor/senMonitorData"
  //linux临时路径
  val localTmpPath = s"/tmp/chenzy-revenue/csv/"
  //hdfs文件路径
  val filePath = "/user/chenzy/notification/chenzy-revenue/"
  val getNotificationName = udf((OPERATOR_NAME: String, PRODUCT_NAME: String) => {
    var notificationName: String = ""
    if (OPERATOR_NAME == null || PRODUCT_NAME == null) {
      notificationName = ""
    } else if (OPERATOR_NAME == "能力中心" && PRODUCT_NAME.contains("移动")) {
      notificationName = "移动项目"
    } else if (OPERATOR_NAME == "能力中心" && PRODUCT_NAME.contains("联通")) {
      notificationName = "联通项目"
    } else if (OPERATOR_NAME == "能力中心" && PRODUCT_NAME.contains("电信")) {
      notificationName = "电信项目"
    } else if (OPERATOR_NAME == "MCN") {
      notificationName = "代播项目"
    } else if (OPERATOR_NAME == "骏伯-自播") {
      notificationName = "直播渠道"
    } else {
      notificationName = ""
    }
    notificationName
  })

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    //小卡数据：酬金营收日报表_20200205
    val xiaoka = new IncomeService().getDF().filter(filterPtDay)

    val summaryDF = summaryData(xiaoka)
    summaryDF.cache()
    //告警数据
    val notificationDataADF = notificationDataA(summaryDF: DataFrame)
    notificationDataADF.show()
    val notificationDataBDF = notificationDataB(summaryDF: DataFrame, notificationDataADF: DataFrame)
    notificationDataBDF.show()
    csmNotification(notificationDataADF, notificationDataBDF)
  }

  def csmNotification(data1: DataFrame, data2: DataFrame) = {
    for (i <- List("移动项目", "联通项目", "电信项目", "代播项目", "直播渠道")) {
      var monitorId1: String = ""
      var monitorId2: String = ""
      if (i == "移动项目") {
        monitorId1 = "202306121506001"
        monitorId2 = "202306121506002"
      } else if (i == "联通项目") {
        monitorId1 = "202306121506003"
        monitorId2 = "202306121506004"
      } else if (i == "电信项目") {
        monitorId1 = "202306121506005"
        monitorId2 = "202306121506006"
      } else if (i == "代播项目") {
        monitorId1 = "202306121506007"
        monitorId2 = "202306121506008"
      } else if (i == "直播渠道") {
        monitorId1 = "202306121506009"
        monitorId2 = "202306121506010"
      } else {
        monitorId1 = ""
        monitorId2 = ""
      }
      //告警1
      val notofication1 = data1.filter(col("NOTIFICATION_NAME").equalTo(i))
      notofication1.coalesce(1).write.option("header", true).mode("overwrite").csv(filePath + i + "/" + "A/")
      println(s"=======>项目类型为：${i},A告警")
      notofication1.show()
      val response1 = cmsNotification(url, filePath + i + "/" + "A/", localTmpPath + i + "/" + "A/", Map("monitorId" -> monitorId2))
      println(response1)
      //告警2
      val notofication2 = data2.filter(col("NOTIFICATION_NAME").equalTo(i))
      notofication2.coalesce(1).write.option("header", true).mode("overwrite").csv(filePath + i + "/" + "B/")
      println(s"=======>项目类型为：${i},B告警")
      notofication2.show()
      val response2 = cmsNotification(url, filePath + i + "/" + "B/", localTmpPath + i + "/" + "B/", Map("monitorId" -> monitorId1))
      println(response2)
    }

  }

  def summaryData(xiaoka: DataFrame): DataFrame = {

    xiaoka
      .filter(col("TWO_MARKET").equalTo(0) and col("IS_HIJECT").equalTo(0))
      .groupBy("ST_TM", "DATA_AFFILIATION_NAME", "OPERATOR_NAME", "PRODUCT_NAME")
      .agg(
        sum("DIY_EFFECTIVE_CNT").as("DIY_EFFECTIVE_CNT"),
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"),
        sum("PRED_ACTIVATE_INCOME").as("PRED_ACTIVATE_INCOME"),
        sum("ACTIVATE_INCOME").as("ACTIVATE_INCOME"),
        sum("ACTIVE_CNT").as("ACTIVE_CNT"),
        sum("REAL_COST").as("REAL_COST"),
        sum("TRACED_EFFECTIVE_CNT").as("TRACED_EFFECTIVE_CNT"),
        sum("CLICK_CNT").as("CLICK_CNT"),
        sum("SIGN_CNT").as("SIGN_CNT"),
        sum("DELIVERIES_CNT").as("DELIVERIES_CNT")
      )
      .withColumn("NOTIFICATION_NAME", getNotificationName(col("DATA_AFFILIATION_NAME"), col("OPERATOR_NAME")))
      .filter(col("NOTIFICATION_NAME").notEqual(""))
  }

  /**
   * 获取告警数据
   *
   * @param xiaoka    小卡数据
   * @param nicePhone 靓号数据
   * @return
   */
  def notificationDataA(xiaoka: DataFrame): DataFrame = {
    val win = Window.partitionBy("NOTIFICATION_NAME", "PRODUCT_NAME").orderBy(desc("DIY_EFFECTIVE_CNT"))
    val xiaoKaCleaned = xiaoka
      .groupBy("NOTIFICATION_NAME", "PRODUCT_NAME")
      .agg(
        sum("DIY_EFFECTIVE_CNT").as("DIY_EFFECTIVE_CNT"),
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"),
        sum("PRED_ACTIVATE_INCOME").as("PRED_ACTIVATE_INCOME"),
        sum("ACTIVATE_INCOME").as("ACTIVATE_INCOME"),
        sum("ACTIVE_CNT").as("ACTIVE_CNT"),
        sum("REAL_COST").as("REAL_COST"),
        sum("TRACED_EFFECTIVE_CNT").as("TRACED_EFFECTIVE_CNT"),
        sum("CLICK_CNT").as("CLICK_CNT"),
        sum("SIGN_CNT").as("SIGN_CNT"),
        sum("DELIVERIES_CNT").as("DELIVERIES_CNT")
      )
      //Top5产品
      .withColumn("rn", row_number().over(win))
      .filter(col("rn").leq(5))
      //订单成本
      .withColumn("ORDER_COST", (col("REAL_COST") / col("DIY_EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //下单成功率
      .withColumn("EFFECTIVE_CNT_RATE", (col("DIY_EFFECTIVE_CNT") / col("EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //激活率
      .withColumn("ACTIVE_CNT_RATE", (col("ACTIVE_CNT") / col("DIY_EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //预测激活率
      .withColumn("PRED_ACTIVE_CNT_RATE", (col("PRED_ACTIVE_CNT") / col("DIY_EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //预测激活成本
      .withColumn("PRED_ACTIVE_COST", (col("REAL_COST") / col("PRED_ACTIVE_CNT")).cast("decimal(10,2)"))
      //佣金单价
      .withColumn("PRED_ACTIVATE_PRICE", (col("PRED_ACTIVATE_INCOME") / col("PRED_ACTIVE_CNT")).cast("decimal(10,2)"))
      //毛利
      .withColumn("GROSS_PROFIT", (col("ACTIVATE_INCOME") - col("REAL_COST")).cast("decimal(10,2)"))
      //毛利率
      .withColumn("GROSS_PROFIT_RATE", (col("GROSS_PROFIT") / col("ACTIVATE_INCOME")).cast("decimal(10,2)"))
      //预估毛利
      .withColumn("PRE_GROSS_PROFIT", (col("PRED_ACTIVATE_INCOME") - col("REAL_COST")).cast("decimal(10,2)"))
      //预估毛利率
      .withColumn("PRE_GROSS_PROFIT_RATE", (col("PRE_GROSS_PROFIT") / col("PRED_ACTIVATE_INCOME")).cast("decimal(10,2)"))
      .withColumn("REAL_COST", col("REAL_COST").cast("decimal(10,2)"))
      .na.fill(0)
      .select("NOTIFICATION_NAME", "PRODUCT_NAME", "ORDER_COST", "DIY_EFFECTIVE_CNT", "EFFECTIVE_CNT_RATE", "ACTIVE_CNT_RATE", "PRED_ACTIVE_CNT", "PRED_ACTIVE_CNT_RATE",
        "PRED_ACTIVE_COST", "PRED_ACTIVATE_PRICE", "GROSS_PROFIT", "GROSS_PROFIT_RATE", "PRE_GROSS_PROFIT", "PRE_GROSS_PROFIT_RATE", "REAL_COST")
    xiaoKaCleaned
  }

  /**
   * 获取告警数据
   *
   * @param xiaoka    小卡数据
   * @param nicePhone 靓号数据
   * @return
   */
  def notificationDataB(xiaoka: DataFrame, notificationDataA: DataFrame): DataFrame = {
    //Top5产品
    val topProductDf = notificationDataA.select("NOTIFICATION_NAME", "PRODUCT_NAME").distinct()
    val xiaoKaCleaned = xiaoka
      .join(topProductDf, Seq("NOTIFICATION_NAME", "PRODUCT_NAME"))
      .groupBy("NOTIFICATION_NAME", "ST_TM")
      .agg(
        sum("DIY_EFFECTIVE_CNT").as("DIY_EFFECTIVE_CNT"),
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"),
        sum("PRED_ACTIVATE_INCOME").as("PRED_ACTIVATE_INCOME"),
        sum("ACTIVATE_INCOME").as("ACTIVATE_INCOME"),
        sum("ACTIVE_CNT").as("ACTIVE_CNT"),
        sum("REAL_COST").as("REAL_COST"),
        sum("TRACED_EFFECTIVE_CNT").as("TRACED_EFFECTIVE_CNT"),
        sum("CLICK_CNT").as("CLICK_CNT"),
        sum("SIGN_CNT").as("SIGN_CNT"),
        sum("DELIVERIES_CNT").as("DELIVERIES_CNT")
      )
      //订单成本
      .withColumn("ORDER_COST", (col("REAL_COST") / col("DIY_EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //下单成功率
      .withColumn("EFFECTIVE_CNT_RATE", (col("DIY_EFFECTIVE_CNT") / col("EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //激活率
      .withColumn("ACTIVE_CNT_RATE", (col("ACTIVE_CNT") / col("DIY_EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //预测激活率
      .withColumn("PRED_ACTIVE_CNT_RATE", (col("PRED_ACTIVE_CNT") / col("DIY_EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //预测激活成本
      .withColumn("PRED_ACTIVE_COST", (col("REAL_COST") / col("PRED_ACTIVE_CNT")).cast("decimal(10,2)"))

      //有效率
      .withColumn("EFFECTIVE_RATE", (col("EFFECTIVE_CNT") / col("CLICK_CNT")).cast("decimal(10,2)"))
      //发货率
      .withColumn("DELIVERIES_RATE", (col("DELIVERIES_CNT") / col("DIY_EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //签收率
      .withColumn("SIGN_RATE", (col("SIGN_CNT") / col("DELIVERIES_CNT")).cast("decimal(10,2)"))
      //激活数/下单成功数
      .withColumn("ACTIVE_RATE", (col("ACTIVE_CNT") / col("DIY_EFFECTIVE_CNT")).cast("decimal(10,2)"))
      //预测激活/下单成功
      .withColumn("PRE_ACTIVE_RATE", (col("PRED_ACTIVE_CNT") / col("DIY_EFFECTIVE_CNT")).cast("decimal(10,2)"))
      .na.fill(0)
      .select("NOTIFICATION_NAME", "ST_TM", "ORDER_COST", "EFFECTIVE_CNT", "TRACED_EFFECTIVE_CNT", "EFFECTIVE_RATE", "DIY_EFFECTIVE_CNT", "EFFECTIVE_CNT_RATE",
        "DELIVERIES_RATE", "SIGN_RATE", "ACTIVE_CNT", "PRED_ACTIVE_CNT", "ACTIVE_CNT_RATE", "ACTIVE_RATE", "PRED_ACTIVE_CNT_RATE", "PRE_ACTIVE_RATE", "PRED_ACTIVE_COST")
    xiaoKaCleaned
  }
}
