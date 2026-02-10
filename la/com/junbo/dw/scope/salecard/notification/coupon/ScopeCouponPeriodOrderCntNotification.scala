package com.junbo.dw.scope.salecard.notification.coupon

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.cardcoupon.TdCouponCostHiService
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.IntegerType
import org.apache.spark.sql.{DataFrame, SparkSession}

object ScopeCouponPeriodOrderCntNotification extends AppBase{
  /**
   * 应用名称
   */
  override val appName: String = "卡券组合包分时段订单数告警"

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val couponCostHiDF: DataFrame = new TdCouponCostHiService().getDF().filter(filterPtDay)
    val result: DataFrame = couponSuccessOrder(couponCostHiDF)
    notificationAction(result,"couponPeriodOrderCnt")
  }

  /**
   * 卡券成功订单数据汇总整合
   * @param couponCostHiDF
   * @return
   */
  def couponSuccessOrder(couponCostHiDF:DataFrame):DataFrame={
    couponCostHiDF
      .filter(col("SYS_ORDER_STATUS_STR").isin("下单成功","退订订单"))
      .filter(col("pt_day").between("20221201","20230131"))
      .withColumn("point_value",getProvinceValue(col("PRODUCT_NAME"),col("PROVINCE")))
      .filter(col("point_value").leq(1000))

      .withColumn("HOUR_NEW",changeHour(col("HOUR")))
      .groupBy("ST_TM","PRODUCT_NAME","PROVINCE","point_value")
      .pivot("HOUR_NEW",Seq("8点", "12点", "16点", "20点", "24点"))
      .agg(sum("ORDER_CNT").cast(IntegerType))
      .withColumn("ORDER_8_CLOCK" ,when(col("8点").equalTo(0) ,col("8点")).otherwise(col("8点")))
      .withColumn("ORDER_12_CLOCK",when(col("12点").equalTo(0),col("12点")).otherwise(col("8点")+col("12点")))
      .withColumn("ORDER_16_CLOCK",when(col("16点").equalTo(0),col("16点")).otherwise(col("8点")+col("12点")+col("16点")))
      .withColumn("ORDER_20_CLOCK",when(col("20点").equalTo(0),col("20点")).otherwise(col("8点")+col("12点")+col("16点")+col("20点")))
      .withColumn("ORDER_24_CLOCK",when(col("24点").equalTo(0),col("24点")).otherwise(col("8点")+col("12点")+col("16点")+col("20点")+col("24点")))

      .filter(
           col("ORDER_8_CLOCK").gt(col("point_value"))
        or col("ORDER_12_CLOCK").gt(col("point_value"))
        or col("ORDER_16_CLOCK").gt(col("point_value"))
        or col("ORDER_20_CLOCK").gt(col("point_value"))
        or col("ORDER_24_CLOCK").gt(col("point_value"))
      )
      .na.fill(0)
      .orderBy(col("ST_TM"),col("PRODUCT_NAME").desc,col("PROVINCE").desc)
      .select("ST_TM","PRODUCT_NAME","PROVINCE","ORDER_8_CLOCK", "ORDER_12_CLOCK", "ORDER_16_CLOCK", "ORDER_20_CLOCK", "ORDER_24_CLOCK")
  }

  val getProvinceValue = udf((product_name:String,province:String)=>{
    (product_name,province) match {
      case ("悠然-咪咕阅读包月","安徽") => 800
//      case ("悠然-咪咕阅读包月","福建") => 400
//      case ("悠然-咪咕动漫包月","福建") => 400
//      case ("悠然-咪咕动漫包月","广东") => 800
      case _ => 10000
    }
  })

  val changeHour = udf((hour:Int)=>{
    hour match {
      case hour if hour>20 => "24点"
      case hour if hour>16 => "20点"
      case hour if hour>12 => "16点"
      case hour if hour>8 => "12点"
      case hour if hour>=0 => "8点"
    }
  })

  /**
   * 数据通报
   * @param resultDF 订单合并结果
   * @param pathName  存储文件名
   */
  def notificationAction(resultDF:DataFrame,pathName:String):Unit={
    // 测试接口：http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData
    // 现网接口：https://cms-admin.jetmobo.com/api/monitor/senMonitorData
    val url:String = notifyUrl
//    val url:String = "http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData"
    val hdfsPath:String = "/user/kzj/project/notification/" + pathName
    val localPath:String = "/tmp/kzj/project/notification/" + pathName
    val textBodyMap:Map[String,String] = Map("monitorId" -> "202210111623001")

    println("告警链接："+ url)
    resultDF.show(30)

    resultDF
      .repartition(1)
      .write
      .option("header", "true")
      .mode("overwrite")
      .csv(hdfsPath)

    // 钉钉通报群：卡券业务权益包告警群
    cmsNotification(url,hdfsPath,localPath,textBodyMap)
  }
}
