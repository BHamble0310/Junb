package com.junbo.dw.scope.salecard.notification.salecacrd

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.salecard.di.SalecardOrderTopicService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.DecimalType
import org.apache.spark.sql.{DataFrame, SparkSession}

object ScopeSalecardDeliveryVolumeProductOrderNotification extends AppBase {
  override val appName: String = "小卡收量产品订单数通报"
  val renameMap = Map("product_name" -> "产品名称", "baiju_commerce" -> "白驹电商", "yima_commerce" -> "一码电商", "qiukui_commerce" -> "秋葵电商", "kawei_commerce" -> "卡威电商",
    "zhonwei_commerce" -> "中威电商", "other" -> "其他", "today_order" -> "当日总订单", "day_rate" -> "日同比", "month_order" -> "月累计订单",
    "T_seven_active_rate" -> "T7激活率", "month_active_cnt" -> "月激活量", "date_time" -> "数据更新时间")

  private val TIME_FORMAT = "yyyy-MM-dd"

  /**
   * 昨日总订单数的指标名称常量
   */
  val YESTERDAY_TOTAL_ORDERS: String = "昨日总订单数"

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    val order = new SalecardOrderTopicService().getDF().filter(filterPtDay and col("PRODUCT_TYPE_STR").equalTo("号卡"))

    val t0 = DateTimeUtil.getDateStr(TIME_FORMAT, -1)
    val t7 = DateTimeUtil.getDateStr(TIME_FORMAT, -8)
    val thisMonth = DateTimeUtil.getMonthString(t0, 0, "yyyy-MM")

    val result: DataFrame = handleOrder(order, t0, t7, thisMonth)
    result.cache()
    result.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/chenzy/matomo/20240328/")

    val notificationDF = fieldNameMap(result, renameMap)
    // 告警群：号卡销量通报群
    resultNotification(notificationDF, "salecard", "SalecardDeliveryVolumeProductOrder", "202403291600001")

  }

  /**
   * 订单处理
   *
   * @param order
   * @param account
   * @param t0
   * @param t7
   * @return
   */
  def handleOrder(order: DataFrame, t0: String, t7: String, thisMonth: String): DataFrame = {
    val win1 = Window.orderBy(desc("create_time"))
    val win2 = Window.partitionBy("product_name").orderBy(asc("ST_TM"))

    val filterMonth = col("month").isin(thisMonth)

    val filterActiveTime = col("activate_time").geq(t7)

    val orderStat: DataFrame = order
      .withColumn("new_create_time", first(col("create_time")).over(win1))
      .withColumn("date_time", date_format(col("new_create_time"), "yyyy-MM-dd HH:mm"))
      .withColumn("ST_TM", date_format(col("create_time"), TIME_FORMAT))
      .filter(col("ST_TM").between(paramStartTimeString, t0))
      .filter(col("DATA_AFFILIATION_NAME").isin("电商收量"))
      .withColumn("activate_time", date_format(col("activate_time"), TIME_FORMAT))
      .withColumn("month", date_format(col("create_time"), "yyyy-MM"))
      .withColumn("new_product_name", regexp_extract(col("product_name"), "^(.*?)\\s*[\\(（]", 1))
      .withColumn("product_name", when(col("new_product_name").isNull or col("new_product_name").equalTo(""), col("product_name")).otherwise(col("new_product_name")))
      .filter(col("product_name").isNotNull and !col("product_name").equalTo(""))
      .withColumn("media_name", when(col("media_name").isin("白驹电商", "一码电商", "秋葵电商", "卡威电商", "中威电商"), col("media_name")).otherwise("其他"))
      .groupBy("ST_TM", "product_name", "date_time")
      .agg(
        sum(when(col("media_name").isin("白驹电商"), col("is_order_success")).otherwise(0)).as("baiju_commerce"),
        sum(when(col("media_name").isin("一码电商"), col("is_order_success")).otherwise(0)).as("yima_commerce"),
        sum(when(col("media_name").isin("秋葵电商"), col("is_order_success")).otherwise(0)).as("qiukui_commerce"),
        sum(when(col("media_name").isin("卡威电商"), col("is_order_success")).otherwise(0)).as("kawei_commerce"),
        sum(when(col("media_name").isin("中威电商"), col("is_order_success")).otherwise(0)).as("zhonwei_commerce"),
        sum(when(col("media_name").isin("其他"), col("is_order_success")).otherwise(0)).as("other"),
        sum("is_order_success").as("today_order"),
        sum(when(filterMonth, col("is_order_success")).otherwise(0)).as("month_order"),
        sum(when(filterMonth, col("is_active")).otherwise(0)).as("month_active_cnt"),
        sum(when(filterActiveTime, col("is_active")).otherwise(0)).as("T_seven_active"),
      )


    val allOrderStat: DataFrame = orderStat
      .groupBy("ST_TM", "date_time")
      .agg(
        sum("baiju_commerce").as("baiju_commerce"),
        sum("yima_commerce").as("yima_commerce"),
        sum("qiukui_commerce").as("qiukui_commerce"),
        sum("kawei_commerce").as("kawei_commerce"),
        sum("zhonwei_commerce").as("zhonwei_commerce"),
        sum("other").as("other"),
        sum("today_order").as("today_order"),
        sum("month_order").as("month_order"),
        sum("month_active_cnt").as("month_active_cnt"),
        sum("T_seven_active").as("T_seven_active"),
      )
      .withColumn("product_name", lit("合计"))
      .unionByName(orderStat)
      .withColumn(YESTERDAY_TOTAL_ORDERS, lag(col("today_order"), 1, 0).over(win2))
      .withColumn("订单差异", coalesce(col("today_order") - col(YESTERDAY_TOTAL_ORDERS), lit(0)))
      .withColumn("day_rate", concat(((col("订单差异") / col(YESTERDAY_TOTAL_ORDERS)) * 100).cast(DecimalType(8, 2)), lit("%")))
      .withColumn("month_order", sum("month_order").over(win2))
      .withColumn("month_active_cnt", sum("month_active_cnt").over(win2))


    val t7Data: DataFrame = allOrderStat
      .filter(col("ST_TM").equalTo(t7))
      .withColumn("T_seven_active_rate", concat(((col("T_seven_active") / col("today_order")) * 100).cast(DecimalType(8, 2)), lit("%")))
      .select("product_name", "T_seven_active_rate")

    allOrderStat.filter(col("ST_TM").equalTo(t0))
      .join(t7Data, Seq("product_name"), "left")
      .na.fill(Map("day_rate" -> "0.00%", "T_seven_active_rate" -> "0.00%"))
      .filter(col("today_order") + col(YESTERDAY_TOTAL_ORDERS) > 0)
      .orderBy(desc("today_order"))
      .select("product_name", "baiju_commerce", "yima_commerce", "qiukui_commerce", "kawei_commerce", "zhonwei_commerce", "other", "today_order", "day_rate", "month_order", "T_seven_active_rate", "month_active_cnt", "date_time")
  }

}
