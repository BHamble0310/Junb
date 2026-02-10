package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.util.basic.cardOrderStatusList
import com.junbo.dw.service.salecard.{AccountService, SaleCardOrderFactService}
import org.apache.spark.sql.expressions.UserDefinedFunction
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, SparkSession}

/**
 * 作者：kuangzhj
 * 时间：2022-08-25
 */
object ScopeSalecardProductEffectiveOrderNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-号卡产品有效订单明细数据通报"
  val accountAffiliationMap: UserDefinedFunction = udf((DATA_AFFILIATION_NAME: String) => {
    DATA_AFFILIATION_NAME match {
      case "能力中心" => "NENGLIZHONGXIN"
      case "骏伯-自播" => "ZHIBO"
      case "直播代播" => "DAIBO"
      case "运营商-中小渠道" => "ZHONGXIAOQUDAO"
      case "私域-公众号+企微" => "GONGZHONGHAO"
      case "运营商-短信+外呼" => "WAIHU"
      case "私域-召回" => "ZHAOHUI"
      case "运营商-代运营" => "DAIYUNYING"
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

    val sacleCardorderDF = new SaleCardOrderFactService().getDF().filter(filterPtDay)

    val accountDF: DataFrame = new AccountService().getDF()

    val dataAffiliationResult: DataFrame = mergeData(sacleCardorderDF, accountDF).cache()

    // 通报群：号卡分渠道通报（保密）- 测试
    val gzData: DataFrame = filterProduct(dataAffiliationResult, List("广东移动"))
    notificationAction(gzData, "广东移动", "guangzhouydSalecard")

//    Thread.sleep(30000)
//
//    val jsData: DataFrame = filterProduct(dataAffiliationResult, List("江苏移动", "江苏移动-新"))
//    notificationAction(jsData, "江苏移动", "jiangsuSalecard")


    Thread.sleep(30000)
    val zyData: DataFrame = filterProduct(dataAffiliationResult, List("中国移动集运中心"))
    notificationAction(zyData, "中国移动集运中心", "zhongyiSalecard")

  }

  /**
   * 合并数据
   *
   * @param orderDF       酬金订单表
   * @param prodDF        酬金产品表
   * @param accountDF     账号表
   * @param channelInfoDF 渠道信息表
   * @return
   */
  def mergeData(sacleCardorderDF: DataFrame,  accountDF: DataFrame): DataFrame = {

    val orderDF = sacleCardorderDF
      .filter(col("sys_order_status").isin(cardOrderStatusList: _*))// 改成下单数
      .filter(!col("MEDIA_NAME").equalTo("靓号-私域渠道"))
      .select("order_id", "uppder_operator_name", "account_id", "pt_day")

    val newAccountDF = accountDF
      .withColumn("DATA_AFFILIATION_NAME", accountAffiliationMap(col("DATA_AFFILIATION_NAME")))
      .select("ACCOUNT_ID", "DATA_AFFILIATION_NAME")
      .distinct()

    orderDF.join(newAccountDF, Seq("ACCOUNT_ID"),"left")
      .select("pt_day", "order_id",  "uppder_operator_name",  "data_affiliation_name")
  }

  /**
   * 筛选对应产品订单
   *
   * @param dataAffiliationResult 数据合并结果
   * @param productName           产品名称
   * @return
   */
  def filterProduct(dataAffiliationResult: DataFrame, uppderOperatorName: List[String]): DataFrame = {
    val pivotFormatList = List("NENGLIZHONGXIN", "ZHIBO", "DAIBO", "ZHONGXIAOQUDAO", "GONGZHONGHAO", "WAIHU", "ZHAOHUI", "DAIYUNYING", "OTHER")

    dataAffiliationResult
      .filter(col("uppder_operator_name").isin(uppderOperatorName: _*))
      .groupBy("PT_DAY")
      .pivot("DATA_AFFILIATION_NAME", pivotFormatList)
      .agg(count(col("order_id")))
      .orderBy(col("PT_DAY").desc)
      .na.fill(0)
  }

  /**
   * 数据通报
   *
   * @param resultDF    订单合并结果
   * @param productName 产品名称
   * @param pathName    存储文件名
   */
  def notificationAction(resultDF: DataFrame, productName: String, pathName: String): Unit = {
    // 测试接口：http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData
    // 现网接口：https://cms-admin.jetmobo.com/api/monitor/senMonitorData
    val url: String = notifyUrl
    val hdfsPath: String = s"/user/shuyw/monitor/salecardEffectiveProduct/${pathName}/"
    val localPath: String = s"/local/tmp/shuyw/monitor/salecardEffectiveProduct/${pathName}/"
    val textBodyMap: Map[String, String] = Map("monitorId" -> "202208231602001", "title" -> productName)


    println(s"================= ${productName}===================")
    resultDF.show(30)

    resultDF
      .repartition(1)
      .write
      .option("header", "true")
      .mode("overwrite")
      .csv(hdfsPath)

    // 钉钉通报群：号卡分渠道通报（保密）- 测试
    println("告警地址："+notifyUrl)
    cmsNotification(url, hdfsPath, localPath, textBodyMap)
  }
}
