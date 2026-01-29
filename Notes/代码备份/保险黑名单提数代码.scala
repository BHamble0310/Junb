package com.junbo.dw.scope.test

import com.junbo.dw.analytics.util.AesSaltScalaUtil.decrypt
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.framework.udf.{AesParamUtil, Security}
import org.apache.spark.sql.SaveMode
import org.apache.spark.sql.functions._
//import com.junbo.dw.scope.finance.insurance.ScopeInsuranceClueSave.insertDF
import com.junbo.dw.analytics.util.DateTimeUtil
import org.apache.spark.sql.{DataFrame, SparkSession}

import com.junbo.dw.service.callout.td.TdCallOutBlacklistService
import com.junbo.dw.service.salecard.ToSaleCardTransferOrderBlacklistService
import com.junbo.dw.service.sms.maiyuan.td.TdBlackListSummaryService
import com.junbo.dw.service.sms.maiyuan.to.{ToSmsMaiyuanGwBlackListService, ToSmsYiJiaYunBlackListService}
import org.apache.spark.sql.functions.{col, date_format, lit, udf}
import org.apache.spark.sql.types.{DateType, TimestampType}
import org.apache.spark.sql.{DataFrame, Dataset, Row, SparkSession}
/**
 * 测试
 *
 * @author tangfan 2020/10/28 11:03
 */
object TestApp2 extends AppBase {

  /**
   * 应用名称
   */
  override val appName: String = "测试"

  val blackpool = udf((black: Int) => {
    black match {
      case 0 => "系统黑名单"
      case 2 => "保险退订黑名单"
      case 3 => "信用卡退订黑名单"
      case 4 => "教育退订黑名单"
      case 5 => "泰康存量用户"
      case 6 => "号卡黑名单"
      case 8 => "积分黑名单"
      case 9 => "健康权益黑名单"
      case 10 => "dac-临时黑名单"
      case 11 => "保险存量黑名单"
      case 12 => "保险客诉黑名单"
      case 13 => "教育客诉黑名单"
      case 14 => "电商投诉黑名单"
      case 15 => "电商投诉黑名单-zh"
      case 16 => "12321投诉黑名单"
      case 17 => "保险黑名单-黑产"
      case 18 => "保险黑名单"
      case 19 => "黑名单"
      case 20 => "保险黑名单1"
      case 21 => "保险黑名单1-1"
      case 22 => "保险黑名单客诉"
      case 23 => "保险-黑名单"
      case _ => "未知"
    }
  })
  val blacktype = udf((black: Int) => {
    black match {
      case 0 => "涉诈"
      case 1 => "投诉"
      case _ => "未知"
    }
  })
  val level = udf((black: Int) => {
    black match {
      case 0 => "安全"
      case 1 => "高危"
      case 2 => "中危"
      case 3 => "低危"
      case _ => "未知"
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

    val toMaiYuanDF: DataFrame = new ToSmsMaiyuanGwBlackListService().getDF().filter(filterPtDay) // 14
    val toYiJiaYunDF: DataFrame = new ToSmsYiJiaYunBlackListService().getDF().filter(filterPtDay)
    val toShuYingYunDF: DataFrame = new TdCallOutBlacklistService().getDF().filter(filterPtDay)
    val tochoujinDF: DataFrame = new ToSaleCardTransferOrderBlacklistService().getDF()
      .filter(col("create_time").between(paramStartTimeString, DateTimeUtil.getDateString(paramEndTimeString, 1)))

    val toWaiBuDaoRudf: DataFrame = spark.read.table("TO_WAIBU_INPUT_BLACKLIST")
      .filter(col("create_time").between(paramStartTimeString, DateTimeUtil.getDateString(paramEndTimeString, 1)))
    val GongXinBuDF: DataFrame = spark.read.table("TO_MARKET_BLACK_LIST").filter(filterPtDay)

    val ResuleDF: DataFrame = GetSummaryDF(toMaiYuanDF, toYiJiaYunDF, toShuYingYunDF, tochoujinDF, toWaiBuDaoRudf, GongXinBuDF)
      .withColumn("pt_day", date_format(col("create_time"), "yyyyMMdd"))
      .withColumn("ST_TM", date_format(col("create_time"), "yyyy-MM-dd").cast(DateType))
      .withColumn("create_time", col("create_time").cast(TimestampType))
    ResuleDF
      .select(spark.read.table("TMP_TD_BLACKLIST_SUMMARY_DI_20260112").schema.fieldNames.map(col): _*)
      .write.mode(SaveMode.Overwrite).insertInto("TMP_TD_BLACKLIST_SUMMARY_DI_20260112")

    val DF1 = spark.table("TMP_TD_BLACKLIST_SUMMARY_DI_20260112")
      .filter(col("black_type").isin("保险黑名单-黑产","保险黑名单","保险黑名单1","保险黑名单1-1","保险黑名单客诉", "保险-黑名单", "系统黑名单"))
      .withColumn("mobile_md5",md5(col("phone")))
      .withColumn("behavior", lit(""))
      .withColumn("param", lit(""))
      .withColumn("st_tm", date_format(col("create_time"), "yyyy-MM-dd"))
      .withColumn("time_stamp", col("create_time"))
      .withColumn("source_name", when(col("black_type").equalTo("系统黑名单"), lit("系统黑名单")).otherwise("保险黑名单"))
      .select("mobile_md5","behavior", "param", "st_tm", "source_name","time_stamp")

    val DF3 = spark.table("ds81707_insurance_info")
      .filter(col("pt_day").between(20241226, 20251226))
      .filter(col("insurance_status").isin("05", "09", "10", "12", "71"))
      .withColumn("phone", Security.decrypt_phone(col("AAA1")))
      .withColumn("mobile_md5",md5(col("phone")))
      .withColumn("st_tm", date_format(col("create_time"), "yyyy-MM-dd"))
      .withColumn("time_stamp", col("create_time"))
      .withColumn("behavior", lit(""))
      .withColumn("param", lit(""))
      .withColumn("source_name", lit("保险支付名单"))
      .select("mobile_md5","behavior", "param", "st_tm", "source_name","time_stamp")


    val result = DF1.unionByName(DF3)

    result
      .select(spark.read.table("tmp_black_phone_crf_20251226").schema.fieldNames.map(col): _*)
      .write.mode(SaveMode.Overwrite).insertInto("tmp_black_phone_crf_20251226")

    spark.sql(
      """
        |insert into ins_black_tmp
        |select
        |mobile_md5 as user_id,
        |'INEFFECTIVE_LEADS' as category,
        |behavior as psrams,
        |time_tamp as st_tm,
        |source_name as source,
        |row_number() over(order by mobile_md5) as rk
        |from tmp_black_phone_crf_20251226 where source_name = '保险黑名单'
        |""".stripMargin)
    spark.sql(
      """
        |insert into ins_black_pay_tmp
        |select
        |mobile_md5 as user_id,
        |'INEFFECTIVE_LEADS' as category,
        |behavior as psrams,
        |time_tamp as st_tm,
        |source_name as source,
        |row_number() over(order by mobile_md5) as rk
        |from tmp_black_phone_crf_20251226 where source_name = '保险支付名单'
        |""".stripMargin)
    spark.sql(
      """
        |insert into system_black_tmp
        |select
        |mobile_md5 as user_id,
        |'INEFFECTIVE_LEADS' as category,
        |behavior as psrams,
        |time_tamp as st_tm,
        |source_name as source,
        |row_number() over(order by mobile_md5) as rk
        |from tmp_black_phone_crf_20251226 where source_name = '系统黑名单'
        |""".stripMargin)

  }

  def GetSummaryDF(toMaiYuanDF: DataFrame, toYiJiaYunDF: DataFrame, toShuYingYunDF: DataFrame, tochoujinDF: DataFrame, toWaiBuDaoRudf: DataFrame, toGongXinBuDF: DataFrame): DataFrame = {

    val maiyuandf = toMaiYuanDF
      .withColumn("create_time", date_format(col("MODIFY_TIME"), "yyyy-MM-dd HH:mm:ss"))
      .withColumn("black_type", blackpool(col("BLACKPOOL_ID")))
      .withColumn("BUSINESS_NAME", lit("保险"))
      .withColumn("platform", lit("短信迈远"))
      .withColumn("PHONE", col("MOBILE"))
      .select("create_time", "BUSINESS_NAME", "platform", "PHONE", "black_type")

    val yijiayundf = toYiJiaYunDF
      .withColumn("create_time", date_format(col("create_time"), "yyyy-MM-dd HH:mm:ss"))
      .withColumn("BUSINESS_NAME", lit("保险"))
      .withColumn("black_type", lit("无"))
      .withColumn("platform", lit("短信亿家云"))
      .withColumn("PHONE", col("mobile"))
      .select("create_time", "BUSINESS_NAME", "platform", "PHONE", "black_type")

    val shuyingyundf = toShuYingYunDF
      .withColumn("create_time", date_format(col("inittime"), "yyyy-MM-dd HH:mm:ss"))
      .withColumn("BUSINESS_NAME", lit("保险"))
      .withColumn("platform", lit("外呼数赢云"))
      .withColumn("black_type", lit("无"))
      .withColumn("PHONE", col("mobile"))
      .select("create_time", "BUSINESS_NAME", "platform", "PHONE", "black_type")

    val choujindf = tochoujinDF
      .withColumn("create_time", date_format(col("create_time"), "yyyy-MM-dd HH:mm:ss"))
      .withColumn("business_name", lit("酬金"))
      .withColumn("black_type", blacktype(col("black_type")))
      .withColumn("platform", lit("酬金全域"))
      .withColumn("PHONE", col("contact_number_single"))
      .select("create_time", "BUSINESS_NAME", "platform", "PHONE", "black_type")

    val WaiBuDaoRudf = toWaiBuDaoRudf
      .withColumn("create_time", date_format(col("create_time"), "yyyy-MM-dd HH:mm:ss"))
      .withColumnRenamed("mobile", "PHONE")
      .withColumn("black_type", col("platform"))
      .withColumn("platform", col("BUSINESS_NAME"))
      .select("create_time", "BUSINESS_NAME", "platform", "PHONE", "black_type")

    val GongXinBuDF = toGongXinBuDF
      .withColumn("business_name", lit("工信部黑名单"))
      .withColumn("platform", lit("工信部黑名单"))
      .withColumn("black_type", level(col("level")))
      .select("create_time", "BUSINESS_NAME", "platform", "PHONE", "black_type")

    val uniondf: Dataset[Row] = maiyuandf
      .unionByName(yijiayundf)
      .unionByName(shuyingyundf)
      .unionByName(choujindf)
      .unionByName(WaiBuDaoRudf)
      .unionByName(GongXinBuDF)
    uniondf

  }
}
