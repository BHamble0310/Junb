package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.framework.udf.Security
import com.junbo.dw.service.salecard.ToOrderService
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions.{col, date_format, when}

object RecallOut extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-外呼召回-人群包导出FTP-秦浩哲"

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    val yesterday = paramEndTimeString.replaceAll("-", "")

    //湖北电信产品
    val hbProd = spark.read.table("ds1152_product").filter(col("uppder_operator_name").contains("湖北电信")).withColumnRenamed("product_code", "prod_id").drop("create_time")
    //湖南电信产品
    val hnProd = spark.read.table("ds1152_product").filter(col("uppder_operator_name").contains("湖南电信")).withColumnRenamed("product_code", "prod_id").drop("create_time")

    //业务提供的媒体渠道
    val mediaList = List("星图", "今日头条", "快手", "广点通", "公众号", "神马搜索", "搜狗搜索", "百度搜索", "短信", "小源智能", "页面劫持", "360搜索", "长沙从茂", "抖音", "星图", "巨量千川", "百度信息流", "变现猫", "推啊", "泰迪熊短信", "极光", "小源智能")
    //失败订单状态
    val statusList = List(3, 5, 22)
    val channel = spark.read.table("TO_SALECARD_CHANNEL_INFO_DI_COPY").filter(col("media_name").isin(mediaList: _*)).withColumnRenamed("id", "channel").drop("create_time", "product_name")
    channel.cache()
    val order = new ToOrderService().getDF()
      .filter(col("pt_day").between(yesterday, yesterday) and col("sys_order_status").isin(statusList: _*))
      .withColumn("create_time", date_format(col("create_time"), "yyyy-MM-dd HH:mm:ss"))
      .withColumn("contact_number", when(col("contact_number").contains("*"), Security.decrypt_phone(col("AAA11"))).otherwise(col("contact_number")))

      .select("sys_order_id", "sys_order_status_str", "contact_number", "msg", "create_time", "prod_id", "channel")

    //导出HDFS 提供给下游datax 传输至FTP
    order.join(hbProd, Seq("prod_id"))
      .join(channel, Seq("channel"))
      .select("sys_order_id", "sys_order_status_str", "product_name", "contact_number", "msg", "create_time")
      .distinct()
      .repartition(1)
      .write.option("header", true)
      .mode("overwrite")
      .csv(s"/user/qinhz/salecard/hubei/${yesterday}")

    order.join(hnProd, Seq("prod_id"))
      .join(channel, Seq("channel"))
      .select("sys_order_id", "sys_order_status_str", "product_name", "contact_number", "msg", "media_name", "create_time")
      .distinct()
      .repartition(1)
      .write.option("header", true)
      .mode("overwrite")
      .csv(s"/user/qinhz/salecard/hunan/${yesterday}")

  }
}
