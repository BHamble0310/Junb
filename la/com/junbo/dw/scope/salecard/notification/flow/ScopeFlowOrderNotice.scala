package com.junbo.dw.scope.salecard.notification.flow

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.salecard.ChannelInfoCopyService
import com.junbo.dw.service.salecard.di.{FlowService, ToFlowOrderService, ToProductService}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object ScopeFlowOrderNotice extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "告警-组合包-伍将"

  /**
   * 时间格式：yyyy-MM-dd
   */
  private val dateFormat = "yyyy-MM-dd"

  private def logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    // 提取当前时间:如果当前时段小于2点，认为跑昨日数据，当前时间为昨天
    val nowHour = DateTimeUtil.getDateStr("HH").toInt
    val nowTime = if (nowHour <= 2) {
      DateTimeUtil.getDateStr(this.dateFormat, -1)
    } else {
      DateTimeUtil.getDateStr(this.dateFormat)
    }
    logger.info(s"跑数当前时间【$nowTime】-时段【$nowHour】...")

    //  计算月底第一天
    val dataMonthTime = DateTimeUtil.convertDateStr(nowTime, this.dateFormat, "yyyy-MM-01")
    //   计算最小查询数据时间：向月度第一天推前一天
    val dataMinTime = DateTimeUtil.getDateString(dataMonthTime, -1, this.dateFormat)

    logger.info("加载订单数据...")
    val allData = getOrderData(dataMinTime, nowTime)
    allData.cache()

    logger.info("获取月度数据...")
    val monthData = getMonthData(allData, dataMonthTime)

    logger.info("获取同比时间...")
    val dataMaxTime = allData.agg(max("create_time")).collect()(0).get(0).toString
    logger.info(s"跑数当前时间【$dataMaxTime】...")

    logger.info("获取昨日同比数据...")
    val yesterdayData = getYesterdayData(allData, dataMaxTime)

    logger.info("获取今日同比数据...")
    val todayData = getTodayData(allData, dataMaxTime)

    logger.info("获取月度成本...")
    val monthCost = getMonthCost(dataMonthTime)

    logger.info("合并所有数据...")
    val result = merge(monthData, yesterdayData, todayData, monthCost)

    logger.info("发送告警...")
    sendNotification(result, nowTime)

    allData.unpersist()
  }

  /**
   * 获取月度成本
   *
   * @param dataMonthTime
   * @param spark
   */
  def getMonthCost(dataMonthTime: String)(implicit spark: SparkSession) = {

    val data = new FlowService().getDF()
      .filter(col("pt_day").geq(dataMonthTime.replace("-", "")))
      .select("PRODUCT_NAME", "ORDER_CNT", "REAL_COST")
      .groupBy("PRODUCT_NAME")
      .agg(
        sum("ORDER_CNT").as("EFFECTIVE_CNT"),
        sum("REAL_COST").as("COST")
      )

    // 获取各产品成本单价
    val product = data.withColumn("COST_PRICE", col("COST") / col("EFFECTIVE_CNT"))
      .select("PRODUCT_NAME", "COST_PRICE")

    // 获取合计产品成本单价
    val summary = data.withColumn("PRODUCT_NAME", lit("合计"))
      .groupBy("PRODUCT_NAME")
      .agg(
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("COST").as("COST")
      )
      .withColumn("COST_PRICE", col("COST") / col("EFFECTIVE_CNT"))
      .select("PRODUCT_NAME", "COST_PRICE")

    val result = product.union(summary)

    result
  }

  /**
   * 发送告警
   *
   * @param result
   * @param spark
   */
  def sendNotification(result: DataFrame, nowTime: String)(implicit spark: SparkSession) = {

    val date = DateTimeUtil.convertDateStr(nowTime, this.dateFormat, "yyyyMMdd")
    // 结果数据csv路径
    val resultCsvPath = s"/user/wuj-saleCard/flow-order/" + date + "/"
    // 本地临时路径
    val localTmpPath = s"/tmp/wuj-saleCard/csv/flow-order/" + date + "/"
    // 生成结果数据csv文件
    result.coalesce(1).write.option("header", "true").mode("overwrite").csv(resultCsvPath)
    val title = DateTimeUtil.convertDateStr(nowTime, this.dateFormat, "yyyy.MM.dd") + " 存量销量通报"
    val textBodyMap = Map("monitorId" -> "202302141551001", "titleName" -> title)
    val response = cmsNotification(notifyUrl, resultCsvPath, localTmpPath, textBodyMap)
    logger.info(s"上传结果[${response}]")
  }

  /**
   * 合并数据
   *
   * @param spark
   * @return
   */
  private def merge(monthData: DataFrame, yesterdayData: DataFrame, todayData: DataFrame, monthCost: DataFrame)
                   (implicit spark: SparkSession): DataFrame = {

    val getRate = udf((totalOrderCnt: Long, yesterdayTotalOrderCnt: Double) => {
      if (yesterdayTotalOrderCnt <= 0) {
        "-"
      } else {
        ((totalOrderCnt - yesterdayTotalOrderCnt) / yesterdayTotalOrderCnt * 100).formatted("%.2f") + "%"
      }
    })

    val tmpData = monthData.join(yesterdayData, Seq("PRODUCT_NAME", "OG_MEDIA_NAME"), "left")
      .join(todayData, Seq("PRODUCT_NAME", "OG_MEDIA_NAME"), "left")

    // 计算媒体数据
    val mediaData = tmpData.groupBy("PRODUCT_NAME")
      .pivot("OG_MEDIA_NAME", Seq("今日头条", "快手", "广点通", "其他"))
      .agg(
        sum("当日订单").as("当日订单"),
        sum("昨日订单").as("昨日订单"),
        sum("月累计").as("月累计")
      )
      .na.fill(0L)
      .withColumnRenamed("product_name", "产品名称")
      .withColumnRenamed("今日头条_当日订单", "今日头条")
      .withColumnRenamed("广点通_当日订单", "广点通")
      .withColumnRenamed("快手_当日订单", "快手")
      .withColumnRenamed("其他_当日订单", "其他")
      // 累计当日总订单
      .withColumn("当日总订单", col("今日头条") + col("广点通") + col("快手")
        + col("其他"))
      // 累计昨日总订单
      .withColumn("昨日总订单", col("今日头条_昨日订单") + col("广点通_昨日订单")
        + col("快手_昨日订单") + col("其他_昨日订单"))
      // 计算日同比
      .withColumn("日同比", getRate(col("当日总订单"), col("昨日总订单")))
      // 计算当月累计
      .withColumn("当月累计", col("今日头条_月累计") + col("广点通_月累计")
        + col("快手_月累计") + col("其他_月累计"))
      // 筛选数据
      .filter(col("当月累计").gt(0))
      .select("产品名称", "今日头条", "广点通", "快手", "其他", "当日总订单", "昨日总订单", "日同比", "当月累计")

    // 获取I流量当日订单，这里做去重的原因是：在当日数据关联时，由于主表多个媒体，数据会重复
    val iFlowData = todayData.withColumnRenamed("PRODUCT_NAME", "产品名称")
      .select("产品名称", "I流量").distinct()
      .groupBy("产品名称")
      .agg(
        sum("I流量").as("I流量")
      )

    // 合并各媒体数据与I流量数据
    val allData = mediaData.join(iFlowData, Seq("产品名称"), "left").na.fill(0)
      .select("产品名称", "今日头条", "广点通", "快手", "其他", "当日总订单", "昨日总订单", "日同比", "当月累计", "I流量")

    // 计算汇总数据
    val summary = allData.withColumn("产品名称", lit("合计"))
      .groupBy("产品名称")
      .agg(
        sum("今日头条").as("今日头条"),
        sum("广点通").as("广点通"),
        sum("快手").as("快手"),
        sum("其他").as("其他"),
        sum("当日总订单").as("当日总订单"),
        sum("昨日总订单").as("昨日总订单"),
        sum("当月累计").as("当月累计"),
        sum("I流量").as("I流量")
      )
      .withColumn("日同比", getRate(col("当日总订单"), col("昨日总订单")))
      .select("产品名称", "今日头条", "广点通", "快手", "其他", "当日总订单", "昨日总订单", "日同比", "当月累计", "I流量")

    // 关联成本单价
    val result = summary.union(allData)
      .join(
        monthCost.withColumnRenamed("PRODUCT_NAME", "产品名称"),
        Seq("产品名称"), "left")
      .na.fill(0D)
      .withColumn("成本单价(元/单)", col("COST_PRICE").cast("decimal(10,2)"))
      .select("产品名称", "今日头条", "广点通", "快手", "其他", "当日总订单", "昨日总订单", "日同比", "当月累计", "成本单价(元/单)", "I流量")
      .orderBy(col("当日总订单").desc, col("当月累计").desc)

    result
  }

  /**
   * 获取今日数据
   *
   * @param allData
   * @param dataMaxTime
   * @param spark
   * @return
   */
  private def getTodayData(allData: DataFrame, dataMaxTime: String)(implicit spark: SparkSession): DataFrame = {

    val data = allData.filter(col("create_time").geq(DateTimeUtil.getDateString(dataMaxTime)))

    val mediaData = data.groupBy("PRODUCT_NAME", "OG_MEDIA_NAME")
      .agg(countDistinct("sys_order_id").as("当日订单"))

    val iFlowData = data.filter(col("IS_I_FLOW").equalTo(1))
      .groupBy("PRODUCT_NAME")
      .agg(countDistinct("sys_order_id").as("I流量"))

    mediaData.join(iFlowData, Seq("PRODUCT_NAME"), "left").na.fill(0)
  }

  /**
   * 获取昨日数据
   *
   * @param allData
   * @param dataMaxTime
   * @param spark
   * @return
   */
  private def getYesterdayData(allData: DataFrame, dataMaxTime: String)(implicit spark: SparkSession): DataFrame = {

    val startTime = DateTimeUtil.convertDateStr(dataMaxTime, "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd 00:00:00")

    allData
      .filter(col("create_time").between(
        DateTimeUtil.getDateString(startTime, -1, "yyyy-MM-dd 00:00:00"),
        DateTimeUtil.getDateString(dataMaxTime, -1, "yyyy-MM-dd HH:mm:ss")))
      .groupBy("PRODUCT_NAME", "OG_MEDIA_NAME")
      .agg(countDistinct("sys_order_id").as("昨日订单"))
  }

  /**
   * 获取月度数据
   *
   * @param allData
   * @param dataMonthTime
   * @param spark
   * @return
   */
  private def getMonthData(allData: DataFrame, dataMonthTime: String)(implicit spark: SparkSession): DataFrame = {

    allData.filter(col("pt_day").geq(dataMonthTime.replace("-", "")))
      .groupBy("PRODUCT_NAME", "OG_MEDIA_NAME")
      .agg(countDistinct("sys_order_id").as("月累计"))
  }

  /**
   * 加载所有订单数据
   *
   * @param dataMinTime
   * @param spark
   */
  private def getOrderData(dataMinTime: String, nowTime: String)(implicit spark: SparkSession): DataFrame = {

    val order = new ToFlowOrderService().getDF()
      .filter(
        col("pt_day").between(dataMinTime.replace("-", ""), nowTime.replace("-", ""))
          and col("sys_order_status").isin(7, 14, 20, 21, 22))
      .withColumn("OG_PID", com.junbo.dw.scope.salecard.util.basic.regex_first_og_pid(col("URL")))
      .withColumn("OG_PID", when(
        col("OG_PID").isNull
          or col("OG_PID").equalTo("")
          or col("OG_PID").equalTo("undefined"), col("pid")
      )
        .otherwise(col("OG_PID")))
      .select("pt_day", "PRODUCT_NAME", "pid", "sys_order_id", "create_time", "product_code", "OG_PID")
      .withColumn("create_time", date_format(col("create_time"), "yyyy-MM-dd HH:mm:ss"))

    val channel = new ChannelInfoCopyService().getDF()
      .withColumnRenamed("id", "pid")
      .select("pid", "MEDIA_NAME")

    val product = new ToProductService().getDF()
      .filter(col("product_type").equalTo("2"))
      .select("product_code")

    val result = order
      // 关联下单媒体
      .join(channel.select("pid", "MEDIA_NAME"), Seq("pid"))
      // 使用存量产品
      .join(product, Seq("product_code"))
      // 关联溯源渠道
      .join(
        channel.withColumnRenamed("pid", "OG_PID")
          .withColumnRenamed("MEDIA_NAME", "OG_MEDIA_NAME")
          .select("OG_PID", "OG_MEDIA_NAME"),
        Seq("OG_PID"), "left")
      // 媒体分组
      .withColumn("OG_MEDIA_NAME",
        //  今日头条（包含）：头条、星图、巨量
        when(col("OG_MEDIA_NAME").contains("头条") or col("OG_MEDIA_NAME").contains("星图") or col("OG_MEDIA_NAME").contains("巨量千川"), lit("今日头条"))
          //  广点通（包含）：广点通
          .when(col("OG_MEDIA_NAME").contains("广点通"), lit("广点通"))
          //  快手（包含）：快手
          .when(col("OG_MEDIA_NAME").contains("快手"), lit("快手"))
          .otherwise(lit("其他"))
      )
      // 新增I流量下单：下单媒体等于I流量
      .withColumn("IS_I_FLOW", when(col("MEDIA_NAME").equalTo("I流量"), lit(1)).otherwise(lit(0)))
    result
  }

}




