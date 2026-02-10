package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.util.basic.getProductTypeStr
import com.junbo.dw.service.media.guangdiantong.{TdGdtAdCopyService, ToGdtAdService, ToGdtHourlyService}
import com.junbo.dw.service.media.kuaishou.KuaishouHourService
import com.junbo.dw.service.media.toutiao.ToTtAdService
import com.junbo.dw.service.media.toutiao.td.TdTtAdCopyService
import com.junbo.dw.service.salecard.AccountService
import com.junbo.dw.service.salecard.hi.ToutiaoHiReportService
import com.junbo.dw.service.salecard.monitor.TmSalecardFlowNotificationService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.IntegerType
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

/**
 * 酬金组合包订单域消耗告警
 * <p>修改时间:2024-08-28</p>
 * <p>告警群：存量有效订单数时段通报、权益有效订单数时段通报</p>
 */
object ScopeFlowOrderCostNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "组合流量包-酬金组合包订单与消耗告警"
  val leqNum = 1; // 取最新一条
  //hdfs文件路径
  val filePath = "/user/notification/salecard/salecardFlowOrderCost/"
  //linux临时路径
  val localTmpPath = s"/local/tmp/notification/salecard/salecardFlowOrderCost/"
  val maxOrderUDf = udf((EIGHT_ORDER: Int, TWELVE_ORDER: Int, SIXTEEN_ORDER: Int, TWENTY_ORDER: Int, TWENTY_FOUR_ORDER: Int) => {
    val orderList = Array[Int](EIGHT_ORDER, TWELVE_ORDER, SIXTEEN_ORDER, TWENTY_ORDER, TWENTY_FOUR_ORDER)
    orderList.max
  })
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)
  //数据日期
  var today: String = _
  var startDay: String = _
  var sysTimeHour: Int = _

  /**
   * 指定数据归属
   */
  private val DATA_AFFILIATION_NAME = List("能力中心", "运营商-代运营", "骏伯-自播", "直播代播")

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    getDateTime() //更新数据时间

    //   // 订单数据
    val flow0rderInfo = flowOrder()
    val flow0rder = SuccessOrderCnt(flow0rderInfo)

    /**
     * 三大媒体计划维表
     */
    logger.info(s"开始清洗广点通计划")
    val gdtAd = getGdtAd(leqNum)
    logger.info(s"开始清洗头条计划")
    val ttAd = getTtAd(leqNum)
    logger.info(s"开始清洗快手计划")
    val ksAd = getKsAd(leqNum)
    val allAd = gdtAd.unionByName(ttAd).unionByName(ksAd).cache()
    allAd.cache()
    /**
     * 三大媒体消耗
     */
    // 获取头条消耗
    val ttResult = ttReport_20191120(leqNum)
    // 获取广点通消耗
    val gdtResult = getGdxReport(leqNum)
    //获取快手消耗
    val kuaishouResult = getKuaishouReport(leqNum)
    //合并广点通、快手、头条数据
    val allCost = ttResult.unionByName(gdtResult).unionByName(kuaishouResult)
    allCost.cache()
    /**
     * 获取产品对应的订单域消耗
     */
    val result = flowOrderCost(flow0rder: DataFrame, allCost: DataFrame, allAd: DataFrame)
    result.cache()
    val service = new TmSalecardFlowNotificationService()
    insertDF(result, service)



    //分产品推送数据到hdfs
    import spark.implicits._

    val start_day = today.substring(0, 4) + "-" + today.substring(4, 6) + "-01"
    val dList = DateTimeUtil.getDayList(start_day, today.substring(0, 4) + "-" + today.substring(4, 6) + "-" + today.substring(6, 8))
    val dayFillDf = dList.toDF("ST_TM")
      .cache()

    val data = new TmSalecardFlowNotificationService().getDF()
      .filter(col("pt_day").between(start_day.replace("-", ""), today))
      .cache()

    println("================================  卡券产品告警:202408261011001 ==========================================")
    pushData(
      data.filter(
        col("PRODUCT_TYPE_STR").equalTo("卡券")
          and !col("BUSINESS_TYPE_STR").contains("保险业务")
          and !col("product_name").contains("专用链接")
      )
      , dayFillDf, "202408261011001")

    println("================================  组合包产品告警:202207271505001 ========================================")
    pushData(data.filter(col("PRODUCT_TYPE_STR").isin("组合包", "")), dayFillDf, "202207271505001")

    data.unpersist()
    result.unpersist()
    allAd.unpersist()
    allCost.unpersist()
  }

  /**
   * 获取组合包各时段的成功订单数和消耗
   *
   * @param flow0rder
   * @param allCost
   * @param allAd
   * @return
   */
  def flowOrderCost(flow0rder: DataFrame, allCost: DataFrame, allAd: DataFrame): DataFrame = {
    //因同个PID下存在多个产品，关联时会导致数据重复，所以需要计算PID总订单与PID总消耗得出消耗单价，根据产品对应订单数摊分消耗
    val splitOrder = flow0rder.groupBy("ST_TM", "PID")
      .agg(sum("effect_cnt").as("effect_cnt"))
      .select("ST_TM", "PID", "effect_cnt")

    //计算订单消耗单价
    val cost = allCost.join(allAd
      .withColumn("PID", regexp_extract(col("url"), "[&|#|$|\\?]pid=(.+?)(&|#|$|\\?)", 1))
      .select("AD_ID", "PID").distinct()
      , Seq("AD_ID"), "left")
      .groupBy("ST_TM", "PID")
      .agg(
        sum(when(col("HOUR").lt(8), col("stat_cost")).otherwise(0)).cast("decimal(10,2)").as("EIGHT_COST"),
        sum(when(col("HOUR").lt(12), col("stat_cost")).otherwise(0)).cast("decimal(10,2)").as("TWELVE_COST"),
        sum(when(col("HOUR").lt(16), col("stat_cost")).otherwise(0)).cast("decimal(10,2)").as("SIXTEEN_COST"),
        sum(when(col("HOUR").lt(20), col("stat_cost")).otherwise(0)).cast("decimal(10,2)").as("TWENTY_COST"),
        sum(when(col("HOUR").lt(24), col("stat_cost")).otherwise(0)).cast("decimal(10,2)").as("TWENTY_FOUR_COST")
      )
      .join(splitOrder, Seq("ST_TM", "PID"), "right")
      .na.fill(0)
      .withColumn("SINGLE_EIGHT_COST", col("EIGHT_COST") / col("effect_cnt"))
      .withColumn("SINGLE_TWELVE_COST", col("TWELVE_COST") / col("effect_cnt"))
      .withColumn("SINGLE_SIXTEEN_COST", col("SIXTEEN_COST") / col("effect_cnt"))
      .withColumn("SINGLE_TWENTY_COST", col("TWENTY_COST") / col("effect_cnt"))
      .withColumn("SINGLE_TWENTY_FOUR_COST", col("TWENTY_FOUR_COST") / col("effect_cnt"))


    //组合包消耗数据
    val order = flow0rder
      .groupBy("ST_TM", "PRODUCT_NAME", "PRODUCT_TYPE_STR", "BUSINESS_TYPE_STR", "PID")
      .agg(
        sum(when(col("HOUR").lt(8), col("effect_cnt")).otherwise(0)).as("EIGHT_ORDER"),
        sum(when(col("HOUR").lt(12), col("effect_cnt")).otherwise(0)).as("TWELVE_ORDER"),
        sum(when(col("HOUR").lt(16), col("effect_cnt")).otherwise(0)).as("SIXTEEN_ORDER"),
        sum(when(col("HOUR").lt(20), col("effect_cnt")).otherwise(0)).as("TWENTY_ORDER"),
        sum(when(col("HOUR").lt(24), col("effect_cnt")).otherwise(0)).as("TWENTY_FOUR_ORDER")
      )

    //返乘订单得到拆分后消耗
    val result = order.join(cost, Seq("ST_TM", "PID"), "left")
      .na.fill(0)
      .withColumn("EIGHT_COST", col("SINGLE_EIGHT_COST") * col("EIGHT_ORDER"))
      .withColumn("TWELVE_COST", col("SINGLE_TWELVE_COST") * col("TWELVE_ORDER"))
      .withColumn("SIXTEEN_COST", col("SINGLE_SIXTEEN_COST") * col("SIXTEEN_ORDER"))
      .withColumn("TWENTY_COST", col("SINGLE_TWENTY_COST") * col("TWENTY_ORDER"))
      .withColumn("TWENTY_FOUR_COST", col("SINGLE_TWENTY_FOUR_COST") * col("TWENTY_FOUR_ORDER"))
      .withColumn("pt_day", date_format(col("ST_TM"), "yyyyMMdd"))


    result
  }

  /**
   * 获取组合包成功下单数
   *
   * @param spark
   * @return
   */
  def flowOrder()(implicit spark: SparkSession): DataFrame = {
    // 查询产品
    val prodDF = spark.read.table("td_salecard_product_wide_table")
      .withColumnRenamed("operator_name", "uppder_operator_name")
      .select("PRODUCT_CODE", "uppder_operator_name", "product_type", "business_type_str").distinct()

    //    val account = new AccountService().getDF()
    //      .filter(col("DATA_AFFILIATION_NAME").isin(this.DATA_AFFILIATION_NAME: _*))
    //      .select("ACCOUNT_ID", "DATA_AFFILIATION_NAME")
    //      .distinct()

    // 获取酬金对应关系表，拿到产品对应媒体
    val winChannel = Window.partitionBy("pid").orderBy(desc("create_time_channel"))
    val channel = spark.read.table("td_channel_info_wide_table")
      .withColumn("ORIGINAL_MEDIA_NAME", col("MEDIA_NAME"))
      .withColumnRenamed("channel", "PID")
      .withColumn("rn", row_number().over(winChannel))
      .filter(col("rn").equalTo(1))
      .filter(!col("media_name").contains("网易云音乐"))
      .select("MEDIA_NAME", "PID", "ACCOUNT_ID")
    //    val productList = List("【抖音】湖南移动视频彩铃PLUS（首惠）", "广州联通-30元6GB视频会员", "安徽移动19.9随心选铂金会员", "破解沃阅读15元爱听尊享会员包（编码一）", "沃阅读-15元爱听尊享会员包（编码一）", "广州联通-25元畅享钻石月会员")
    //    val filterStatusList = List(7)
    val orderDF = spark.read.table("ds1152_flow_order_info")
      .filter(col("pt_day").between(startDay, today))
      .withColumn("PID", regexp_extract(col("url"), "[&|#|$|\\?]pid=(.+?)(&|#|$|\\?)", 1))
      .join(channel, Seq("pid"))
      .join(prodDF, Seq("PRODUCT_CODE"))
      .withColumn("ST_TM", date_format(col("create_time"), "yyyy-MM-dd"))
      .withColumn("HOUR", date_format(col("create_time"), "HH"))

    // 根据账号，指定数据归属订单
    //      .join(account, Seq("ACCOUNT_ID"))

    //      .groupBy("ST_TM", "HOUR", "PRODUCT_NAME", "PID")
    //      .agg(
    //        countDistinct("sys_order_id").as("fill_cnt"),
    //        countDistinct(
    //          when((col("sys_order_status").isin(7) and col("uppder_operator_name").notEqual("悠然-卡券"))
    //            or
    //            (col("sys_order_status_STR").isin("下单成功", "退订订单", "已签约已支付", "已解约已支付")
    //              and (col("uppder_operator_name").contains("卡券")
    //              or col("product_name").contains("骏爵-8.8元惠生活省钱包")))
    //            or (col("sys_order_status_STR").equalTo("已退款") and (!col("order_code").contains("CC") or col("order_code").isNull))
    //            , col("sys_order_id"))
    //            .otherwise(null)
    //        ).as("effect_cnt")
    //      )
    orderDF
  }

  def SuccessOrderCnt(order: DataFrame): DataFrame = {
    val filterCCOrder = (when(col("order_code").equalTo("") or col("order_code").isNull, lit("")).otherwise(col("order_code"))).contains("CC")
    order
      .withColumn("PRODUCT_TYPE_STR", getProductTypeStr(col("PRODUCT_TYPE")))
      .groupBy("ST_TM", "HOUR", "PRODUCT_NAME", "PID", "PRODUCT_TYPE_STR", "BUSINESS_TYPE_STR")
      .agg(
        sum(when(col("sys_order_status").isin(7, 20, 21), 1).otherwise(0)).as("order_cnt1"),
        sum(when((col("sys_order_status").isin(14) or col("complaint_status").equalTo(20) and !col("sys_order_status").isin(22)) and !filterCCOrder, 1).otherwise(0)).as("order_cnt2"),
        sum(when(col("sys_order_status").isin(22) and !filterCCOrder, 1).otherwise(0)).as("order_cnt3"),
        sum(when(col("sys_order_status").isin(7, 14, 20, 21), 1).otherwise(0)).as("order_cnt4")
      )
      .withColumn("ORDER_CNT_KQ", col("order_cnt1") + col("order_cnt2") + col("order_cnt3")) //卡券下单成功
      .withColumn("EFFECT_CNT", when(col("PRODUCT_TYPE_STR").equalTo("卡券"), col("ORDER_CNT_KQ"))
        .when(col("PRODUCT_TYPE_STR").equalTo("组合包"), col("order_cnt4"))
        .otherwise(0)
      )
      .select("ST_TM", "HOUR", "PRODUCT_NAME", "PID", "PRODUCT_TYPE_STR", "BUSINESS_TYPE_STR", "EFFECT_CNT")
  }

  /**
   * 将不同产品写入hdfs
   *
   * @param spark
   */
  def pushData(data: DataFrame, dayFillDf: DataFrame, monitorId: String)(implicit spark: SparkSession) = {
    println("+++++++ 告警链接：" + notifyUrl + " +++++++++")
    val productNameList: Array[String] = data.select("product_name").distinct().rdd.map(r => r(0).toString).collect()
    for (productName <- productNameList) {
      println("产品名称==================>", productName)
      val alarmResultDf = productNameData(data: DataFrame, dayFillDf: DataFrame, productName: String, today, sysTimeHour)
      val textBodyMap = Map("monitorId" -> monitorId, "title" -> productName)
      if (alarmResultDf != null) {
        val hdfsFilePath = filePath + productName
        println("通报的产品名称hdfs地址", hdfsFilePath)
        alarmResultDf.orderBy(desc("ST_TM")).show(false)
        alarmResultDf.coalesce(1).orderBy(desc("ST_TM")).write.option("header", true).mode("overwrite").csv(hdfsFilePath)
        val response = cmsNotification(notifyUrl, hdfsFilePath, localTmpPath, textBodyMap)
        println(response)
        Thread.sleep(6000)
      }
    }

    logger.info("通报csv文件写入hdfs完毕！")
  }

  def productNameData(data: DataFrame, dayFillDf: DataFrame, product_name: String, today: String, sysTimeHour: Integer): DataFrame = {
    var alarmResultDf: DataFrame = null
    //三天前
    val lastThreeDay = DateTimeUtil.getDateString(today, -3, "yyyyMMdd")

    val aggData = data.filter(col("product_name").isin(product_name))
      .groupBy("ST_TM", "pt_day")
      .agg(
        sum("EIGHT_ORDER").cast(IntegerType).as("EIGHT_ORDER"),
        sum("EIGHT_COST").as("EIGHT_COST"),
        sum("TWELVE_ORDER").cast(IntegerType).as("TWELVE_ORDER"),
        sum("TWELVE_COST").as("TWELVE_COST"),
        sum("SIXTEEN_ORDER").cast(IntegerType).as("SIXTEEN_ORDER"),
        sum("SIXTEEN_COST").as("SIXTEEN_COST"),
        sum("TWENTY_ORDER").cast(IntegerType).as("TWENTY_ORDER"),
        sum("TWENTY_COST") as ("TWENTY_COST"),
        sum("TWENTY_FOUR_ORDER").cast(IntegerType).as("TWENTY_FOUR_ORDER"),
        sum("TWENTY_FOUR_COST").as("TWENTY_FOUR_COST")
      )
    val lastThreeDayDf = aggData.filter(col("pt_day").geq(lastThreeDay) and col("TWENTY_FOUR_ORDER").gt(0))
    //近三天的24点订单数不连续为0则开启告警
    if (lastThreeDayDf.count() > 0) {
      //如果当前时间为2022-08-25 08，那么在日期2022-08-25中只有EIGHT_ORDER，EIGHT_COST有值，其他时段为空
      val alarmDF = aggData
        .withColumn("EIGHT_ORDER", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(8), 0).otherwise(col("EIGHT_ORDER")))
        .withColumn("EIGHT_COST", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(8), 0).otherwise(col("EIGHT_COST")))
        .withColumn("TWELVE_ORDER", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(12), 0).otherwise(col("TWELVE_ORDER")))
        .withColumn("TWELVE_COST", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(12), 0).otherwise(col("TWELVE_COST")))
        .withColumn("SIXTEEN_ORDER", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(16), 0).otherwise(col("SIXTEEN_ORDER")))
        .withColumn("SIXTEEN_COST", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(16), 0).otherwise(col("SIXTEEN_COST")))
        .withColumn("TWENTY_ORDER", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(20), 0).otherwise(col("TWENTY_ORDER")))
        .withColumn("TWENTY_COST", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(20), 0).otherwise(col("TWENTY_COST")))
        .withColumn("TWENTY_FOUR_ORDER", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(24), 0).otherwise(col("TWENTY_FOUR_ORDER")))
        .withColumn("TWENTY_FOUR_COST", when(col("pt_day").equalTo(today) and lit(sysTimeHour).lt(24), 0).otherwise(col("TWENTY_FOUR_COST")))

        .withColumn("EIGHT_COST", when(col("EIGHT_ORDER").equalTo(0), col("EIGHT_COST")).otherwise(col("EIGHT_COST") / col("EIGHT_ORDER")))
        .withColumn("TWELVE_COST", when(col("TWELVE_ORDER").equalTo(0), col("TWELVE_COST")).otherwise(col("TWELVE_COST") / col("TWELVE_ORDER")))
        .withColumn("SIXTEEN_COST", when(col("SIXTEEN_ORDER").equalTo(0), col("SIXTEEN_COST")).otherwise(col("SIXTEEN_COST") / col("SIXTEEN_ORDER")))
        .withColumn("TWENTY_COST", when(col("TWENTY_ORDER").equalTo(0), col("TWENTY_COST")).otherwise(col("TWENTY_COST") / col("TWENTY_ORDER")))
        .withColumn("TWENTY_FOUR_COST", when(col("TWENTY_FOUR_ORDER").equalTo(0), col("TWENTY_FOUR_COST")).otherwise(col("TWENTY_FOUR_COST") / col("TWENTY_FOUR_ORDER")))
        .withColumn("EIGHT_COST", concat(col("EIGHT_COST").cast(IntegerType), lit("元")))
        .withColumn("TWELVE_COST", concat(col("TWELVE_COST").cast(IntegerType), lit("元")))
        .withColumn("SIXTEEN_COST", concat(col("SIXTEEN_COST").cast(IntegerType), lit("元")))
        .withColumn("TWENTY_COST", concat(col("TWENTY_COST").cast(IntegerType), lit("元")))
        .withColumn("TWENTY_FOUR_COST", concat(col("TWENTY_FOUR_COST").cast(IntegerType), lit("元")))
      //补充缺失的日期，并把下单数填充为0
      val result = dayFillDf.join(alarmDF, Seq("ST_TM"), "left").na.fill(0).na.fill("0元")
        //填充总订单量列和总消耗
        .withColumn("ALL_ORDER", maxOrderUDf(col("EIGHT_ORDER"), col("TWELVE_ORDER"), col("SIXTEEN_ORDER"), col("TWENTY_ORDER"), col("TWENTY_FOUR_ORDER")))
        .select("ST_TM", "EIGHT_ORDER", "EIGHT_COST", "TWELVE_ORDER", "TWELVE_COST", "SIXTEEN_ORDER", "SIXTEEN_COST", "TWENTY_ORDER", "TWENTY_COST", "TWENTY_FOUR_ORDER", "TWENTY_FOUR_COST", "ALL_ORDER")
      val allDayDF = result
        .agg(
          sum("EIGHT_ORDER").as("EIGHT_ORDER"),
          sum("TWELVE_ORDER").as("TWELVE_ORDER"),
          sum("SIXTEEN_ORDER").as("SIXTEEN_ORDER"),
          sum("TWENTY_ORDER").as("TWENTY_ORDER"),
          sum("TWENTY_FOUR_ORDER").as("TWENTY_FOUR_ORDER"),
          sum("ALL_ORDER").as("ALL_ORDER")
        )
        .withColumn("ST_TM", lit("合计/月"))
        .withColumn("EIGHT_COST", lit("/"))
        .withColumn("TWELVE_COST", lit("/"))
        .withColumn("SIXTEEN_COST", lit("/"))
        .withColumn("TWENTY_COST", lit("/"))
        .withColumn("TWENTY_FOUR_COST", lit("/"))
        .select("ST_TM", "EIGHT_ORDER", "EIGHT_COST", "TWELVE_ORDER", "TWELVE_COST", "SIXTEEN_ORDER", "SIXTEEN_COST", "TWENTY_ORDER", "TWENTY_COST", "TWENTY_FOUR_ORDER", "TWENTY_FOUR_COST", "ALL_ORDER")
      alarmResultDf = allDayDF.unionByName(result)
    }
    alarmResultDf
  }

  /**
   * 清理头条2019-11-19号之后的消耗数据
   *
   */
  private def ttReport_20191120(leqNum: Int)(implicit env: SparkSession): DataFrame = {
    val ttReportOrder = Window.partitionBy("stat_datetime", "ad_id", "advertiser_id").orderBy(col("spider_time").desc)
    val toutiaoHiReportService = new ToutiaoHiReportService
    val ttReport = toutiaoHiReportService.getDF()
      .filter(col("pt_day").between(startDay, today))
      .filter(
        col("day_type").equalTo(2) // 取报表类型为小时的数据
          and col("object").equalTo(3) // 广告计划
      )
      .select("stat_datetime", "ad_id", "advertiser_id", "cost", "spider_time", "convert", "show", "click")
      .withColumn("rn", row_number().over(ttReportOrder))
      .filter(col("rn").leq(leqNum))
      .withColumn("ST_TM", col("stat_datetime").substr(1, 10))
      .withColumn("HOUR", date_format(col("stat_datetime"), "HH"))
      .withColumnRenamed("ad_id", "AD_ID")
      .withColumnRenamed("advertiser_id", "ACCOUNT_ID")
      .withColumnRenamed("cost", "STAT_COST")
      .withColumnRenamed("show", "SHOW_CNT")
      .withColumnRenamed("convert", "CONVERT_CNT")
      .withColumnRenamed("click", "CLICK_CNT")
      .drop("spider_time", "rn", "stat_datetime")

    // 合并汇总头条消耗数据
    ttReport
      .groupBy("ST_TM", "HOUR", "AD_ID")
      .agg(sum("STAT_COST").as("STAT_COST"),
        sum("SHOW_CNT").as("SHOW_CNT"),
        sum("CONVERT_CNT").as("CONVERT_CNT"),
        sum("CLICK_CNT").as("CLICK_CNT"))
      .select("ST_TM", "HOUR", "STAT_COST", "AD_ID", "SHOW_CNT", "CONVERT_CNT", "CLICK_CNT")
  }

  /**
   * 获取广点通消耗数据
   *
   * @param account 媒体账号
   * @param leqNum  最小取值数
   * @return 广点通消耗数据
   *         2020年3月05日加入account_type字段，3为广点通核代，故此时间以后均获取核代数据，此前数据请注释account_type那行手工补
   */
  private def getGdxReport(leqNum: Int)(implicit env: SparkSession): DataFrame = {

    // 获取广点通消耗
    val getGdtCost = udf((stat_cost: Float) => {
      stat_cost / 100
    })

    val gdtReportOrder = Window.partitionBy("date", "hour", "ad_id", "account_id").orderBy(col("spider_time").desc)
    // 获取广点通广告计划报表
    val gdtHourReportService = new ToGdtHourlyService
    val gdtReport = gdtHourReportService.getDF()
      .filter(col("pt_day").between(startDay, today)
        and col("level").equalTo("REPORT_LEVEL_AD")
      )
      .select("date", "hour", "ad_id", "cost", "spider_time", "account_type", "account_id", "view_count", "valid_click_count", "web_page_reservation_count")
      .withColumn("rn", row_number().over(gdtReportOrder))
      .filter(col("rn").leq(leqNum))
      .withColumnRenamed("date", "ST_TM")
      .withColumnRenamed("hour", "HOUR")
      .withColumnRenamed("ad_id", "AD_ID")
      .withColumnRenamed("account_id", "ACCOUNT_ID")
      .withColumnRenamed("view_count", "SHOW_CNT")
      .withColumnRenamed("valid_click_count", "CLICK_CNT")
      .withColumnRenamed("web_page_reservation_count", "CONVERT_CNT")
      .withColumn("STAT_COST", getGdtCost(col("cost")))

    // 合并汇总广点通消耗数据
    gdtReport
      .groupBy("ST_TM", "HOUR", "AD_ID")
      .agg(sum("STAT_COST").as("STAT_COST"),
        sum("SHOW_CNT").as("SHOW_CNT"),
        sum("CONVERT_CNT").as("CONVERT_CNT"),
        sum("CLICK_CNT").as("CLICK_CNT"))
      .select("ST_TM", "HOUR", "STAT_COST", "AD_ID", "SHOW_CNT", "CONVERT_CNT", "CLICK_CNT")
  }


  /**
   * 获取快手消耗数据
   *
   * @param account 媒体账号
   * @param leqNum  最小取值数
   * @return 快手消耗数据
   */
  private def getKuaishouReport(leqNum: Int)(implicit env: SparkSession): DataFrame = {
    val kuaishouReportOrder = Window.partitionBy("ST_TM", "HOUR", "AD_ID").orderBy(col("spider_time").desc)
    // 获取快手日报表
    val kuaishouDailyService = new KuaishouHourService
    val kuaishouReport = kuaishouDailyService.getDF()
      .drop("account_id")
      .filter(col("pt_day").between(startDay, today)
        and col("day_type").equalTo(2) //小时维度
        and col("object").equalTo(3) //计划级别
      )
      .withColumnRenamed("stat_date", "ST_TM")
      .withColumnRenamed("stat_hour", "HOUR")
      .withColumnRenamed("unit_id", "AD_ID")
      .withColumnRenamed("charge", "STAT_COST")
      .withColumnRenamed("advertiser_id", "ACCOUNT_ID")
      .withColumnRenamed("show", "SHOW_CNT")
      .withColumnRenamed("photo_click", "CLICK_CNT")
      .withColumnRenamed("submit", "CONVERT_CNT")
      .select("ST_TM", "HOUR", "AD_ID", "STAT_COST", "spider_time", "ACCOUNT_ID", "SHOW_CNT", "CLICK_CNT", "CONVERT_CNT")
      .withColumn("rn", row_number().over(kuaishouReportOrder))
      .filter(col("rn").leq(leqNum))
      .drop("spider_time", "rn")

    // 合并汇总快手消耗数据
    kuaishouReport
      .groupBy("ST_TM", "HOUR", "AD_ID")
      .agg(sum("STAT_COST").as("STAT_COST"),
        sum("SHOW_CNT").as("SHOW_CNT"),
        sum("CONVERT_CNT").as("CONVERT_CNT"),
        sum("CLICK_CNT").as("CLICK_CNT"))
      .select("ST_TM", "HOUR", "STAT_COST", "AD_ID", "SHOW_CNT", "CONVERT_CNT", "CLICK_CNT")
  }


  private def getGdtAd(leqNum: Int)(implicit spark: SparkSession): DataFrame = {
    val adsDf = new ToGdtAdService().getDF()
      .filter(col("pt_day").between(startDay, today))
      .withColumn("PAGE_SPEC", get_json_object(col("adcreative"), "$.page_spec"))
      .withColumn("PAGE_ID", get_json_object(col("PAGE_SPEC"), "$.page_id"))
      .withColumn("URL", get_json_object(col("PAGE_SPEC"), "$.page_url"))
      .withColumn("ADCREATIVE_ID", get_json_object(col("adcreative"), "$.adcreative_id"))
      .select("ad_id", "URL", "ADCREATIVE_ID", "PAGE_ID")
      .distinct

    val newResult = adsDf
      .filter(col("URL").isNotNull)
      .select("AD_ID", "URL")
      .distinct()

    val gdtAdCopyService = new TdGdtAdCopyService().getDF()
      .select("AD_ID", "URL")
    val window = Window.partitionBy("AD_ID").orderBy(col("URL").desc)
    val result = newResult.unionByName(gdtAdCopyService)
      .withColumn("rn", row_number().over(window))
      .filter(col("rn").equalTo(leqNum))
      .drop("rn")
    result
  }

  private def getTtAd(leqNum: Int)(implicit spark: SparkSession): DataFrame = {
    val tdTtAdCopyService = new TdTtAdCopyService
    val ttAdDf = tdTtAdCopyService.getDF()
      .drop("pricing")
      .withColumn("SPIDER_TIME", lit("1970-01-01 00:00:00"))
      .select("AD_ID", "URL", "BID_AMOUNT", "DEEP_BID_TYPE", "STATUS", "AD_CREATE_TIME", "AD_NAME", "SPIDER_TIME")

    val toTtAdService = new ToTtAdService
    val window = Window.partitionBy("ad_id").orderBy(col("spider_time").desc)
    val newAdDf = toTtAdService.getDF()
      .filter(col("pt_day").between(startDay, today))
      .withColumn("rn", row_number().over(window))
      .filter(col("rn").equalTo(leqNum))
      .withColumnRenamed("EXTERNAL_URL", "URL")
      .withColumnRenamed("BID", "BID_AMOUNT")
      .withColumnRenamed("NAME", "AD_NAME")
      .withColumn("BID_AMOUNT", when(col("cpa_bid").gt(col("BID_AMOUNT")), col("cpa_bid")).otherwise(col("BID_AMOUNT")))
      .select("AD_ID", "URL", "BID_AMOUNT", "DEEP_BID_TYPE", "STATUS", "AD_CREATE_TIME", "AD_NAME", "SPIDER_TIME")

    val result = ttAdDf.unionByName(newAdDf)
      .withColumn("rn", row_number().over(window))
      .filter(col("rn").equalTo(leqNum))
      .select("AD_ID", "URL")

    result
  }

  private def getKsAd(leqNum: Int)(implicit spark: SparkSession): DataFrame = {
    val window = Window.partitionBy("unit_id").orderBy(col("spider_time").desc)

    spark.read.table("beacon_api_kuaishou_unit")
      .filter(col("pt_day").between(startDay, today))
      .withColumn("rn", row_number().over(window))
      .filter(col("rn").equalTo(leqNum))
      .withColumnRenamed("unit_id", "ad_id")
      .select("AD_ID", "URL")
  }

  def getDateTime() = {
    val sysTime = DateTimeUtil.getDateStr("yyyyMMddHHmm", 0)
    sysTimeHour = DateTimeUtil.getDateStr("HH", 0).toInt

    if (sysTime.substring(8, 12) < "0300") {
      this.today = DateTimeUtil.getDateStr("yyyyMMdd", -1)
      this.startDay = today
      sysTimeHour = 24
    } else {
      this.today = DateTimeUtil.getDateStr("yyyyMMdd")
      this.startDay = paramStartTimeString.replace("-", "")
    }
    println("sysTime", sysTime)
    println("startDay", startDay)
    println("today", today)
  }
}
