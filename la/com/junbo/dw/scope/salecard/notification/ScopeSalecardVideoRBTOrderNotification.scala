package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.salecard.di.ToProductService
import com.junbo.dw.service.salecard.monitor.TmVideoRBTEffectiveNotificationService
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.StringType
import org.slf4j.{Logger, LoggerFactory}

object ScopeSalecardVideoRBTOrderNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-号卡有效数通报-视频彩铃运营商"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val today = paramEndTimeString
    val today_hour = DateTimeUtil.getDateStr("HH") //当前小时
    val day = DateTimeUtil.getDateStr("yyyy-MM-dd") //当前小时
    val startDate = DateTimeUtil.getDateStr("yyyyMMdd", -30)

    val todayShort = DateTimeUtil.convertDateStr(today, "yyyy-MM-dd", "yyyyMMdd")
    logger.info("开始时间为：" + startDate)
    logger.info("结束时间为：" + todayShort)

    import spark.implicits._
    //用于补全天数
    var end_day = ""
    if (today_hour == "00") {
      //0点时不会补齐当天数据
      end_day = DateTimeUtil.getDateStr("yyyy-MM-dd", -1)
    } else {
      end_day = paramEndTimeString
    }

    val dList = DateTimeUtil.getDayList(paramStartTimeString, end_day)
    val dayFillDf = dList.toDF("ST_TM")

    //		EIGHT,TWELVE,SIXTEEN,TWENTY,TWENTY_FOUR
    val getHour = udf((ST_TM: String, hour: String) => {
      var hours = ""
      if (ST_TM < day) {
        //过去天数数据
        if (hour >= "00" && hour < "08") {
          hours = hours + ",EIGHT"
        }
        if (hour >= "00" && hour < "12") {
          hours = hours + ",TWELVE"
        }
        if (hour >= "00" && hour < "16") {
          hours = hours + ",SIXTEEN"
        }
        if (hour >= "00" && hour < "20") {
          hours = hours + ",TWENTY"
        }
        if (hour >= "00" && hour < "24") {
          hours = hours + ",TWENTY_FOUR"
        }
      } else {
        //今天数据
        if (hour >= "00" && hour < "08" && today_hour >= "00") {
          hours = hours + ",EIGHT"
        }
        if (hour >= "00" && hour < "12" && today_hour >= "12") {
          hours = hours + ",TWELVE"
        }
        if (hour >= "00" && hour < "16" && today_hour >= "16") {
          hours = hours + ",SIXTEEN"
        }
        if (hour >= "00" && hour < "20" && today_hour >= "20") {
          hours = hours + ",TWENTY"
        }
      }


      hours
    })

    val filterStatusList = List(7)
    val orderDF = spark.read.table("ds1152_flow_order_info")
      .filter(filterPtDay
        and col("sys_order_status").isin(filterStatusList: _*))

    val prodDF = new ToProductService().getDF()
      .filter(col("uppder_operator_name").isin("悠然视频彩铃", "湖南移动"))
      .drop("create_time", "product_name")
    val prodOrderDF = orderDF.join(prodDF, Seq("product_code"))
      .withColumn("TYPE", when(col("uppder_operator_name").equalTo("悠然视频彩铃")
        or (col("uppder_operator_name").equalTo("湖南移动") and col("product_name").isin("【抖音】湖南移动视频彩铃PLUS（首惠）", "湖南移动视频彩铃PLUS会员（首惠）")), "RBT")
        .otherwise(col("uppder_operator_name")))
      .withColumn("ST_TM", date_format(col("CREATE_TIME"), "yyyy-MM-dd").cast(StringType))
      .withColumn("HOUR", substring(col("CREATE_TIME"), 12, 2))
      .withColumn("HOURS_RANGES", getHour(col("ST_TM"), col("HOUR")))
      .withColumn("HOURS_RANGE", explode(split(col("HOURS_RANGES"), ",")))
      .filter(col("HOURS_RANGE").notEqual(""))
      .groupBy("ST_TM", "TYPE")
      .pivot("HOURS_RANGE", Seq("EIGHT", "TWELVE", "SIXTEEN", "TWENTY", "TWENTY_FOUR"))
      .agg(
        countDistinct("sys_order_id").as("effect_cnt")
      )
      .na.fill(0)
      .withColumn("pt_day", date_format(col("ST_TM"), "yyyyMMdd"))
      .select("TYPE", "EIGHT", "TWELVE", "SIXTEEN", "TWENTY", "TWENTY_FOUR", "ST_TM", "pt_day")

    val service = new TmVideoRBTEffectiveNotificationService()
    service.insertIntoOverwrite(prodOrderDF)


    logger.info("开始生成通报所需csv文件......")

    val data = service.getDF()
      .filter(filterPtDay
        and col("TYPE").equalTo("RBT")
      )
    //补充缺失的日期，并把下单数填充为0
    val RBT = dayFillDf.join(data, Seq("ST_TM"), "left")
      .na.fill(0)
      .withColumn("pt_day", date_format(col("ST_TM"), "yyyyMMdd"))
      .select("PT_DAY", "EIGHT", "TWELVE", "SIXTEEN", "TWENTY", "TWENTY_FOUR")
    //数据保存至hdfs
    RBT.coalesce(1).orderBy(desc("PT_DAY")).write.option("header", true).mode("overwrite").csv("/user/chenzy/notification/videoRBTEffective/all")
    //    all.show(100,false)


    logger.info("通报csv文件写入hdfs完毕！")

  }
}
