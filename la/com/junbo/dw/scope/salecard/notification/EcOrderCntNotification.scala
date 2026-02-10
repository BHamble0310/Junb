package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.iflow.widetable.utils.ConnectTidbGetData
import com.junbo.dw.scope.salecard.util.basic.getBigOperator
import com.junbo.dw.service.salecard.di.IncomeService
import com.junbo.dw.service.salecard.td.TdChannelInfoWideTableService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql._
import org.slf4j.{Logger, LoggerFactory}

import scala.math.BigDecimal.RoundingMode


/**
 * 电商中心-订单数据通报
 * 需求文档:https://gz-junbo.feishu.cn/docx/Ul1YdQc23ok7CtxAcvScaCkvnPd
 */
object EcOrderCntNotification extends AppBase {

  override val appName: String = "电商中心-订单数据通报"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  private val a = "京东手机自营"
  private val b = "京东骏爵"
  private val c = "京东骏伯"
  private val d = "天猫骏爵"
  private val e = "天猫乐享"
  private val f = "天猫神乐"
  private val g = "天猫店铺"
  private val h = "天猫-名璟"
  private val i = "得物骏伯"
  private val j = "得物骏爵"
  private val k = "拼多多店铺"
  private val l = "京东新景"
  private val m = "京东互联"
  private val n = "支付宝小程序"
  private val o = "天猫拓捷"


  val filter = col("media_name").isin(a, b, c, d, e, f, g, h, i, j, k, l, m, n, o)

  val pivotColumns = List(a, b, c, d, e, f, g, h, i, j, k, l, m, n, o)

  val product_class = List("移动", "电信", "联通", "广电")

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    logger.info("----------------------------- 计算渠道订单数据通报 -----------------------------")

    logger.info("获取实时数据")
    val saleCardJimRealTime = getRealTimeSaleCardJimData()

    logger.info("获取channelInfo")
    var channelInfo = new TdChannelInfoWideTableService().getDF()
    channelInfo = getChannelInfoTable(channelInfo).cache()

    val realTimeChannelResult = getRealTimeChannelResult(saleCardJimRealTime, channelInfo)


    logger.info("获取历史数据")
    var startDay = DateTimeUtil.getDateString(getDateNow(), -29).replaceAll("-", "")
    var endDay = getDateNow("yyyyMMdd")
    logger.info(s"获取TO_SALECARD_REVENUE_REPORT_DI_20200205的时间范围为:${startDay} - ${endDay}")
    val historyChannelData = new IncomeService().getDF()
      .filter(col("pt_day") >= startDay and col("pt_day") < endDay)
    val historyChannelResult = getHistoryChannelResult(historyChannelData)


    logger.info("实时数据跟历史数据进行合并")
    val ecChannelResult = unionChannelData(realTimeChannelResult, historyChannelResult)
    //    ecChannelResult.show(100)

    logger.info("----------------------------- 品牌订单数据通报 -----------------------------")

    //    logger.info("获取pid的实时数据")
    //    val realTimePidResult = getPidRealTimeResult(saleCardJimRealTime, channelInfo)

    logger.info("获取pid的离线数据")
    startDay = DateTimeUtil.getDateString(getDateNow(), -7).replaceAll("-", "")
    endDay = getDateNow("yyyyMMdd")
    logger.info(s"获取TO_SALECARD_REVENUE_REPORT_DI_20200205的时间范围为:${startDay} - ${endDay}")
    val historyPidData = new IncomeService().getDF()
      .filter(col("pt_day") >= startDay and col("pt_day") < endDay)
    val historyPidResult = getHistoryPidResult(historyPidData)

    //    logger.info("合并pid实时跟离线的数据")
    //    val ecPidResult = realTimePidResult.unionByName(historyPidResult).orderBy(desc("日期"))
    //    //    ecPidResult.show(100)


    logger.info("最终告警")
    //    notification(ecPidResult, "pid")
    notification(ecChannelResult, "channel")
  }

  /**
   * 告警
   *
   * @param result
   * @param name
   */
  def notification(result: DataFrame, name: String): Unit = {
    var localTmpPath = "/tmp/liangjj/"
    //hdfs告警文件所在目录
    var alarmHdfs = "/user/liangjj/"
    var titleName = ""
    var monitorId = ""
    if (name.equals("pid")) {
      localTmpPath = localTmpPath + "pid"
      alarmHdfs = alarmHdfs + "pid/"
      titleName = "品牌占比数据通报"
      // TODO
      monitorId = "202504171012002"
    } else {
      localTmpPath = localTmpPath + "channel"
      alarmHdfs = alarmHdfs + "channel/"
      titleName = "渠道订单数据通报"
      // TODO
      monitorId = "202504171012001"
    }

    val url = "https://cms-admin.jetmobo.com/api/monitor/commonSendMonitor"
    //val url = "http://test-cms-admin.jetmobo.com/api/monitor/commonSendMonitor"

    result.repartition(1).write.mode(SaveMode.Overwrite).option("header", "true").csv(alarmHdfs)
    //其他文本参数
    val AdtextBodyMap = Map("monitorId" -> monitorId, "titleName" -> titleName)
    //执行告警
    println(cmsNotification(url, alarmHdfs, localTmpPath, AdtextBodyMap))
  }

  val getRate = udf((cnt: Long, totalCnt: Long) => {
    if (totalCnt == 0) {
      "0.00%"
    } else {
      val rate = (cnt.toDouble / totalCnt.toDouble) * 100
      val roundedRate = BigDecimal(rate).setScale(2, RoundingMode.HALF_UP).toDouble
      f"$roundedRate%.2f%%" // 格式化字符串，%% 表示输出单个%
    }
  })

  /**
   * pid
   * 获取pid通报历史数据
   *
   * @param historyPidData
   * @return
   */
  def getHistoryPidResult(historyPidData: Dataset[Row]) = {
    historyPidData.filter(filter)
      .withColumn("日期", col("pt_day"))
      .groupBy("日期")
      .pivot("product_class", product_class)
      .agg(sum("ORDER_CNT").as("下单成功数"))
      .na.fill(0)
      .withColumn("汇总", col("移动") + col("电信") + col("联通") + col("广电"))
      .withColumn("移动占比", getRate(col("移动"), col("汇总")))
      .withColumn("电信占比", getRate(col("电信"), col("汇总")))
      .withColumn("联通占比", getRate(col("联通"), col("汇总")))
      .withColumn("广电占比", getRate(col("广电"), col("汇总")))
      .select("日期", "汇总", "移动", "电信", "联通", "广电", "移动占比", "电信占比", "联通占比", "广电占比")
  }

  /**
   * pid
   * 获取pid通报实时数据
   *
   * @param saleCardJimRealTime
   * @param channelInfo
   * @return
   */
  def getPidRealTimeResult(saleCardJimRealTime: DataFrame, channelInfo: DataFrame) = {
    saleCardJimRealTime
      .join(channelInfo, Seq("channel"))
      .withColumn("product_class", getBigOperator(col("OPERATOR_NAME")))
      .withColumn("日期", col("pt_day"))
      .groupBy("日期")
      .pivot("product_class", product_class)
      .agg(
        countDistinct("sys_order_id").as("下单成功数")
      )
      .na.fill(0)
      .withColumn("汇总", col("移动") + col("电信") + col("联通") + col("广电"))
      .withColumn("移动占比", getRate(col("移动"), col("汇总")))
      .withColumn("电信占比", getRate(col("电信"), col("汇总")))
      .withColumn("联通占比", getRate(col("联通"), col("汇总")))
      .withColumn("广电占比", getRate(col("广电"), col("汇总")))
      .select("日期", "汇总", "移动", "电信", "联通", "广电", "移动占比", "电信占比", "联通占比", "广电占比")
  }

  /**
   * 渠道
   * 把实时数据跟历史数据进行合并
   *
   * @param realTimeResult
   * @param historyResult
   */
  def unionChannelData(realTimeChannelResult: DataFrame, historyChannelResult: DataFrame) = {
    realTimeChannelResult.unionByName(historyChannelResult)
      .groupBy("pt_day")
      .pivot("MEDIA_NAME", pivotColumns)
      .agg(
        first("ORDER_CNT").as("ORDER_CNT")
      ).na.fill("").na.fill(0)
      .withColumn("日期", col("pt_day"))
      .withColumn("总计", col(a) + col(b) + col(c) + col(d) + col(e) + col(f) + col(g) + col(h) + col(i) + col(j) + col(k)
        + col(l) + col(m) + col(n) + col(o))
      .select("日期", a, b, c, d, e, f, g, h, i, j, k, l, m, n, o, "总计").orderBy(desc("pt_day"))

  }


  /**
   * 渠道
   * 获取实时的结果数据
   *
   * @param saleCardJimRealTime
   * @param channelInfo
   */
  def getRealTimeChannelResult(saleCardJimRealTime: DataFrame, channelInfo: DataFrame) = {
    saleCardJimRealTime.join(channelInfo, Seq("channel"))
      .groupBy("pt_day", "MEDIA_NAME")
      .agg(countDistinct(col("sys_order_id")).as("ORDER_CNT"))
      .select("pt_day", "MEDIA_NAME", "ORDER_CNT")
  }


  /**
   * 渠道
   * 获取历史结果数据
   *
   * @param historyData
   */
  def getHistoryChannelResult(historyChannelData: DataFrame) = {
    historyChannelData.filter(filter)
      .groupBy("pt_day", "MEDIA_NAME")
      .agg(sum("ORDER_CNT").as("ORDER_CNT"))
      .select("pt_day", "MEDIA_NAME", "ORDER_CNT")
  }


  /**
   * 获取channel_info的数据
   */
  def getChannelInfoTable(channelInfo: DataFrame) = {
    channelInfo.filter(filter)
      .withColumn("rk", row_number().over(Window.partitionBy("channel").orderBy(desc("create_time_channel"))))
      .filter(col("rk").equalTo(1))
      .select("channel", "media_name", "operator_name")
  }

  /**
   * 获取saleCardJim的数据
   */
  def getRealTimeSaleCardJimData()(implicit spark: SparkSession) = {
    val createTime = getDateNow() + " 00:00:00"
    val saleCardJimTable = s"(select channel , sys_order_id , create_time  from sale_card_jim where create_time >= '$createTime' and sys_order_status in (4, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 25, 26)) t"
    logger.info("saleCardJimTable:" + saleCardJimTable)
    val saleCardJim = ConnectTidbGetData.getOperationalDatabase(saleCardJimTable, "salecard")
      .withColumn("pt_day", date_format(col("create_time"), "yyyyMMdd"))
    saleCardJim
  }
}
