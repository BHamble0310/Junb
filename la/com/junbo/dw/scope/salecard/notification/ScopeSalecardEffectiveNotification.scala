package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.util.basic.cardOrderStatusList
import com.junbo.dw.service.salecard.SaleCardOrderFactService
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.IntegerType
import org.apache.spark.sql.{DataFrame, Dataset, Row, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object ScopeSalecardEffectiveNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-号卡有效数通报-运营商总维度"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)
  var startDate = ""
  var todayShort = ""
  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    val sacleCardorderDF = new SaleCardOrderFactService().getDF().filter(filterPtDay)
    val operatData: DataFrame = handle(sacleCardorderDF)
    val allData: DataFrame = getAllData(operatData)

    operatData.cache()
    operatData.orderBy(desc("PT_DAY"),asc("OPERATOR_TYPE")).show(20,false)

    //告警群：号卡业务有效订单数时段通报
    operationAlarm(allData,"ALL","ALL","202108021425001")
    operationAlarm(operatData,"中国电信","DX","202112071836001")
    operationAlarm(operatData,"中国联通","LT","202112071836002")
    operationAlarm(operatData,"中国移动","YD","202201201455005")
    operationAlarm(operatData,"广电","GD","202409191606001")
    operatData.unpersist()
  }

  def getAllData(operatData: DataFrame):DataFrame={
    operatData
      .withColumn("OPERATOR_TYPE",lit("ALL"))
      .groupBy("PT_DAY","OPERATOR_TYPE")
      .agg(
        sum("EIGHT").as("EIGHT"),
        sum("TWELVE").as("TWELVE"),
        sum("SIXTEEN").as("SIXTEEN"),
        sum("TWENTY").as("TWENTY"),
        sum("TWENTY_FOUR").as("TWENTY_FOUR")
      )
  }

  def handle(sacleCardorderDF:DataFrame)(implicit spark: SparkSession):DataFrame={

    val orderDF = sacleCardorderDF
      .filter(col("sys_order_status").isin(cardOrderStatusList: _*)) // 改成下单数
      .filter(!col("MEDIA_NAME").equalTo("靓号-私域渠道"))
      .withColumn("OPERATOR_TYPE",
        when(col("uppder_operator_name").contains("电信"),lit("中国电信"))
          .when(col("uppder_operator_name").contains("联通"),lit("中国联通"))
          .when(col("uppder_operator_name").contains("移动"),lit("中国移动"))
          .when(col("uppder_operator_name").contains("长沙丛茂"),lit("中国移动"))
          .when(col("uppder_operator_name").contains("杭州纵横"),lit("中国移动"))
          .when(col("uppder_operator_name").contains("北京至道") and col("product_name").contains("广电"),lit("广电"))
          .when(col("uppder_operator_name").contains("杭州卡赛") and col("product_name").contains("广电"),lit("广电"))
          .when(col("uppder_operator_name").contains("中威怡通") and col("product_name").contains("广电"),lit("广电"))
          .otherwise(lit("其他"))
      )
      .withColumn("HOUR", date_format(col("create_time"), "HH").cast(IntegerType))
      .groupBy("PT_DAY","OPERATOR_TYPE")
      .agg(
        countDistinct(when(col("HOUR").lt(8), col("order_id"))).as("EIGHT"),
        countDistinct(when(col("HOUR").lt(12), col("order_id"))).as("TWELVE"),
        countDistinct(when(col("HOUR").lt(16), col("order_id"))).as("SIXTEEN"),
        countDistinct(when(col("HOUR").lt(20), col("order_id"))).as("TWENTY"),
        countDistinct(when(col("HOUR").lt(24), col("order_id"))).as("TWENTY_FOUR")
      )

    val today_hour = DateTimeUtil.getDateStr()
    val hour = today_hour.slice(11, 13)
    var today = DateTimeUtil.getDateStr( "yyyyMMdd")

    var todayData = orderDF.limit(0)

    if (hour == "00") {
      today = DateTimeUtil.getDateStr( "yyyyMMdd",-1)
      todayData = orderDF.filter(col("PT_DAY").equalTo(today))

    }else{
      todayData = orderDF
        .filter(col("PT_DAY").equalTo(today))
        .withColumn("now_hour",lit(hour).cast(IntegerType))
        .withColumn("EIGHT",when(col("now_hour").geq(8),col("EIGHT")).otherwise(0))
        .withColumn("TWELVE",when(col("now_hour").geq(12),col("TWELVE")).otherwise(0))
        .withColumn("SIXTEEN",when(col("now_hour").geq(16),col("SIXTEEN")).otherwise(0))
        .withColumn("TWENTY",when(col("now_hour").geq(20),col("TWENTY")).otherwise(0))
        .withColumn("TWENTY_FOUR",when(col("now_hour").geq(24),col("TWENTY_FOUR")).otherwise(0))
        .select("PT_DAY","OPERATOR_TYPE","EIGHT","TWELVE","SIXTEEN","TWENTY","TWENTY_FOUR")
    }

    orderDF.filter(col("PT_DAY").lt(today)).unionByName(todayData)
  }

  /**
   * 告警
   * @param dir
   * @param monitorId
   * @param spark
   */
  def operationAlarm(data:DataFrame,operation:String,dir:String,monitorId:String)(implicit spark: SparkSession):Unit={
    val hdfsFilePath=s"/user/shuyw/monitor/salecardEffectiveOrder/$dir/"
    val localTmpPath=s"/local/tmp/shuyw/monitor/salecardEffectiveOrder/$dir/"

    val textBodyMap = Map("monitorId" -> monitorId)
    println(s"============  $dir  =============")

    data
      .filter(col("OPERATOR_TYPE").equalTo(operation))
      .drop("OPERATOR_TYPE")
      .orderBy(desc("PT_DAY"))
      .select("PT_DAY","EIGHT","TWELVE","SIXTEEN","TWENTY","TWENTY_FOUR")
      .coalesce(1)
      .write.option("header", true)
      .mode("overwrite")
      .csv(hdfsFilePath)


    cmsNotification(notifyUrl, hdfsFilePath, localTmpPath, textBodyMap)
  }


}
