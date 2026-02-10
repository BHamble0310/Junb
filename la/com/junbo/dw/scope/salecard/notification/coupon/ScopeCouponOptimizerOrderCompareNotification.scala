package com.junbo.dw.scope.salecard.notification.coupon

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.salecard.di.ToFlowOrderService
import com.junbo.dw.service.salecard.td.TdChannelInfoWideTableService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.DecimalType
import org.apache.spark.sql.{DataFrame, SparkSession}

object ScopeCouponOptimizerOrderCompareNotification extends AppBase {
  override val appName: String = "卡券优化师单量通报"

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val order = new ToFlowOrderService().getDF().filter(filterPtDay)
    val channelInfo = new TdChannelInfoWideTableService().getDF()

    val productMap = Map(("骏爵-19.9惠生活省钱包（微信站内）", "flow_junjue"), ("名锦-优享会员19元（微信）", "flow_mingjing"))


    productMap.foreach((product: (String, String)) => {
      val productName = product._1
      val productPath = product._2
      val result = handleOrder(order, productName, channelInfo, paramEndTimeString)
      // 告警群：卡券优化师单量通报群
      notificationAction(result, "flow", productPath, "202311081600001", productName)
    })

  }

  /**
   * 订单处理
   *
   * @param order
   * @param product
   * @param channelInfo
   * @return
   */
  def handleOrder(order: DataFrame, product: String, channelInfo: DataFrame, filterTime: String): DataFrame = {
    val win1 = Window.orderBy(desc("CREATE_TIME"))
    val win2 = Window.partitionBy("OLD_OPTIMIZER").orderBy(col("ST_TM"))


    val filterCCOrder = (when(col("order_code").equalTo("") or col("order_code").isNull, lit("")).otherwise(col("order_code"))).contains("CC")


    order
      .filter(col("product_name").isin(product))
      //      .withColumn("ogpid", regexp_extract(col("url"), "[&|#|$|\\?]ogpid=(.+?)(&|#|$|\\?,/)", 1))
      .withColumn("ogpid", com.junbo.dw.scope.salecard.util.basic.regex_og_pid(col("URL")))

      .join(channelInfo.withColumnRenamed("channel", "ogpid")
        .withColumnRenamed("optimizer", "old_optimizer")
        .select("ogpid", "old_optimizer"), Seq("ogpid"), "left")
      .withColumn("create_hour", date_format(col("create_time"), "HH:mm:ss"))
      .withColumn("new_create_time", first(col("create_time")).over(win1))
      .withColumn("new_create_hour", date_format(col("new_create_time"), "HH:mm:ss"))
      .withColumn("new_create_time", date_format(col("new_create_time"), "yyyy-MM-dd HH:mm"))

      .withColumn("ST_TM", date_format(col("CREATE_TIME"), "yyyy-MM-dd"))

      .filter(col("create_hour").leq(col("new_create_hour"))) // 过滤同时段订单
      .groupBy("ST_TM", "old_optimizer", "new_create_time")
      .agg(
        sum(when(col("sys_order_status").isin(7, 20, 21), 1).otherwise(0)).as("order_cnt1"),
        sum(when(
          (col("sys_order_status").isin(14) or col("complaint_status").equalTo(20) and !col("sys_order_status").isin(22)) and !filterCCOrder
          , 1).otherwise(0)).as("order_cnt2"),

        sum(when(
          col("sys_order_status").isin(22) and !filterCCOrder
          , 1).otherwise(0)).as("order_cnt3")
      )
      .withColumn("order_cnt", col("order_cnt1") + col("order_cnt2") + col("order_cnt3")) //卡券下单成功
      .withColumn("last_cnt", lag(col("order_cnt"), 1, 0).over(win2))
      .withColumn("order_diff", coalesce(col("order_cnt") - col("last_cnt"), lit(0)))
      .withColumn("order_diff_rate", concat(((col("order_diff") / col("last_cnt")) * 100).cast(DecimalType(8, 2)), lit("%"))) //同比

      .filter(col("ST_TM").equalTo(filterTime))
      .filter(col("old_optimizer").isNotNull)
      .filter(col("order_cnt") + col("last_cnt") > 0)
      .na.fill(Map("order_diff_rate" -> "0.00%"))
      .select("old_optimizer", "last_cnt", "order_cnt", "order_diff", "order_diff_rate", "new_create_time")
  }

  /**
   * 图片告警
   *
   * @param result    统计结果
   * @param bussiness 业务类型
   * @param pathName  路径
   * @param monitorId id
   * @param title     告警标题
   */
  def notificationAction(result: DataFrame, bussiness: String, pathName: String, monitorId: String, title: String = ""): Unit = {
    // 测试接口：http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData
    // 现网接口：http://cms-admin.jetmobo.com/api/monitor/senMonitorData
    val url: String = notifyUrl
    val hdfsPath: String = "/user/notification/" + bussiness + "/" + pathName
    val localPath: String = "/opt/data/tmp/project/notification/" + bussiness + "/" + pathName
    val textBodyMap: Map[String, String] = Map("monitorId" -> monitorId, "title" -> title)

    println(s"================= ${title} ===================")
    result.show(50, false)

    result
      .repartition(1)
      .write
      .option("header", "true")
      .mode("overwrite")
      .csv(hdfsPath)

    cmsNotification(url, hdfsPath, localPath, textBodyMap)
  }
}
