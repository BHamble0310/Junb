package com.junbo.dw.scope.salecard.notification.salecacrd

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.DecimalType
import org.apache.spark.sql.{DataFrame, SparkSession}

object ScopeMappingWordHitNotification extends AppBase {
  override val appName: String = "小卡组合包映射语命中率通报"

  val topOperator = 15
  val topProduct = 10
  var startTime: String = _
  var endTime: String = _

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    getTime()
    val xiaoka = spark.read.table("to_salecard_remark_record")
      .filter(filterPtDay).filter(col("create_time").between(startTime, endTime))
    val flow = spark.read.table("to_flow_marketing_remark_record")
      .filter(filterPtDay).filter(col("create_time").between(startTime, endTime))
    val df = mergetData(xiaoka: DataFrame, flow: DataFrame)
      .cache()
    val productHitReteDf = productHitRete(df: DataFrame)
    val remarkHiRateDf = remarkHiRate(df: DataFrame)
    notification(productHitReteDf, remarkHiRateDf)
  }

  def notification(productHitReteDf: DataFrame, remarkHiRateDf: DataFrame) = {
    val product = productHitReteDf
      .withColumnRenamed("operator_name", "运营商")
      .withColumnRenamed("product_name", "产品")
      .withColumnRenamed("NOT_HIT_ORDER_CNT", "未命中数")
      .withColumn("未命中占比", ((col("未命中数") / col("OPERATOR_ALL_ORDER_CNT")) * 100).cast(DecimalType(8, 2)))
      .select("运营商", "产品", "未命中数", "未命中占比")
    val remark = remarkHiRateDf
      .withColumnRenamed("operator_name", "运营商")
      .withColumnRenamed("remark", "备注")
      .withColumnRenamed("NOT_HIT_ORDER_CNT", "未命中数")
      .withColumn("未命中占比", concat(((col("未命中数") / col("OPERATOR_ALL_ORDER_CNT")) * 100).cast(DecimalType(8, 2)), lit("%")))
      .select("运营商", "备注", "未命中数", "未命中占比", "remark_rn", "operator_rn")

    val filePath = "/user/chenzy/mapp_word_hit_notification/"
    val localTmpPath = "/local/tmp/chenzy/mapp_word_hit_notification/"

    //======================小卡产品告警======================================
    val xkProductPath = "xiaoka/product/"
    product.filter(col("type").equalTo("小卡"))
      .coalesce(1)
      .orderBy(desc("未命中占比"))
      .withColumn("序号", monotonically_increasing_id() + 1)
      .withColumn("未命中占比", concat(col("未命中占比"), lit("%")))
      .select("序号", "运营商", "产品", "未命中数", "未命中占比")
      .write.option("header", true).mode("overwrite").csv(filePath + xkProductPath)
    val alarmResult1 = cmsNotification(notifyUrl, filePath + xkProductPath, localTmpPath + xkProductPath, Map("monitorId" -> "202401051450002"))
    println("小卡产品告警结果", alarmResult1)
    Thread.sleep(3000)
    //======================小卡备注告警======================================
    val xkRemarkPath = "xiaoka/remark/"
    remark.filter(col("type").equalTo("小卡"))
      .coalesce(1)
      .orderBy("operator_rn", "remark_rn")
      .withColumn("序号", monotonically_increasing_id() + 1)
      .select("序号", "运营商", "备注", "未命中数", "未命中占比", "operator_rn", "remark_rn")
      .write.option("header", true).mode("overwrite").csv(filePath + xkRemarkPath)
    val alarmResult2 = cmsNotification(notifyUrl, filePath + xkRemarkPath, localTmpPath + xkRemarkPath, Map("monitorId" -> "202401051450001"))
    println("小卡备注告警结果", alarmResult2)
    Thread.sleep(3000)

    //======================组合包产品告警======================================
    val zhProductPath = "zhuhebao/product/"
    product.filter(col("type").equalTo("组合包"))
      .coalesce(1)
      .orderBy(desc("未命中占比"))
      .withColumn("序号", monotonically_increasing_id() + 1)
      .withColumn("未命中占比", concat(col("未命中占比"), lit("%")))
      .select("序号", "运营商", "产品", "未命中数", "未命中占比")
      .write.option("header", true).mode("overwrite").csv(filePath + zhProductPath)
    val alarmResult3 = cmsNotification(notifyUrl, filePath + zhProductPath, localTmpPath + zhProductPath, Map("monitorId" -> "202401051450004"))
    println("组合包产品告警结果", alarmResult3)
    Thread.sleep(3000)
    //======================组合包备注告警======================================
    val zhRemarkPath = "zhuhebao/remark/"
    remark.filter(col("type").equalTo("组合包"))
      .coalesce(1)
      .orderBy("operator_rn", "remark_rn")
      .withColumn("序号", monotonically_increasing_id() + 1)
      .select("序号", "运营商", "备注", "未命中数", "未命中占比")
      .write.option("header", true).mode("overwrite").csv(filePath + zhRemarkPath)
    val alarmResult4 = cmsNotification(notifyUrl, filePath + zhRemarkPath, localTmpPath + zhRemarkPath, Map("monitorId" -> "202401051450003"))
    println("组合包备注告警结果", alarmResult4)
    Thread.sleep(3000)

  }

  def mergetData(xiaoka: DataFrame, flow: DataFrame): DataFrame = {
    val xiaokaClean = xiaoka
      .withColumn("ST_TM", date_format(col("create_time"), "yyyy-MM-dd"))
      .withColumn("type", lit("小卡"))
      .select("ST_TM", "operator_name", "product_name", "remark", "strategy_type", "sys_order_id", "type")

    val flowClean = flow
      .withColumn("ST_TM", date_format(col("create_time"), "yyyy-MM-dd"))
      .withColumn("type", lit("组合包"))
      .select("ST_TM", "operator_name", "product_name", "remark", "strategy_type", "sys_order_id", "type")

    val df = xiaokaClean.unionByName(flowClean)
      .withColumn("remark", regexp_replace(col("remark"), ",|\n", "。"))
      .groupBy("operator_name", "product_name", "remark", "type")
      .agg(
        count("ST_TM").as("ALL_ORDER_CNT"),
        count(when(col("strategy_type").equalTo("0"), col("ST_TM")).otherwise(null)).as("NOT_HIT_ORDER_CNT"))
      .cache()
    val operatorWin = Window.partitionBy("type").orderBy(desc("NOT_HIT_ORDER_CNT"))
    val topOperatorDf = df.groupBy("operator_name", "type")
      .agg(
        sum("NOT_HIT_ORDER_CNT").as("NOT_HIT_ORDER_CNT"),
        sum("ALL_ORDER_CNT").as("OPERATOR_ALL_ORDER_CNT")
      )
      .withColumn("operator_rn", row_number().over(operatorWin))
      .filter(col("operator_rn").leq(topProduct))
      .select("operator_name", "type", "OPERATOR_ALL_ORDER_CNT", "operator_rn")
    df.join(topOperatorDf, Seq("operator_name", "type"))
  }

  def productHitRete(df: DataFrame): DataFrame = {
    val productWin = Window.partitionBy("operator_name", "type").orderBy(desc("NOT_HIT_ORDER_CNT"))
    df.groupBy("operator_name", "product_name", "type")
      .agg(
        sum("ALL_ORDER_CNT").as("ALL_ORDER_CNT"),
        sum("NOT_HIT_ORDER_CNT").as("NOT_HIT_ORDER_CNT"),
        avg("OPERATOR_ALL_ORDER_CNT").as("OPERATOR_ALL_ORDER_CNT")
      )
      .withColumn("rn", row_number().over(productWin))
      .filter(col("rn").leq(topProduct))
  }

  def remarkHiRate(df: DataFrame): DataFrame = {
    val productWin = Window.partitionBy("operator_name", "type").orderBy(desc("NOT_HIT_ORDER_CNT"))
    df.groupBy("operator_name", "remark", "type", "operator_rn")
      .agg(
        sum("ALL_ORDER_CNT").as("ALL_ORDER_CNT"),
        sum("NOT_HIT_ORDER_CNT").as("NOT_HIT_ORDER_CNT"),
        avg("OPERATOR_ALL_ORDER_CNT").as("OPERATOR_ALL_ORDER_CNT")
      )
      .withColumn("remark_rn", row_number().over(productWin))
      .filter(col("remark_rn").leq(topProduct))
  }

  def getTime() = {
    val hour = DateTimeUtil.getDateStr("HH", 0).toInt
    if (hour < 19) {
      startTime = paramStartTimeString + " 19:00:00"
      endTime = paramEndTimeString + " 09:00:00"
    } else {
      startTime = paramEndTimeString + " 09:00:00"
      endTime = paramEndTimeString + " 19:00:00"
    }
    println(s"startTime${startTime},endTime${endTime}")
  }
}
