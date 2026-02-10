package com.junbo.dw.scope.salecard.notification.check

import com.junbo.dw.framework.alert.impl.AlertFeiShuService
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.salecard.td.TdChannelInfoWideTableService
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, SparkSession}

object ScopeChannelInfoDataCheck extends AppBase {
  override val appName: String = "pid绑定关系表数据校验"

  //该日期后的数据才进行校验
  val dataCheckStartTime = "2023-12-08 00:00:00"
  //飞书通报信息
  val open = "true"
  val token = "5085671d-67ab-44cc-953f-5836d1f46f8f"
  val keyword = "数据校验"
  val at = "15916477970"
  val title = "Pid维度空值通报"

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val channelInfo = new TdChannelInfoWideTableService().getDF()
    val alarmString = dataCheck(channelInfo)
    if (alarmString != "") {
      val alertDing = new AlertFeiShuService(open, token, keyword, at, "Red")
      alertDing.msg(title, alarmString)
      val alarm = alertDing.alarm()
      println(alarm)
    }
  }

  def dataCheck(df: DataFrame): String = {
    var alarmString = ""
    val channelInfo = df
      .filter(col("CREATE_TIME_CHANNEL").geq(dataCheckStartTime))
      .cache()
    val columns = List("media_name", "optimizer", "media_code", "account_id", "product_code", "product_name", "operator_name")
    for (column <- columns) {
      val nullPids = getNullFields(channelInfo, column, "channel")
      if (nullPids != "") {
        alarmString = alarmString + s"${column}为空的pid：${nullPids}" + "\n"
      }
    }
    println(alarmString)
    alarmString
  }

  /**
   * 获取空值的数据
   *
   * @param df
   * @param columnName
   * @param aggregateColumnName
   * @return
   */
  def getNullFields(df: DataFrame, columnName: String, aggregateColumnName: String): String = {
    df.filter(col(columnName).isNull or col(columnName).equalTo(""))
      .agg(concat_ws(",", collect_set(col(aggregateColumnName))) as "fields")
      .first()
      .getAs[String]("fields")
  }
}
