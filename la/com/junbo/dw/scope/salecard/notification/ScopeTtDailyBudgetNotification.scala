package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.{HttpUtil, MediaType}
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.accountbalance.to.ToToutiaoAdvertiserFundService
import com.junbo.dw.service.salecard.AccountService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.StringType
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

/**
 * 需求文旦：https://gz-junbo.feishu.cn/docx/UphzdUaLyoAZ2Ixxw7Hcj2mNnvb
 *
 * 通报群：头条“日预算”未填写通报群
 * author:chenzy
 * date:2023-09-18
 * desc:数据通报-头条媒体日预算通报
 */
object ScopeTtDailyBudgetNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "数据通报-头条媒体日预算通报"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    //TO_头条API账号余额信息(取实时值【不太准确】
    val ttAdvdvertiserFundDf = new ToToutiaoAdvertiserFundService().getDF()
    //TO_头条广告计划配置信息表
    val ttAdDf = spark.read.table("beacon_api_toutiao_budget").filter(filterPtDay)
    //媒体账户表
    val mediaAccountDf = new AccountService().getDF()

    val df = AccountNotBudgetData(ttAdvdvertiserFundDf: DataFrame, ttAdDf: DataFrame, mediaAccountDf: DataFrame, paramEndTimeString: String)
    notification(df)
  }

  def AccountNotBudgetData(ttAdvdvertiserFundDf: DataFrame, ttAdDf: DataFrame, mediaAccountDf: DataFrame, nowDateStr: String): DataFrame = {
    val mediaAccountCleanDf = mediaAccountDf.select("ACCOUNT_ID", "OPTIMIZER").distinct()

    val nowPtDayStr = nowDateStr.replace("-", "")
    val toToutiaoBalanceDF = ttAdvdvertiserFundDf
      .filter(col("pt_day").equalTo(nowPtDayStr))
      .na.fill("")
      //只取指定爬虫账号且绑定了钱包的媒体账号数据
      .filter(col("wallet_id").notEqual(""))
      .withColumnRenamed("ADVERTISER_ID", "ACCOUNT_ID")
      .withColumnRenamed("name", "ACCOUNT_NAME")

    val balanceResult = this.filterWindow(toToutiaoBalanceDF, Seq("SPIDER_TIME", "ACCOUNT_ID"))

    //获取共享账号列表
    val accountDf = balanceResult
      .select("ACCOUNT_ID", "ACCOUNT_NAME").distinct()

    //广告表去重
    val ttAdDfDistinct = Window.partitionBy("ACCOUNT_ID").orderBy(col("SPIDER_TIME").desc)
    //获取广告计划表，通过账号列表过滤，得到账号广告预算,筛选出无广告预算的账号ID
    ttAdDf
      .withColumnRenamed("advertiser_id", "ACCOUNT_ID")
      .withColumn("rn", row_number().over(ttAdDfDistinct))
      .filter(col("rn").equalTo(1))
      .na.fill(0)
      .filter(!col("budget").gt(0))
      .select("ACCOUNT_ID")
      .join(broadcast(accountDf), Seq("ACCOUNT_ID"))
      .join(broadcast(mediaAccountCleanDf), Seq("ACCOUNT_ID"), "left")
      .withColumn("ACCOUNT_ID", col("ACCOUNT_ID").cast(StringType))
  }


  def notification(df: DataFrame) = {
    val header = Map("accesstoken" -> "806456edc96408832d5930b26c721263")
    val stringToList = udf((s: Long) => List(s))
    df.cache()
    println("未设置预算的账户数为：", df.count())

    val notificationDf = df
      .withColumnRenamed("account_id", "accountId")
      .withColumnRenamed("account_name", "accountName")
      .withColumn("monitorId", lit(202309131530002L))
      .withColumn("level", lit(1))
      .withColumn("param", struct("accountId", "accountName"))
      .withColumn("monitorId", stringToList(col("monitorId")))
      .withColumn("final_json", to_json(struct("monitorId", "level", "param")))
      .coalesce(1)

    notificationDf
      .collect()
      .foreach(row => {
        val batchId = row.getAs[String]("accountId")
        val paramContent = row.getAs[String]("final_json").replace(":\"null\"", ":null")
        println(paramContent)
        try {
          val post = HttpUtil.post(notifyUrl, paramContent, MediaType.APPLICATION_JSON_UTF8_VALUE,
            header)
          if (post == null || true.equals(post)) {
            logger.error(s"===== 账户id${batchId}推送失败 =====")
          } else {
            logger.info(s"===== 账户id${batchId}推送结果为 :${post}")
          }
        } catch {
          case ex: Exception =>
            logger.info(s"账户id${batchId}推送失败，失败原因：${ex.getMessage}")
        }
        Thread.sleep(1000)
      })
    logger.info(s"--- 推送完毕 -----")
  }
}
