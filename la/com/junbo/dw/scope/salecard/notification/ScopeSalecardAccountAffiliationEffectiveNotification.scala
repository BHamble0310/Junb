package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.util.basic.cardOrderStatusList
import com.junbo.dw.service.salecard.{AccountService, SaleCardOrderFactService}
import org.apache.spark.sql.expressions.UserDefinedFunction
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object ScopeSalecardAccountAffiliationEffectiveNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-号卡有效订单总数通报(全部)"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  val accountAffiliationMap: UserDefinedFunction = udf((DATA_AFFILIATION_NAME: String) => {
    DATA_AFFILIATION_NAME match {
      case "能力中心" => "NENGLIZHONGXIN"
      case "骏伯-自播" => "ZHIBO"
      case "直播代播" => "DAIBO"
      case "运营商-中小渠道" => "ZHONGXIAOQUDAO"
      case "运营商-智能短信" => "ZHONGXIAOQUDAO"
      case "私域-公众号+企微" => "GONGZHONGHAO"
      case "运营商-短信+外呼" => "WAIHU"
      case "私域-召回" => "ZHAOHUI"
      case "运营商-代运营" => "DAIYUNYING"
      case "电商代运营" => "DIANSHANG"
      case "电商自运营" => "DIANSHANG"
      case _ => "OTHER"
    }
  })

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    // 凌晨0点不跑当天的数据
    val hour: String = DateTimeUtil.getDateStr("HH")
    if (hour == "00") {
      paramEndTimeString = DateTimeUtil.getDateString(paramEndTimeString,-1)
    }

    val sacleCardorderDF = new SaleCardOrderFactService().getDF().filter(filterPtDay)
    val accountDF = new AccountService().getDF()

    val allTempResult = handle(sacleCardorderDF,accountDF)
    allTempResult.cache()

    allTempResult.orderBy(desc("PT_DAY"),asc("OPERATOR_TYPE")).show(100,false)
    // --------------------------------- 通报 ---------------------------------------

    // 通报群：号卡分渠道通报（保密）- 测试
    allAlarm(allTempResult,"ALL","202201201455001")
    operationAlarm(allTempResult,"中国移动","YD","202201201455002")
    operationAlarm(allTempResult,"中国联通","LT","202201201455003")
    operationAlarm(allTempResult,"中国电信","DX","202201201455004")
    operationAlarm(allTempResult,"广电","GD","202409191606002")

    allTempResult.unpersist()
  }

  /**
   * 数据处理
   * @return
   */
  def handle(sacleCardorderDF:DataFrame,accountDF:DataFrame)(implicit spark: SparkSession):DataFrame={
    // --------------------------------- 获取数据 ---------------------------------------
    val orderDF = sacleCardorderDF
      .filter(col("sys_order_status").isin(cardOrderStatusList: _*)) // 改成下单数
      .filter(!col("MEDIA_NAME").equalTo("靓号-私域渠道"))
      .withColumn("OPERATOR_TYPE",
        when(col("uppder_operator_name").contains("电信"),lit("中国电信"))
          .when(col("uppder_operator_name").contains("联通"),lit("中国联通"))
          .when(col("uppder_operator_name").contains("移动"),lit("中国移动"))
          .when(col("uppder_operator_name").contains("长沙丛茂"),lit("中国移动"))
          .when(col("uppder_operator_name").contains("北京至道") and col("product_name").contains("广电"),lit("广电"))
          .when(col("uppder_operator_name").contains("杭州卡赛") and col("product_name").contains("广电"),lit("广电"))
          .when(col("uppder_operator_name").contains("中威怡通") and col("product_name").contains("广电"),lit("广电"))
          .otherwise(lit("其他"))
      )
      .select("order_id", "OPERATOR_TYPE", "ACCOUNT_ID", "pt_day")

    val newAccountDF = accountDF
      .withColumn("DATA_CLASSIFICATION",
      when(col("MEDIA_NAME").isin("小红书","B站-起飞","B站-新媒体"),lit("XINMEITI")).otherwise(accountAffiliationMap(col("DATA_AFFILIATION_NAME")))
        )
      .select("ACCOUNT_ID", "DATA_CLASSIFICATION")
      .distinct()

    // --------------------------------- 合并 ---------------------------------------

    //定义后续行转列(pivot)时按照以下指定顺序进行展开
    val pivotFormatList = List("NENGLIZHONGXIN", "ZHIBO", "DAIBO", "ZHONGXIAOQUDAO", "GONGZHONGHAO", "WAIHU", "ZHAOHUI", "XINMEITI", "DIANSHANG", "OTHER")
    val allTempResult = orderDF.join(newAccountDF, Seq("ACCOUNT_ID"),"left")
      .groupBy("PT_DAY", "OPERATOR_TYPE")
      .pivot("DATA_CLASSIFICATION", pivotFormatList)
      .agg(
        countDistinct(col("order_id"))
      )
      .na.fill(0)

    allTempResult
  }

  /**
   * 所有数据的通报
   * @param data
   * @param dir
   * @param monitorId
   */
  def allAlarm(data:DataFrame,dir:String,monitorId:String):Unit={
    val hdfsFilePath=s"/user/shuyw/monitor/salecardEffectiveAccount/$dir/"
    val localTmpPath=s"/local/tmp/shuyw/monitor/salecardEffectiveAccount/$dir/"
    val textBodyMap = Map("monitorId" -> monitorId)
    println(s"============  ALL  =============")


    data.groupBy("PT_DAY")
      .agg(
        sum("NENGLIZHONGXIN").as("NENGLIZHONGXIN"),
        sum("ZHIBO").as("ZHIBO"),
        sum("DAIBO").as("DAIBO"),
        sum("ZHONGXIAOQUDAO").as("ZHONGXIAOQUDAO"),
        sum("GONGZHONGHAO").as("GONGZHONGHAO"),
        sum("WAIHU").as("WAIHU"),
        sum("ZHAOHUI").as("ZHAOHUI"),
        sum("XINMEITI").as("XINMEITI"),
        sum("DIANSHANG").as("DIANSHANG"),
        sum("OTHER").as("OTHER")
      )
      .orderBy(desc("PT_DAY"))
      .coalesce(1)
      .write.mode("overwrite").option("header", "true").csv(hdfsFilePath)

    cmsNotification(notifyUrl, hdfsFilePath, localTmpPath, textBodyMap)
  }

  /**
   * 运营商通报
   * @param data
   * @param operation
   * @param dir
   * @param monitorId
   */

  def operationAlarm(data:DataFrame,operation:String,dir:String,monitorId:String):Unit={
    val hdfsFilePath=s"/user/shuyw/monitor/salecardEffectiveAccount/$dir/"
    val localTmpPath=s"/local/tmp/shuyw/monitor/salecardEffectiveAccount/$dir/"
    val textBodyMap = Map("monitorId" -> monitorId)
    println(s"============  $operation  =============")

    data.filter(col("OPERATOR_TYPE").equalTo(operation))
      .drop("OPERATOR_TYPE")
      .orderBy(desc("PT_DAY"))
      .coalesce(1)
      .write.mode("overwrite")
      .option("header", "true").csv(hdfsFilePath)

    cmsNotification(notifyUrl, hdfsFilePath, localTmpPath, textBodyMap)
  }
}
