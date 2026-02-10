package com.junbo.dw.scope.salecard.notification.salecacrd

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.util.basic.{cardActiveStatusList, cardOrderStatusList}
import com.junbo.dw.service.salecard.SaleCardOrderFactService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.DecimalType
import org.apache.spark.sql.{DataFrame, SparkSession}

object ScopeSalecardProductOrderNotification extends AppBase{
  override val appName: String = "小卡产品订单数通报"

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val account: DataFrame = spark.read.table("TM_PUB_MEDIA_ACCOUNT_NF")
      .select("ACCOUNT_ID", "DATA_AFFILIATION_NAME").distinct()


    val order = new SaleCardOrderFactService().getDF().filter(filterPtDay)

    val t0 = DateTimeUtil.getDateStr("yyyy-MM-dd")
    val t7 = DateTimeUtil.getDateStr("yyyy-MM-dd", -7)
    val thisMonth = DateTimeUtil.getDateStr("yyyy-MM")

    val result: DataFrame = handleOrder(order, account, t0, t7,thisMonth)

    // 告警群：号卡销量通报群
    resultNotification(result,"salecard","salecardProductOrder","202311081600002")

  }

  /**
   * 订单处理
   * @param order
   * @param account
   * @param t0
   * @param t7
   * @return
   */
  def handleOrder(order:DataFrame,account:DataFrame,t0:String,t7:String,thisMonth:String):DataFrame={
    val win1 = Window.orderBy(desc("create_time"))
    val win2 = Window.partitionBy("product_name").orderBy(asc("ST_TM"))
    val win3 = Window.partitionBy("product_name").orderBy(desc("ST_TM"))

    val  successOrder =   col("sys_order_status").isin(cardOrderStatusList: _*)  // 下单成功
    val  activeOrder =   col("sys_order_status").isin(cardActiveStatusList: _*)  // 激活
    val filterDataAff = col("DATA_AFFILIATION_NAME").isin("电商收量", "私域-召回")
    val filterDianShang = col("DATA_AFFILIATION_NAME").isin("电商收量")
    val filterRecall = col("DATA_AFFILIATION_NAME").isin( "私域-召回")

    val filterTT = List("头条", "星图", "巨量千川").map(col("media_name").contains(_)).reduce(_ or _)
    val filterGDT = col("media_name").contains("广点通")
    val filterKS = col("media_name").contains("快手")
    val filterOther = List("头条", "星图", "巨量千川","广点通","快手").map(col("media_name").contains(_)).reduce(_ or _)

    val filterHour = col("create_hour").leq(col("new_create_hour"))
    val filterMonth = col("month").isin(thisMonth)

      val filterActiveTime = col("activate_time").geq(t7)


    val orderStat: DataFrame = order
      .join(account, Seq("ACCOUNT_ID"), "left")
      .filter(col("PRODUCT_TYPE").equalTo(1)) // 号卡

      .withColumn("create_hour", date_format(col("create_time"), "HH:mm:ss"))
      .withColumn("new_create_time", first(col("create_time")).over(win1))
      .withColumn("new_create_hour", date_format(col("new_create_time"), "HH:mm:ss"))
      .withColumn("date_time", date_format(col("new_create_time"), "yyyy-MM-dd HH:mm"))
      .withColumn("ST_TM", date_format(col("create_time"), "yyyy-MM-dd"))

      .withColumn("activate_time", date_format(col("activate_time"), "yyyy-MM-dd"))

      .withColumn("month", date_format(col("create_time"), "yyyy-MM"))
      .withColumn("new_product_name",regexp_extract(col("product_name"),"^(.*?)\\s*[\\(（]",1))
      .withColumn("product_name",when(col("new_product_name").isNull or col("new_product_name").equalTo(""),col("product_name")).otherwise(col("new_product_name")))

      .groupBy("ST_TM", "product_name", "date_time")
      .agg(
        sum(when(filterTT and !filterDataAff and successOrder and filterHour, 1).otherwise(0)).as("toutiao"),
        sum(when(filterGDT and !filterDataAff and successOrder and filterHour, 1).otherwise(0)).as("guangdiantong"),
        sum(when(filterKS and !filterDataAff and successOrder and filterHour, 1).otherwise(0)).as("kuaishou"),
        sum(when(!filterOther and !filterDataAff and successOrder and filterHour, 1).otherwise(0)).as("other"),
        sum(when(filterRecall and successOrder and filterHour, 1).otherwise(0)).as("recall"),
        sum(when(filterDianShang and successOrder and filterHour, 1).otherwise(0)).as("shouliang"),

        sum(when(filterHour and successOrder, 1).otherwise(0)).as("day_order_cnt"),

        sum(when(successOrder and filterMonth, 1).otherwise(0)).as("this_month_day_order_cnt"),
        sum(when(activeOrder and filterMonth, 1).otherwise(0)).as("this_month_day_activated_cnt"),
        sum(when(successOrder , 1).otherwise(0)).as("one_day_order_cnt"),

        sum(when(activeOrder and filterActiveTime, 1).otherwise(0)).as("one_day_activated_cnt")
      )


    val allOrderStat: DataFrame = orderStat
      .groupBy("ST_TM", "date_time")
      .agg(
        sum("toutiao").as("toutiao"),
        sum("guangdiantong").as("guangdiantong"),
        sum("kuaishou").as("kuaishou"),
        sum("other").as("other"),
        sum("recall").as("recall"),
        sum("shouliang").as("shouliang"),
        sum("day_order_cnt").as("day_order_cnt"),
        sum("this_month_day_order_cnt").as("this_month_day_order_cnt"),
        sum("this_month_day_activated_cnt").as("this_month_day_activated_cnt"),
        sum("one_day_order_cnt").as("one_day_order_cnt"),
        sum("one_day_activated_cnt").as("one_day_activated_cnt")
      )
      .withColumn("product_name",lit("合计"))
      .unionByName(orderStat)
      .withColumn("last_day_order_cnt", lag(col("day_order_cnt"), 1, 0).over(win2))
      .withColumn("order_diff", coalesce(col("day_order_cnt") - col("last_day_order_cnt"), lit(0)))
      .withColumn("order_diff_rate", concat(((col("order_diff") / col("last_day_order_cnt")) * 100).cast(DecimalType(8, 2)), lit("%")))
      .withColumn("month_order_cnt", sum("this_month_day_order_cnt").over(win2))
      .withColumn("month_activated_cnt", sum("this_month_day_activated_cnt").over(win2))


    val t7_data: DataFrame = allOrderStat
      .filter(col("ST_TM").equalTo(t7))
      .withColumn("t7_activated_rate", concat(((col("one_day_activated_cnt") / col("one_day_order_cnt")) * 100).cast(DecimalType(8, 2)), lit("%")))
      .select("product_name", "t7_activated_rate")

    allOrderStat.filter(col("ST_TM").equalTo(t0))
      .join(t7_data,Seq("product_name"),"left")
      .na.fill(Map("order_diff_rate" -> "0.00%","t7_activated_rate"->"0.00%"))
      .filter(col("product_name").isNotNull and !col("product_name").equalTo(""))
      .filter(col("day_order_cnt")+col("last_day_order_cnt") > 0)
      .orderBy(desc("day_order_cnt"))
      .select("product_name","toutiao", "guangdiantong", "kuaishou", "other", "recall", "shouliang","day_order_cnt", "order_diff_rate", "month_order_cnt", "t7_activated_rate", "month_activated_cnt", "date_time")

  }
}
