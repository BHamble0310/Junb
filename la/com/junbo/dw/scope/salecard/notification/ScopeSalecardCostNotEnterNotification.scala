package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.goodnumber.GoodNumberRevenueNewService
import com.junbo.dw.service.internetcomm.TmInternetCommRevReportService
import com.junbo.dw.service.salecard.di.IncomeService
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.IntegerType
import org.apache.spark.sql.{DataFrame, SparkSession}

object ScopeSalecardCostNotEnterNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金&高值业务渠道成本未录入自动告警提醒"

  //linux临时路径
  val localTmpPath = s"/tmp/chenzy-costNotEnter/csv/"
  //hdfs文件路径
  val filePath = "/user/chenzy/notification/chenzy-costNotEnter/"

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    //小卡数据：酬金营收日报表_20200205
    val xiaoka = new IncomeService().getDF().filter(filterPtDay)
    //靓号数据：靓号营收日报表
    val nicePhone = new GoodNumberRevenueNewService().getDF().filter(filterPtDay)
    //物流通讯数据
    val iot = new TmInternetCommRevReportService().getDF().filter(filterPtDay)
    //告警数据
    val costNotEnterData = CostNotEnterData(xiaoka: DataFrame, nicePhone: DataFrame, iot)
    csmNotification(costNotEnterData)
  }

  def csmNotification(df: DataFrame) = {
    val textBodyMap = Map("monitorId" -> "202305051455001")
    if (df != null) {
      println("告警地址", filePath)
      df.coalesce(1).orderBy("BUSINESS_NAME", "MONTH", "DATA_AFFILIATION_NAME", "MEDIA_NAME").write.option("header", true).mode("overwrite").csv(filePath)
      val response = cmsNotification(notifyUrl, filePath, localTmpPath, textBodyMap)
      println(response)
    }
  }

  /**
   * 获取告警数据
   *
   * @param xiaoka    小卡数据
   * @param nicePhone 靓号数据
   * @return
   */
  def CostNotEnterData(xiaoka: DataFrame, nicePhone: DataFrame, iot: DataFrame): DataFrame = {

    val xiaoKaCleaned = xiaoka
      .withColumn("BUSINESS_NAME", lit("酬金业务"))
      .select("ST_TM", "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "MEDIA_NAME", "ACCOUNT_ID", "PRED_ACTIVE_CNT", "NEW_ACCOUNT_COST")

    val nicePhoneCleaned = nicePhone
      .withColumn("BUSINESS_NAME", lit("高值业务"))
      .withColumnRenamed("STAT_COST", "NEW_ACCOUNT_COST")
      .select("ST_TM", "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "MEDIA_NAME", "ACCOUNT_ID", "PRED_ACTIVE_CNT", "NEW_ACCOUNT_COST")

    val iotCleaned = iot
      .withColumn("BUSINESS_NAME", lit("互联通讯"))
      .withColumnRenamed("STAT_COST", "NEW_ACCOUNT_COST")
      .select("ST_TM", "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "MEDIA_NAME", "ACCOUNT_ID", "PRED_ACTIVE_CNT", "NEW_ACCOUNT_COST")

    val salecardData = xiaoKaCleaned.unionByName(nicePhoneCleaned).unionByName(iotCleaned)
    salecardData
      .filter(!col("MEDIA_NAME").isin("公众号", "酬金-测试", "靓号-私域渠道", "酬金—测试"))
      .filter(col("DATA_AFFILIATION_NAME").isin("运营商-短信+外呼", "运营商-中小渠道", "私域-公众号+企微", "数据应用-短信", "保险业务-短信", "保险业务-场景媒体", "后端私域"))
      .withColumn("MONTH", date_format(col("ST_TM"), "yyyy-MM"))
      .groupBy("BUSINESS_NAME", "MONTH", "DATA_AFFILIATION_NAME", "MEDIA_NAME", "ACCOUNT_ID")
      .agg(
        sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"),
        sum("NEW_ACCOUNT_COST").as("NEW_ACCOUNT_COST")
      )
      .filter(col("PRED_ACTIVE_CNT").gt(0) and col("NEW_ACCOUNT_COST").equalTo(0))
      .withColumn("PRED_ACTIVE_CNT", col("PRED_ACTIVE_CNT").cast(IntegerType))
      .select("BUSINESS_NAME", "MONTH", "DATA_AFFILIATION_NAME", "MEDIA_NAME", "ACCOUNT_ID", "PRED_ACTIVE_CNT")
  }
}
