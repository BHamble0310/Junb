package com.junbo.dw.scope.salecard.notification.flow

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.util.basic.getProductTypeStr
import com.junbo.dw.service.salecard.di.ToFlowOrderService
import com.junbo.dw.service.salecard.monitor.PayInfoService
import com.junbo.dw.service.salecard.td.TdSalecardProductWideTableService
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, SparkSession}

object ScopeFlowMerchantComplaintsCntNotification extends AppBase {
  override val appName: String = "卡券客诉订单通报"

  //数据日期
  var today: String = _
  var sysTimeHour: Int = _

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    getDateTime() //更新数据时间
    //组合包订单表
    val flowData = new ToFlowOrderService().getDF().filter(filterPtDay)
    val orderSupple = new PayInfoService().getDF().filter(filterPtDay)
    //产品表
    val product = new TdSalecardProductWideTableService().getDF()
    //商户id映射表
    val tblPayConfig = spark.read.table("to_paymentdb_tblPayConfig").distinct()
    val flowMerchantComplaintsData = flowMerchantComplaintsDF(flowData: DataFrame, orderSupple: DataFrame, product: DataFrame, today: String)
    val complaintsNotificationData = complaintsNotificationDF(flowMerchantComplaintsData, sysTimeHour: Int)
    val result = merchantDim(complaintsNotificationData, tblPayConfig)
    kaquanNotification(result, flowData)
  }

  /**
   *
   * @param orderInfo
   * @param orderSupple
   * @param product
   * @return
   */
  def flowMerchantComplaintsDF(orderInfo: DataFrame, orderSupple: DataFrame, product: DataFrame, today: String): DataFrame = {
    val productClean = product
      .withColumn("PRODUCT_TYPE_STR", getProductTypeStr(col("PRODUCT_TYPE")))
      .filter(col("PRODUCT_TYPE_STR").isin("卡券"))
      .select("PRODUCT_CODE").distinct()
    val filterCCOrder = col("order_code").contains("CC")
    val filterToday = col("pt_day").equalTo(today)
    val orderSuppleClean = orderSupple.select("sys_order_id", "pay_account")
    orderInfo
      .withColumn("CREATE_TIME_HOUR", date_format(col("create_time"), "HH"))
      .withColumn("COMPLAINT_TIME_HOUR", date_format(col("COMPLAINT_TIME"), "HH"))
      .withColumn("COMPLAINT_TIME", date_format(col("COMPLAINT_TIME"), "yyyyMMdd"))
      .join(productClean, Seq("PRODUCT_CODE"))
      .join(orderSuppleClean, Seq("sys_order_id"), "left")
      .filter(col("PAY_ACCOUNT").isNotNull and col("PAY_ACCOUNT").notEqual(""))
      .na.fill("")
      .groupBy("CREATE_TIME_HOUR", "COMPLAINT_TIME_HOUR", "PAY_ACCOUNT")
      .agg(
        sum(when(filterToday and col("sys_order_status").isin(7, 20, 21), 1).otherwise(0)).as("order_cnt1"),
        sum(when(filterToday and (col("sys_order_status").isin(14) or col("complaint_status").equalTo(20) and !col("sys_order_status").isin(22)) and !filterCCOrder, 1).otherwise(0)).as("order_cnt2"),
        sum(when(filterToday and col("sys_order_status").isin(22) and !filterCCOrder, 1).otherwise(0)).as("order_cnt3"),
        sum(when(col("complaint_status").isin(30) and col("complaint_time").equalTo(today), 1).otherwise(0)).as("COMPLAINT_CNT")
      )
      .withColumn("ORDER_CNT", col("order_cnt1") + col("order_cnt2") + col("order_cnt3")) //卡券下单成功
      .drop("order_cnt1", "order_cnt2", "order_cnt3")

  }

  /**
   * 构建时段的告警数据
   *
   * @param df          统计数据
   * @param sysTimeHour 程序运行时间
   * @return
   */
  def complaintsNotificationDF(df: DataFrame, sysTimeHour: Int): DataFrame = {
    df.groupBy("PAY_ACCOUNT")
      .agg(
        sum(when(col("CREATE_TIME_HOUR").lt("08") and lit(sysTimeHour).geq(8), col("order_cnt")).otherwise(0)).as("ORDER_CNT_EIGHT"),
        sum(when(col("CREATE_TIME_HOUR").lt("10") and lit(sysTimeHour).geq(10), col("order_cnt")).otherwise(0)).as("ORDER_CNT_TEN"),
        sum(when(col("CREATE_TIME_HOUR").lt("12") and lit(sysTimeHour).geq(12), col("order_cnt")).otherwise(0)).as("ORDER_CNT_TWELVE"),
        sum(when(col("CREATE_TIME_HOUR").lt("14") and lit(sysTimeHour).geq(14), col("order_cnt")).otherwise(0)).as("ORDER_CNT_FOURTEEN"),
        sum(when(col("CREATE_TIME_HOUR").lt("16") and lit(sysTimeHour).geq(16), col("order_cnt")).otherwise(0)).as("ORDER_CNT_SIXTEEN"),
        sum(when(col("CREATE_TIME_HOUR").lt("18") and lit(sysTimeHour).geq(18), col("order_cnt")).otherwise(0)).as("ORDER_CNT_EIGHTEEN"),
        sum(when(col("CREATE_TIME_HOUR").lt("20") and lit(sysTimeHour).geq(20), col("order_cnt")).otherwise(0)).as("ORDER_CNT_TWENTY"),
        sum(when(col("CREATE_TIME_HOUR").lt("22") and lit(sysTimeHour).geq(22), col("order_cnt")).otherwise(0)).as("ORDER_CNT_TWENTY_TWO"),
        sum(when(col("CREATE_TIME_HOUR").lt("24") and lit(sysTimeHour).geq(24), col("order_cnt")).otherwise(0)).as("ORDER_CNT_TWENTY_FOUR"),

        sum(when(col("COMPLAINT_TIME_HOUR").lt("08") and lit(sysTimeHour).geq(8), col("COMPLAINT_CNT")).otherwise(0)).as("COMPLAINTS_CNT_EIGHT"),
        sum(when(col("COMPLAINT_TIME_HOUR").lt("10") and lit(sysTimeHour).geq(10), col("COMPLAINT_CNT")).otherwise(0)).as("COMPLAINTS_CNT_TEN"),
        sum(when(col("COMPLAINT_TIME_HOUR").lt("12") and lit(sysTimeHour).geq(12), col("COMPLAINT_CNT")).otherwise(0)).as("COMPLAINTS_CNT_TWELVE"),
        sum(when(col("COMPLAINT_TIME_HOUR").lt("14") and lit(sysTimeHour).geq(14), col("COMPLAINT_CNT")).otherwise(0)).as("COMPLAINTS_CNT_FOURTEEN"),
        sum(when(col("COMPLAINT_TIME_HOUR").lt("16") and lit(sysTimeHour).geq(16), col("COMPLAINT_CNT")).otherwise(0)).as("COMPLAINTS_CNT_SIXTEEN"),
        sum(when(col("COMPLAINT_TIME_HOUR").lt("18") and lit(sysTimeHour).geq(18), col("COMPLAINT_CNT")).otherwise(0)).as("COMPLAINTS_CNT_EIGHTEEN"),
        sum(when(col("COMPLAINT_TIME_HOUR").lt("20") and lit(sysTimeHour).geq(20), col("COMPLAINT_CNT")).otherwise(0)).as("COMPLAINTS_CNT_TWENTY"),
        sum(when(col("COMPLAINT_TIME_HOUR").lt("22") and lit(sysTimeHour).geq(22), col("COMPLAINT_CNT")).otherwise(0)).as("COMPLAINTS_CNT_TWENTY_TWO"),
        sum(when(col("COMPLAINT_TIME_HOUR").lt("24") and lit(sysTimeHour).geq(24), col("COMPLAINT_CNT")).otherwise(0)).as("COMPLAINTS_CNT_TWENTY_FOUR")
      )
      .withColumn("COMPLAINTS_RATE_EIGHT", when(col("COMPLAINTS_CNT_EIGHT").equalTo(0), lit("0%")).otherwise(concat((col("COMPLAINTS_CNT_EIGHT") * 100 / col("ORDER_CNT_EIGHT")).cast("decimal(10,2)"), lit("%"))))
      .withColumn("COMPLAINTS_RATE_TEN", when(col("COMPLAINTS_CNT_TEN").equalTo(0), lit("0%")).otherwise(concat((col("COMPLAINTS_CNT_EIGHT") * 100 / col("ORDER_CNT_TEN")).cast("decimal(10,2)"), lit("%"))))
      .withColumn("COMPLAINTS_RATE_TWELVE", when(col("COMPLAINTS_CNT_TWELVE").equalTo(0), lit("0%")).otherwise(concat((col("COMPLAINTS_CNT_EIGHT") * 100 / col("ORDER_CNT_TWELVE")).cast("decimal(10,2)"), lit("%"))))
      .withColumn("COMPLAINTS_RATE__FOURTEEN", when(col("COMPLAINTS_CNT_FOURTEEN").equalTo(0), lit("0%")).otherwise(concat((col("COMPLAINTS_CNT_EIGHT") * 100 / col("ORDER_CNT_FOURTEEN")).cast("decimal(10,2)"), lit("%"))))
      .withColumn("COMPLAINTS_RATE_SIXTEEN", when(col("COMPLAINTS_CNT_SIXTEEN").equalTo(0), lit("0%")).otherwise(concat((col("COMPLAINTS_CNT_EIGHT") * 100 / col("ORDER_CNT_SIXTEEN")).cast("decimal(10,2)"), lit("%"))))
      .withColumn("COMPLAINTS_RATE_EIGHTEEN", when(col("COMPLAINTS_CNT_EIGHTEEN").equalTo(0), lit("0%")).otherwise(concat((col("COMPLAINTS_CNT_EIGHT") * 100 / col("ORDER_CNT_EIGHTEEN")).cast("decimal(10,2)"), lit("%"))))
      .withColumn("COMPLAINTS_RATE_TWENTY", when(col("COMPLAINTS_CNT_TWENTY").equalTo(0), lit("0%")).otherwise(concat((col("COMPLAINTS_CNT_EIGHT") * 100 / col("ORDER_CNT_TWENTY")).cast("decimal(10,2)"), lit("%"))))
      .withColumn("COMPLAINTS_RATE_TWENTY_TWO", when(col("COMPLAINTS_CNT_TWENTY_TWO").equalTo(0), lit("0%")).otherwise(concat((col("COMPLAINTS_CNT_EIGHT") * 100 / col("ORDER_CNT_TWENTY_TWO")).cast("decimal(10,2)"), lit("%"))))
      .withColumn("COMPLAINTS_RATE_TWENTY_FOUR", when(col("COMPLAINTS_CNT_TWENTY_FOUR").equalTo(0), lit("0%")).otherwise(concat((col("COMPLAINTS_CNT_EIGHT") * 100 / col("ORDER_CNT_TWENTY_FOUR")).cast("decimal(10,2)"), lit("%"))))
      .filter(col("ORDER_CNT_EIGHT").notEqual(0) or col("COMPLAINTS_RATE_TEN").notEqual(0) or col("COMPLAINTS_RATE_TWELVE").notEqual(0)
        or col("COMPLAINTS_RATE__FOURTEEN").notEqual(0) or col("COMPLAINTS_RATE_SIXTEEN").notEqual(0) or col("COMPLAINTS_RATE_EIGHTEEN").notEqual(0)
        or col("COMPLAINTS_RATE_TWENTY").notEqual(0) or col("COMPLAINTS_RATE_TWENTY_TWO").notEqual(0) or col("COMPLAINTS_RATE_TWENTY_FOUR").notEqual(0))
  }

  def merchantDim(df: DataFrame, tblPayConfig: DataFrame): DataFrame = {
    val tblPayConfigClean = tblPayConfig
      .select("payaccount", "payname","PayType")
      .withColumnRenamed("payaccount", "pay_account")
      .withColumnRenamed("payname", "MERCHANT")
    df.join(tblPayConfigClean, Seq("pay_account"), "left")
      .filter(col("PayType").notEqual("ZFB"))
  }


  def getDateTime() = {
    val sysTime = DateTimeUtil.getDateStr("yyyyMMddHHmm", 0)
    sysTimeHour = DateTimeUtil.getDateStr("HH", 0).toInt

    if (sysTime.substring(8, 12) < "0300") {
      this.today = DateTimeUtil.getDateStr("yyyyMMdd", -1)
      sysTimeHour = 24
    } else {
      this.today = DateTimeUtil.getDateStr("yyyyMMdd")
    }
    println("sysTime", sysTime)
    println("today", today)
    println("sysTimeHour", sysTimeHour)
  }

  /**
   * 通报
   *
   * @param data
   */
  def kaquanNotification(data: DataFrame, flowData: DataFrame) = {
    val order = flowData
      .withColumn("create_time", date_format(col("create_time"), "yyyy-MM-dd HH:mm:ss"))
    val SYSTEM_TIME = order.agg(max("create_time")).collect()(0).get(0).toString
    val filePath = "/user/chenzy/salecard_notification/kaquan/"
    val localTmpPath = "/local/tmp/chenzy/salecard_notification/kaquan/"

    val textBodyMap = Map("monitorId" -> "202311301514001")
    data
      .withColumn("SYSTEM_TIME", lit(SYSTEM_TIME))
      .coalesce(1).write.option("header", true).mode("overwrite").csv(filePath)
    val response = cmsNotification(notifyUrl, filePath, localTmpPath, textBodyMap)
    println(response)
  }
}

