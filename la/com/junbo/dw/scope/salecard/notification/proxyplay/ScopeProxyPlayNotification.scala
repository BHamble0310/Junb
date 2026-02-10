package com.junbo.dw.scope.salecard.notification.proxyplay

import com.fasterxml.jackson.annotation.JsonProperty
import com.junbo.dw.analytics.util.{DateTimeUtil, HttpUtil}
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object ScopeProxyPlayNotification extends AppBase {

  /**
   * 应用名称
   */
  override val appName: String = "酬金-号卡代播告警-MCN"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)
  /**
   * 监控规则API地址
   */
  private val monitorRuleApiUrl = "https://cms-admin.jetmobo.com/api/lifeCycle/monitorRule"

  /**
   * 任务监控Id
   */
  private val taskMonitorId: Long = 202206081455001L
  /**
   * 任务HDFS保存地址
   */
  private val taskHDFSPath: String = "/user/wuj/notification/mcn/task"
  /**
   * 毛利监控Id
   */
  private val profitMonitorId: Long = 202206081455002L
  /**
   * 毛利HDFS保存地址
   */
  private val profitHDFSPath: String = "/user/wuj/notification/mcn/profit"
  /**
   * 激活率监控Id
   */
  private val activeRateMonitorId: Long = 202206081455003L
  /**
   * 激活率HDFS保存地址
   */
  private val activeRateHDFSPath: String = "/user/wuj/notification/mcn/activeRate"
  /**
   * PVR监控Id
   */
  private val pvrMonitorId: Long = 202206081455004L
  /**
   * PVR HDFS保存地址
   */
  private val pvrHDFSPath: String = "/user/wuj/notification/mcn/pvr"
  /**
   * 达人场观监控Id
   */
  private val viewMonitorId: Long = 202206141712001L
  /**
   * 达人场观HDFS保存地址
   */
  private val viewHDFSPath: String = "/user/wuj/notification/mcn/view"

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    logger.info("step 1 获取预警规则")
    val alarmStrategyConfig = getRule()

    // 获取监控数据
    logger.info("step 2 获取监控数据")
    val result = getData()
    result.cache()

    logger.info("step 3 循环处理监控数据")
    alarmStrategyConfig.foreach(config => {

      if (config.monitorId.equals(this.profitMonitorId)) {
        logger.info("step 3... 达人毛利值提醒")
        handleProfit(result, config)
      }

      if (config.monitorId.equals(this.activeRateMonitorId)) {
        logger.info("step 3... 达人激活率提醒")
        handleActiveRate(result, config)
      }

      if (config.monitorId.equals(this.pvrMonitorId)) {
        logger.info("step 3... 达人PVR提醒")
        handlePVR(result, config)
      }

      if (config.monitorId.equals(this.taskMonitorId)) {
        logger.info("step 4... 达人任务提醒")
        handleTask(config)
      }

      if (config.monitorId.equals(this.viewMonitorId)) {
        logger.info("step 5... 达人观场提醒")
        handleView(config)
      }
    })

    result.unpersist()
    logger.info("完成代播钉钉预警")
  }

  /**
   * 发送告警
   *
   * @param dataDF
   * @param monitorId
   * @param title
   * @param spark
   */
  def sendNotification(dataDF: DataFrame, monitorId: String, title: String)(implicit spark: SparkSession) = {

    val date = DateTimeUtil.getDateStr("yyyyMMdd")
    // 结果数据csv路径
    val resultCsvPath = s"/user/wuj-saleCard/mcn/" + date + "/"
    // 本地临时路径
    val localTmpPath = s"/tmp/wuj-saleCard/csv/mcn/" + date + "/"
    // 生成结果数据csv文件
    dataDF.coalesce(1).write.option("header", "true").mode("overwrite").csv(resultCsvPath)

    val map = Map("monitorId" -> monitorId, "title" -> title)
    val upload = cmsNotification(notifyUrl, resultCsvPath, localTmpPath, map)
    logger.info(s"上传结果[${upload}]")
  }

  /**
   * 处理达人观场提醒
   *
   * @param config
   * @param spark
   */
  def handleView(config: AlarmStrategyConfig)(implicit spark: SparkSession): Unit = {

    val yData = spark.read.table("TM_ANALYSTS_MCN_CONTRAST_DATA")
      .filter(col("pt_day").equalTo(DateTimeUtil.getDateStr("yyyyMMdd", -1)))
      .filter(col("EFFECTIVE_CNT").gt(0))
      .select("anchor_uid", "anchor_name", "PROD_TYPE", "y_live_cnt", "y_total_view_people")
      .withColumnRenamed("anchor_name", "anchorName")
      .withColumnRenamed("anchor_uid", "anchorUId")
      .withColumnRenamed("PROD_TYPE", "prodType")
      .withColumnRenamed("y_live_cnt", "yLiveCnt")
      .withColumnRenamed("y_total_view_people", "yTotalViewPeople")

    val oData = spark.read.table("TM_ANALYSTS_MCN_CONTRAST_DATA")
      .filter(col("pt_day").equalTo(DateTimeUtil.getDateStr("yyyyMMdd", -2)))
      .filter(col("EFFECTIVE_CNT").gt(0))
      .select("anchor_uid", "anchor_name", "PROD_TYPE", "y_live_cnt", "y_total_view_people")
      .withColumnRenamed("anchor_name", "anchorName")
      .withColumnRenamed("anchor_uid", "anchorUId")
      .withColumnRenamed("PROD_TYPE", "prodType")
      .withColumnRenamed("y_live_cnt", "oLiveCnt")
      .withColumnRenamed("y_total_view_people", "oTotalViewPeople")

    val result = oData.join(yData, Seq("anchorName", "anchorUId", "prodType"), "left")
      .na.fill(0)
      .filter(col("yTotalViewPeople").gt(1) or col("oTotalViewPeople").gt(1))
      .withColumn("range", when(col("yTotalViewPeople").leq(0), lit(0))
        .otherwise((col("yTotalViewPeople") - col("oTotalViewPeople")) / col("oTotalViewPeople") * 100))
      .withColumn("range", col("range").cast("decimal(10,2)"))
      .select("anchorName", "anchorUId", "prodType", "yLiveCnt", "yTotalViewPeople", "oLiveCnt", "oTotalViewPeople", "range")
      .orderBy(col("yTotalViewPeople").desc)

    result.cache()
    result.show(false)

    sendNotification(result, this.viewMonitorId.toString, "达人观场提醒")
    result.unpersist()
  }

  /**
   * 处理任务
   *
   * @param config
   * @param spark
   */
  def handleTask(config: AlarmStrategyConfig)(implicit spark: SparkSession): Unit = {

    val today = DateTimeUtil.getDateStr("yyyyMMdd", -1)

    val result = spark.read.table("TM_ANALYSTS_MCN_MEDIA_DATA")
      .filter(col("pt_day").equalTo(today))
      .withColumn("taskCreateTime", date_format(col("CREATE_TIME"), "yyyy-MM-dd"))
      .groupBy("clean_anchor_name", "anchor_uid", "taskCreateTime", "task_id", "demand_name")
      .agg(sum("ji_suan_cost").as("cost"))
      .withColumnRenamed("clean_anchor_name", "anchorName")
      .withColumnRenamed("anchor_uid", "anchorUId")
      .withColumnRenamed("demand_name", "taskName")
      .withColumnRenamed("task_id", "taskId")
      .withColumn("taskEndTime", lit("-"))
      .withColumn("cost", col("cost").cast("decimal(10,2)"))
      .select("anchorName", "anchorUId", "taskName", "taskId", "taskCreateTime", "taskEndTime", "cost")
      .orderBy(col("cost").desc)

    result.cache()
    result.show(false)

    sendNotification(result, this.taskMonitorId.toString, "达人任务")
    result.unpersist()
  }

  /**
   * 处理PVR
   *
   * @param data
   * @param config
   * @param spark
   */
  def handlePVR(data: DataFrame, config: AlarmStrategyConfig)(implicit spark: SparkSession): Unit = {

    val day30 = DateTimeUtil.getDateStr("yyyyMMdd", -31)
    val day7 = DateTimeUtil.getDateStr("yyyyMMdd", -8)
    val endDay = DateTimeUtil.getDateStr("yyyyMMdd", -1)
    println("开始时间：" + day30 + "，结束时间：" + endDay)

    val getPvrRate = udf((activeRate: String) => {
      activeRate + "%"
    })

    // 获取数据源
    val data = spark.read.table("TM_ANALYSTS_MCN_CONTRAST_DATA")
      .filter(col("pt_day").between(day30, endDay))
      .withColumnRenamed("anchor_name", "anchorName")
      .withColumnRenamed("anchor_uid", "anchorUId")
      .withColumnRenamed("PROD_TYPE", "prodType")
      .select("anchorName", "anchorUId", "prodType", "ORDER_CNT", "y_total_view_people")

    // 获取昨日需告警数据
    val dataYesterday = data.filter(col("pt_day").equalTo(endDay))
      .groupBy("anchorName", "anchorUId", "prodType")
      .agg(
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("y_total_view_people").as("y_total_view_people")
      )
      //      .withColumn("PVR", getPvrRate((col("ORDER_CNT") / col("y_total_view_people") * 100).cast("decimal(10,2)")))
      .withColumn("PVR", col("ORDER_CNT") / col("y_total_view_people"))

    // 获取7日内pvr参考值
    val contrastPvrDay7 = data.filter(col("pt_day").between(day7, endDay))
      .groupBy("anchorName", "anchorUId", "prodType")
      .agg(
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("y_total_view_people").as("y_total_view_people")
      )
      //      .withColumn("contrastPvr", getPvrRate((col("ORDER_CNT") / col("y_total_view_people") * 100).cast("decimal(10,2)")))
      .withColumn("contrastPvr", col("ORDER_CNT") / col("y_total_view_people"))
      .drop("ORDER_CNT", "y_total_view_people")

    // 获取30日内pvr参考值
    val contrastPvrDay30 = data.filter(col("pt_day").between(day30, endDay))
      .groupBy("anchorName", "anchorUId", "prodType")
      .agg(
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("y_total_view_people").as("y_total_view_people")
      )
      .withColumn("contrastPvr", col("ORDER_CNT") / col("y_total_view_people"))
      .drop("ORDER_CNT", "y_total_view_people")
      .join(contrastPvrDay7, Seq("anchorName", "anchorUId", "prodType"), "left_anti")

    // 合并pvr参考值数据
    val contrastPvrData = contrastPvrDay7.union(contrastPvrDay30)

    // 获取pvr绝对值
    val getAbsolutePvr = udf((pvr: Double, contrastPvr: Double) => {
      ((contrastPvr - pvr) / contrastPvr).abs
    })

    val result = dataYesterday.join(contrastPvrData, Seq("anchorName", "anchorUId", "prodType"), "left")
      .withColumn("cy", getAbsolutePvr(col("PVR"), col("contrastPvr")))
      .withColumn("pvr", getPvrRate((col("PVR") * 100).cast("decimal(10,2)")))
      .withColumn("contrastPvr", getPvrRate((col("contrastPvr") * 100).cast("decimal(10,2)")))
      .orderBy(col("cy").desc)
      .select("anchorName", "anchorUId", "prodType", "pvr", "contrastPvr")

    result.cache()
    result.show(false)

    sendNotification(result, this.pvrMonitorId.toString, "达人PVR")
    result.unpersist()
  }


  /**
   * 处理激活率
   *
   * @param data
   * @param config
   * @param spark
   */
  def handleActiveRate(data: DataFrame, config: AlarmStrategyConfig)(implicit spark: SparkSession): Unit = {

    val getPreActiveRate = udf((activeRate: String) => {
      activeRate + "%"
    })

    val result = data
      .select("anchorName", "anchorUId", "orderCnt", "prodType", "preActiveRate")
      .withColumn("preActiveRate", getPreActiveRate(col("preActiveRate")))
      .orderBy(col("orderCnt").desc)

    result.cache()
    result.show(false)

    sendNotification(result, this.activeRateMonitorId.toString, "达人激活率")
    result.unpersist()
  }

  /**
   * 处理毛利
   *
   * @param data
   * @param config
   * @param spark
   */
  def handleProfit(data: DataFrame, config: AlarmStrategyConfig)(implicit spark: SparkSession): Unit = {

    val result = data
      .select("anchorName", "anchorUId", "orderCnt", "prodType", "profit")
      .orderBy("profit")
      .limit(20)

    result.cache()
    result.show(false)

    sendNotification(result, this.profitMonitorId.toString, "达人毛利值")
    result.unpersist()
  }

  /**
   * 获取原始数据
   *
   * @param spark
   * @return
   */
  def getData()(implicit spark: SparkSession): DataFrame = {

    val result = spark.read.table("TM_ANALYSTS_MCN_CONTRAST_DATA")
      .filter(filterPtDay)
      .filter(col("EFFECTIVE_CNT").gt(0))
      .select("anchor_uid", "anchor_name", "PROD_TYPE", "PRED_ACTIVE_CNT", "ORDER_CNT", "y_total_view_people", "PRED_ACTIVATE_INCOME", "REAL_CONSUME_COST", "busin_name")
      .withColumn("ACTIVE_RATE", (col("PRED_ACTIVE_CNT") / col("ORDER_CNT") * 100).cast("decimal(10,2)"))
      .withColumn("PVR", (col("ORDER_CNT") / col("y_total_view_people") * 100).cast("decimal(10,2)"))
      .withColumn("PROFIT", (col("PRED_ACTIVATE_INCOME") - col("REAL_CONSUME_COST")).cast("decimal(10,2)"))
      .withColumnRenamed("anchor_name", "anchorName")
      .withColumnRenamed("anchor_uid", "anchorUId")
      .withColumnRenamed("ORDER_CNT", "orderCnt")
      .withColumnRenamed("PROD_TYPE", "prodType")
      .withColumnRenamed("PROFIT", "profit")
      .withColumnRenamed("ACTIVE_RATE", "preActiveRate")

    result
  }

  /**
   * 获取监控规则
   *
   * @param spark
   * @return
   */
  def getRule()(implicit spark: SparkSession): Array[AlarmStrategyConfig] = {

    val response = HttpUtil.postByJson(this.monitorRuleApiUrl, null, classOf[RuleResponse])

    response.data.alarmStrategyConfig
  }

  class RuleResponse extends Serializable {

    /**
     * 是否成功
     */
    @JsonProperty("success")
    var success: Boolean = _
    /**
     * 状态码
     */
    @JsonProperty("code")
    var code: String = _
    /**
     * 描述
     */
    @JsonProperty("message")
    var message: String = _
    /**
     * 数据结果
     */
    @JsonProperty("data")
    var data: RuleData = _
  }

  /**
   * 规则数据
   */
  class RuleData extends Serializable {

    /**
     * 策略类型
     */
    @JsonProperty("strategy")
    var strategy: String = _
    /**
     * 策略配置
     */
    @JsonProperty("alarmStrategyConfig")
    var alarmStrategyConfig: Array[AlarmStrategyConfig] = _
  }

  class AlarmStrategyConfig extends Serializable {

    /**
     * 策略id
     */
    @JsonProperty("monitorId")
    var monitorId: Long = _
    /**
     * 策略状态
     */
    @JsonProperty("monitorStatus")
    var monitorStatus: Long = _
    /**
     * 策略参数
     */
    @JsonProperty("levelMapper")
    var levelMapper: Array[LevelMapper] = _
  }

  class LevelMapper extends Serializable {
    /**
     * 等级
     */
    @JsonProperty("leve")
    var leve: Long = _
    /**
     * 激活比例阈值
     */
    @JsonProperty("activationRate")
    var activationRate: Double = _
    /**
     * 小于等于PVR
     */
    @JsonProperty("lessThanPvr")
    var lessThanPvr: Double = _
    /**
     * 大于等于PVR
     */
    @JsonProperty("greaterThanPvr")
    var greaterThanPvr: Double = _
    /**
     * 毛利
     */
    @JsonProperty("profit")
    var profit: Double = _
    /**
     * 持续时间
     */
    @JsonProperty("durationTime")
    var durationTime: Double = _
  }
}
