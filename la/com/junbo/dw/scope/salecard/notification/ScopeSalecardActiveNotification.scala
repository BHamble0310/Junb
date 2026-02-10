package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.{DoubleType, IntegerType}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

import scala.collection.mutable.ArrayBuffer

object ScopeSalecardActiveNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-号卡激活率告警"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val base = spark.read.table("TO_SALECARD_ACTIVATION_DI_20200205")
      .filter(filterPtDay and col("TWO_MARKET").equalTo(0))
      .groupBy("ST_TM", "MEDIA_NAME", "PRODUCT_NAME")
      .agg(
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("DAY_0").as("DAY_0"),
        sum("DAY_1").as("DAY_1"),
        sum("DAY_2").as("DAY_2"),
        sum("DAY_3").as("DAY_3"),
        sum("DAY_4").as("DAY_4"),
        sum("DAY_5").as("DAY_5"),
        sum("DAY_6").as("DAY_6"),
        sum("DAY_7").as("DAY_7")
      )
      //计算累计激活数
      .withColumn("sum_T0", col("DAY_0"))
      .withColumn("sum_T1", col("DAY_0") + col("DAY_1"))
      .withColumn("sum_T2", col("DAY_0") + col("DAY_1") + col("DAY_2"))
      .withColumn("sum_T3", col("DAY_0") + col("DAY_1") + col("DAY_2") + col("DAY_3"))
      .withColumn("sum_T5", col("DAY_0") + col("DAY_1") + col("DAY_2") + col("DAY_3") + col("DAY_4") + col("DAY_5"))
      .withColumn("sum_T7", col("DAY_0") + col("DAY_1") + col("DAY_2") + col("DAY_3") + col("DAY_4") + col("DAY_5") + col("DAY_6") + col("DAY_7"))
      .drop("DAY_0", "DAY_1", "DAY_2", "DAY_3", "DAY_4", "DAY_5", "DAY_6", "DAY_7")
      .filter(col("ORDER_CNT").gt(100))
    base.cache()

    //激活差异告警
    getActiveDiffRate(base)
    //激活数为0告警
    getActive0(base)

    base.unpersist()
  }

  def getActive0(base: DataFrame)(implicit spark: SparkSession): DataFrame = {
    //计算订单日期、产品维度、T下的订单数及激活数
    val baseDf = base
      .groupBy("ST_TM", "PRODUCT_NAME")
      .agg(
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("sum_T0").as("sum_T0"),
        sum("sum_T1").as("sum_T1"),
        sum("sum_T2").as("sum_T2"),
        sum("sum_T3").as("sum_T3"),
        sum("sum_T5").as("sum_T5"),
        sum("sum_T7").as("sum_T7")
      )
      .select("ST_TM", "PRODUCT_NAME", "ORDER_CNT", "sum_T0", "sum_T1", "sum_T2", "sum_T3", "sum_T5", "sum_T7")
    baseDf.cache()
    val T0 = baseDf.withColumn("TN", lit("T0"))
      .withColumn("HISTORY_T", lit(0))
      .filter(col("sum_T0").equalTo(0))
      .select("ST_TM", "PRODUCT_NAME", "ORDER_CNT", "TN", "HISTORY_T")

    val T1 = baseDf.withColumn("TN", lit("T1"))
      .withColumn("HISTORY_T", lit(1))
      .filter(col("sum_T1").equalTo(0))
      .select("ST_TM", "PRODUCT_NAME", "ORDER_CNT", "TN", "HISTORY_T")

    val T2 = baseDf.withColumn("TN", lit("T2"))
      .withColumn("HISTORY_T", lit(2))
      .filter(col("sum_T2").equalTo(0))
      .select("ST_TM", "PRODUCT_NAME", "ORDER_CNT", "TN", "HISTORY_T")

    val T3 = baseDf.withColumn("TN", lit("T3"))
      .withColumn("HISTORY_T", lit(3))
      .filter(col("sum_T3").equalTo(0))
      .select("ST_TM", "PRODUCT_NAME", "ORDER_CNT", "TN", "HISTORY_T")

    val T5 = baseDf.withColumn("TN", lit("T5"))
      .withColumn("HISTORY_T", lit(5))
      .filter(col("sum_T5").equalTo(0))
      .select("ST_TM", "PRODUCT_NAME", "ORDER_CNT", "TN", "HISTORY_T")

    val T7 = baseDf.withColumn("TN", lit("T7"))
      .withColumn("HISTORY_T", lit(7))
      .filter(col("sum_T7").equalTo(0))
      .select("ST_TM", "PRODUCT_NAME", "ORDER_CNT", "TN", "HISTORY_T")

    val result = T0.union(T1).union(T2).union(T3).union(T5).union(T7)
      .withColumn("FUTURE_T", datediff(current_date(), col("ST_TM")) - 1) // 计算订单日期与当前日期差，用于比例关联
      .filter(col("FUTURE_T").geq(col("HISTORY_T"))) //未过完的时间不告警
      .drop("FUTURE_T", "HISTORY_T")
      .orderBy(desc("PRODUCT_NAME"), desc("ST_TM"), desc("Tn"))
    baseDf.unpersist()

    //投放平台告警接口(不用改)
    val url = "http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData"
    //hdfs告警文件所在目录
    val hdfs = "/user/shuyw/activeRate0/"
    //本地临时文件目录
    val localTmpPath = s"/tmp/syw-test/csv"
    val headers = Map(
      "accessToken" -> "806456edc96408832d5930b26c721263"
    )
    result.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/activeRate0/")
    //其他文本参数
    val textBodyMap = Map("monitorId" -> "202210201428001")
    //执行告警
    cmsNotification(url, hdfs, localTmpPath, textBodyMap)
    null
  }

  def getActiveDiffRate(base: DataFrame)(implicit spark: SparkSession): DataFrame = {
    import spark.implicits._

    //得到每条数据的近7天
    val getStartTime = udf((ST_TM: String) => {
      DateTimeUtil.getDateString(ST_TM, -7, "yyyy-MM-dd")
    })
    val getEndTime = udf((ST_TM: String) => {
      DateTimeUtil.getDateString(ST_TM, -1, "yyyy-MM-dd")
    })

    val getTime = base.withColumn("START_TIME", getStartTime(col("ST_TM")))
      .withColumn("END_TIME", getEndTime(col("ST_TM")))

    //将开始时间与结束时间拆分到每一天，并拿到这一天的下单数与激活数
    val split = getTime.groupBy("ST_TM", "START_TIME", "END_TIME", "MEDIA_NAME", "PRODUCT_NAME")
      .agg(
        sum("ORDER_CNT").as("TODAY_ORDER_CNT"),
        sum("sum_T1").as("TODAY_T1_ACTIVE_CNT"),
        sum("sum_T2").as("TODAY_T2_ACTIVE_CNT"),
        sum("sum_T3").as("TODAY_T3_ACTIVE_CNT"),
        sum("sum_T7").as("TODAY_T7_ACTIVE_CNT")
      )
      .withColumn("TODAY_ORDER_CNT", col("TODAY_ORDER_CNT").cast(IntegerType))
      .withColumn("TODAY_T1_ACTIVE_CNT", col("TODAY_T1_ACTIVE_CNT").cast(IntegerType))
      .withColumn("TODAY_T2_ACTIVE_CNT", col("TODAY_T2_ACTIVE_CNT").cast(IntegerType))
      .withColumn("TODAY_T3_ACTIVE_CNT", col("TODAY_T3_ACTIVE_CNT").cast(IntegerType))
      .withColumn("TODAY_T7_ACTIVE_CNT", col("TODAY_T7_ACTIVE_CNT").cast(IntegerType))

      .flatMap(row => {
        val ST_TM = row.getAs[java.sql.Date]("ST_TM").toLocalDate.toString
        val startTime = row.getAs[String]("START_TIME")
        val endTime = row.getAs[String]("END_TIME")
        val PRODUCT_NAME = row.getAs[String]("PRODUCT_NAME")
        val MEDIA_NAME = row.getAs[String]("MEDIA_NAME")
        val TODAY_ORDER_CNT = row.getAs[Int]("TODAY_ORDER_CNT")
        val TODAY_T1_ACTIVE_CNT = row.getAs[Int]("TODAY_T1_ACTIVE_CNT")
        val TODAY_T2_ACTIVE_CNT = row.getAs[Int]("TODAY_T2_ACTIVE_CNT")
        val TODAY_T3_ACTIVE_CNT = row.getAs[Int]("TODAY_T3_ACTIVE_CNT")
        val TODAY_T7_ACTIVE_CNT = row.getAs[Int]("TODAY_T7_ACTIVE_CNT")
        // 得到循环的开始与结束时间
        val dList = DateTimeUtil.getDayList(startTime, endTime)
        val ab = new ArrayBuffer[spiltPara]()
        for (day <- dList) {
          ab.append(spiltPara(ST_TM, day, PRODUCT_NAME, MEDIA_NAME, TODAY_ORDER_CNT, TODAY_T1_ACTIVE_CNT, TODAY_T2_ACTIVE_CNT, TODAY_T3_ACTIVE_CNT, TODAY_T7_ACTIVE_CNT, startTime, endTime))
        }
        // Seq是原生数据结构，不建议使用toList
        ab.toSeq
      }).toDF()

    val combine = split.as("split").join(base.as("base"),
      split("HT_TM") === base("ST_TM") and
        split("PRODUCT_NAME") === base("PRODUCT_NAME") and
        split("MEDIA_NAME") === base("MEDIA_NAME"), "left")
      .select("split.ST_TM", "split.HT_TM", "START_TIME", "END_TIME", "split.PRODUCT_NAME", "split.MEDIA_NAME", "TODAY_ORDER_CNT", "TODAY_T1_ACTIVE_CNT", "TODAY_T2_ACTIVE_CNT", "TODAY_T3_ACTIVE_CNT", "TODAY_T7_ACTIVE_CNT", "ORDER_CNT", "sum_T1", "sum_T2", "sum_T3", "sum_T7")
    combine.filter(col("MEDIA_NAME").equalTo("酬金-号卡召回"))
    //      .show(100, false)
    val full = combine.groupBy("ST_TM", "PRODUCT_NAME", "MEDIA_NAME", "TODAY_ORDER_CNT", "TODAY_T1_ACTIVE_CNT", "TODAY_T2_ACTIVE_CNT", "TODAY_T3_ACTIVE_CNT", "TODAY_T7_ACTIVE_CNT", "START_TIME")
      .agg(
        sum("ORDER_CNT").as("HT_ORDER_CNT"),
        sum("sum_T1").as("ht_sum_T1"),
        sum("sum_T2").as("ht_sum_T2"),
        sum("sum_T3").as("ht_sum_T3"),
        sum("sum_T7").as("ht_sum_T7")
      ).na.fill(0)
      //计算TN当前激活率
      .withColumn("T1_NOW_RATE", (col("TODAY_T1_ACTIVE_CNT") / col("TODAY_ORDER_CNT") * lit(100)).cast("decimal(10,2)"))
      .withColumn("T2_NOW_RATE", (col("TODAY_T2_ACTIVE_CNT") / col("TODAY_ORDER_CNT") * lit(100)).cast("decimal(10,2)"))
      .withColumn("T3_NOW_RATE", (col("TODAY_T3_ACTIVE_CNT") / col("TODAY_ORDER_CNT") * lit(100)).cast("decimal(10,2)"))
      .withColumn("T7_NOW_RATE", (col("TODAY_T7_ACTIVE_CNT") / col("TODAY_ORDER_CNT") * lit(100)).cast("decimal(10,2)"))
      .withColumn("T1_HT_RATE", (col("ht_sum_T1") / col("HT_ORDER_CNT") * lit(100)).cast("decimal(10,2)"))
      .withColumn("T2_HT_RATE", (col("ht_sum_T2") / col("HT_ORDER_CNT") * lit(100)).cast("decimal(10,2)"))
      .withColumn("T3_HT_RATE", (col("ht_sum_T3") / col("HT_ORDER_CNT") * lit(100)).cast("decimal(10,2)"))
      .withColumn("T7_HT_RATE", (col("ht_sum_T7") / col("HT_ORDER_CNT") * lit(100)).cast("decimal(10,2)"))
      .na.fill(0)
      .withColumn("T1_DIFF_RATE", (col("T1_NOW_RATE") - col("T1_HT_RATE")).cast("decimal(10,2)"))
      .withColumn("T2_DIFF_RATE", (col("T2_NOW_RATE") - col("T2_HT_RATE")).cast("decimal(10,2)"))
      .withColumn("T3_DIFF_RATE", (col("T3_NOW_RATE") - col("T3_HT_RATE")).cast("decimal(10,2)"))
      .withColumn("T7_DIFF_RATE", (col("T7_NOW_RATE") - col("T7_HT_RATE")).cast("decimal(10,2)"))
      .select("ST_TM", "PRODUCT_NAME", "MEDIA_NAME", "TODAY_ORDER_CNT", "T1_NOW_RATE", "T2_NOW_RATE", "T3_NOW_RATE", "T7_NOW_RATE", "T1_HT_RATE", "T2_HT_RATE", "T3_HT_RATE", "T7_HT_RATE", "T1_DIFF_RATE", "T2_DIFF_RATE", "T3_DIFF_RATE", "T7_DIFF_RATE")

    val dfT1 = full.withColumn("DAYS_DIFF", lit("T1"))
      .withColumn("ACTIVE_RATE", lit(col("T1_NOW_RATE")))
      .withColumn("DIFF_CNT", lit(col("T1_HT_RATE")))
      .withColumn("DIFF_RATE", lit(col("T1_DIFF_RATE")))
      .filter(col("DIFF_RATE").leq(-3))
      .select("ST_TM", "PRODUCT_NAME", "MEDIA_NAME", "TODAY_ORDER_CNT", "DAYS_DIFF", "ACTIVE_RATE", "DIFF_CNT", "DIFF_RATE")

    val dfT2 = full.withColumn("DAYS_DIFF", lit("T2"))
      .withColumn("ACTIVE_RATE", lit(col("T2_NOW_RATE")))
      .withColumn("DIFF_CNT", lit(col("T2_HT_RATE")))
      .withColumn("DIFF_RATE", lit(col("T2_DIFF_RATE")))
      .filter(col("DIFF_RATE").leq(-5))
      .select("ST_TM", "PRODUCT_NAME", "MEDIA_NAME", "TODAY_ORDER_CNT", "DAYS_DIFF", "ACTIVE_RATE", "DIFF_CNT", "DIFF_RATE")

    val dfT3 = full.withColumn("DAYS_DIFF", lit("T3"))
      .withColumn("ACTIVE_RATE", lit(col("T3_NOW_RATE")))
      .withColumn("DIFF_CNT", lit(col("T3_HT_RATE")))
      .withColumn("DIFF_RATE", lit(col("T3_DIFF_RATE")))
      .filter(col("DIFF_RATE").leq(-5))
      .select("ST_TM", "PRODUCT_NAME", "MEDIA_NAME", "TODAY_ORDER_CNT", "DAYS_DIFF", "ACTIVE_RATE", "DIFF_CNT", "DIFF_RATE")

    val dfT7 = full.withColumn("DAYS_DIFF", lit("T7"))
      .withColumn("ACTIVE_RATE", lit(col("T7_NOW_RATE")))
      .withColumn("DIFF_CNT", lit(col("T7_HT_RATE")))
      .withColumn("DIFF_RATE", lit(col("T7_DIFF_RATE")))
      .filter(col("DIFF_RATE").leq(-5))
      .select("ST_TM", "PRODUCT_NAME", "MEDIA_NAME", "TODAY_ORDER_CNT", "DAYS_DIFF", "ACTIVE_RATE", "DIFF_CNT", "DIFF_RATE")

    val mediaNameList = List("星图", "今日头条", "广点通", "快手")
    val result = dfT1.unionByName(dfT2).unionByName(dfT3).unionByName(dfT7)
      .withColumnRenamed("TODAY_ORDER_CNT", "ORDER_CNT")
      .withColumn("FUTURE_T", datediff(current_date(), col("ST_TM")) - 1) // 计算订单日期与当前日期差，用于比例关联
      .withColumn("HISTORY_T", substring(col("DAYS_DIFF"), 2, 1))
      .withColumn("ACTIVE_RATE", col("ACTIVE_RATE").cast(DoubleType))
      .withColumn("DIFF_CNT", col("DIFF_CNT").cast(DoubleType))
      .withColumn("DIFF_RATE", when(col("ACTIVE_RATE").equalTo(0), lit(-100)).otherwise(col("DIFF_RATE")))
      .withColumn("DIFF_RATE", abs(col("DIFF_RATE")).cast(DoubleType))
      .orderBy(col("ST_TM").desc)
      .filter(col("ST_TM").geq(DateTimeUtil.getDateString(getDateNow(), -8, "yyyy-MM-dd"))
        and col("DIFF_RATE").isNotNull
        and col("MEDIA_NAME").isin(mediaNameList: _*)
        and col("FUTURE_T").geq(col("HISTORY_T"))
      ).drop("FUTURE_T", "HISTORY_T")
      .select("ST_TM", "PRODUCT_NAME", "MEDIA_NAME", "ORDER_CNT", "DAYS_DIFF", "ACTIVE_RATE", "DIFF_CNT", "DIFF_RATE")
      .orderBy(col("DAYS_DIFF").desc)
    result.show(100, false)
    val tList = result.select("DAYS_DIFF").distinct().collect().map(_.getAs[String](0)).toList
    for (k <- tList) {
      val alarmDf = result.filter(col("DAYS_DIFF").equalTo(k)).drop("DAYS_DIFF")
      //投放平台告警接口(不用改)
      val url = "https://cms-admin.jetmobo.com/api/monitor/senMonitorData"
      //hdfs告警文件所在目录
      val hdfs = "/user/shuyw/activeRate/"
      //本地临时文件目录
      val localTmpPath = s"/tmp/syw-test/csv"
      val headers = Map(
        "accessToken" -> "806456edc96408832d5930b26c721263"
      )
      alarmDf.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/activeRate/")
      //其他文本参数
      val textBodyMap = Map("monitorId" -> "202210091528001", "mediaName" -> k)
      //执行告警
      cmsNotification(url, hdfs, localTmpPath, textBodyMap)
    }
    null
  }

  case class spiltPara(ST_TM: String, HT_TM: String, PRODUCT_NAME: String, MEDIA_NAME: String, TODAY_ORDER_CNT: Int, TODAY_T1_ACTIVE_CNT: Int, TODAY_T2_ACTIVE_CNT: Int, TODAY_T3_ACTIVE_CNT: Int, TODAY_T7_ACTIVE_CNT: Int, START_TIME: String, END_TIME: String) {}
}
