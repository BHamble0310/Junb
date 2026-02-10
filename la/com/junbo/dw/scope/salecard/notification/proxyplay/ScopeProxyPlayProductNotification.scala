package com.junbo.dw.scope.salecard.notification.proxyplay

import com.fasterxml.jackson.annotation.JsonProperty
import com.junbo.dw.analytics.util.{DateTimeUtil, HttpUtil}
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.slf4j.{Logger, LoggerFactory}

object ScopeProxyPlayProductNotification extends AppBase {

  /**
   * 应用名称
   */
  override val appName: String = "酬金-号卡代播告警-商品-MCN"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)
  /**
   * 监控规则API地址
   */
  private val monitorRuleApiUrl = "https://cms-admin.jetmobo.com/api/lifeCycle/monitorRule"

  /**
   * 商品监控Id
   */
  private val productMonitorId: Long = 202206141712002L
  /**
   * 商品HDFS保存地址
   */
  private val productHDFSPath: String = "/user/wuj/notification/mcn/product"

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

    logger.info("step 2 循环处理监控数据")
    alarmStrategyConfig.foreach(config => {

      if (config.monitorId.equals(this.productMonitorId)) {
        logger.info("step 3... 达人商品最优提醒")
        handleProduct(config)
      }
    })

    logger.info("完成代播钉钉预警")
  }

  /**
   * 处理达人观场提醒
   *
   * @param config
   * @param spark
   */
  def handleProduct(config: AlarmStrategyConfig)(implicit spark: SparkSession): Unit = {


    val data = spark.read.table("TM_ANALYSTS_MCN_CONTRAST_DATA")
      .filter(col("pt_day").equalTo(DateTimeUtil.getDateStr("yyyyMMdd", -7)))
      .filter(col("EFFECTIVE_CNT").gt(0))
      .withColumn("pvr", when(col("y_total_view_people").leq(0), lit(0))
        .otherwise(col("EFFECTIVE_CNT") / col("y_total_view_people") * 100))
      .withColumn("profit", when(col("PRED_ACTIVATE_INCOME").leq(0), lit(0))
        .otherwise((col("PRED_ACTIVATE_INCOME") - col("REAL_CONSUME_COST")) / col("PRED_ACTIVATE_INCOME") * 100))
      .withColumnRenamed("anchor_name", "anchorName")
      .withColumnRenamed("anchor_uid", "anchorUId")
      .withColumnRenamed("EFFECTIVE_CNT", "orderCnt")
      .withColumnRenamed("PROD_TYPE", "prodType")
      .withColumnRenamed("PROFIT", "profit")
      .withColumn("pvr", col("pvr").cast("decimal(10,2)"))
      .withColumn("PROFIT", col("PROFIT").cast("decimal(10,2)"))
      .select("anchorName", "anchorUId", "pvr", "prodType", "orderCnt", "profit")

    val tmp = data.groupBy("anchorName", "anchorUId")
      .agg(sum("orderCnt").as("orderCnt"))
      .filter(col("orderCnt").geq(config.levelMapper.apply(0).targetConvert))
      .drop("orderCnt")

    val tmpResult = data.join(tmp, Seq("anchorName", "anchorUId"))

    val pvrWin = Window.partitionBy("anchorName", "anchorUId").orderBy(col("pvr").desc)
    val profitWin = Window.partitionBy("anchorName", "anchorUId").orderBy(col("profit").desc)

    val topPvr = tmpResult.withColumn("rn", row_number().over(pvrWin))
      .filter(col("rn").leq(3))
      .select("anchorName", "anchorUId", "pvr", "prodType", "orderCnt", "profit")

    val topProfit = tmpResult.withColumn("rn", row_number().over(profitWin))
      .filter(col("rn").leq(3))
      .select("anchorName", "anchorUId", "pvr", "prodType", "orderCnt", "profit")

    val result = topPvr.union(topProfit).distinct()
    result.cache()
    println("targetConvert:" + config.levelMapper.apply(0).targetConvert)
    result.show(false)

    logger.info("step 3... 达人商品最优提醒:" + this.productHDFSPath)
    result.coalesce(1).write.option("header", true).mode("overwrite").csv(this.productHDFSPath)

    result.unpersist()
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
    /**
     * 转化数
     */
    @JsonProperty("targetConvert")
    var targetConvert: Double = _

  }
}
