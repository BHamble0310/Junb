package com.junbo.dw.scope.test

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.fourelements.UserAssetsApiRevamp
import com.junbo.dw.scope.salecard.iflow.widetable.ads.ScopeSyncGrossProfitReportCloud.setCosnConfig
import org.apache.spark.sql.SaveMode
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.{StringType, StructField, StructType}
import org.apache.spark.sql.SparkSession

/**
 * 测试：解析 UUID 获取手机号并进行 MD5 加密
 *
 * @author tangfan 2020/10/28 11:03
 */
object TestRun extends AppBase {

  override val appName: String = "测试"

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    setCosnConfig()

    // 读取 COS 上的 UUID CSV
    val cosPath = "cosn://bigdata-poc-1259646709/apps/spark/warehouse/tmp/dim/uuid.csv"

    val csvSchema = new StructType()
      .add(StructField("uuid", StringType, nullable = true))

    val df = spark.sql(
      """
        |select uu_id,operator_name,sys_order_status_str,product_name from TD_SALECARD_ORDER_MATOMO_MEDIA_TOPIC
        |where pt_day >= '20251001' and pt_day < '20260116'
        |and sys_order_status_str = '退订订单'
        |and operator_name in ('重庆移动','爱音乐DIY彩铃-卡券','爱音乐DIY彩铃-卡券-互联')
        |""".stripMargin)

    // ========== 打印原始 UUID 数据 ==========
    println("========== 原始 UUID 数据 (前20条) ==========")
    df.show(20, truncate = false)
    println(s"原始 UUID 总数: ${df.count()}")

    // 将 uuid 字段重命名为 USER_ID（UserAssetsApiRevamp 要求的字段名）
    val uuidDf = df
      .withColumnRenamed("uuid", "USER_ID")
      .filter(col("USER_ID").isNotNull and length(col("USER_ID")).equalTo(37))

    // ========== 打印过滤后的有效 UUID ==========
    println("========== 过滤后有效 UUID (37位) 数据 (前20条) ==========")
    uuidDf.show(20, truncate = false)
    println(s"有效 UUID 总数: ${uuidDf.count()}")

    // 调用用户资产接口解析 UUID 获取手机号
    val apiResultDf = UserAssetsApiRevamp.userAssetGet(uuidDf)

    // ========== 打印接口返回结果 ==========
    println("========== 用户资产接口返回结果 (前20条) ==========")
    apiResultDf.select("USER_ID", "C_PHONE", "C_NAME", "C_ID_CARD", "IS_SUCCESS").show(20, truncate = false)
    println(s"接口返回总数: ${apiResultDf.count()}")

    // 提取有效手机号
    val phoneDf = apiResultDf
      .select(col("USER_ID").as("uuid"), col("C_PHONE").as("phone"))
      .filter(col("phone").isNotNull and col("phone").notEqual(""))

    // ========== 打印解析出的手机号 (加密前) ==========
    println("========== 解析出的手机号-加密前 (前20条) ==========")
    phoneDf.show(20, truncate = false)
    println(s"有效手机号总数: ${phoneDf.count()}")

    // MD5 加密
    val encryptedDF = phoneDf.withColumn("phone_md5", md5(col("phone")))

    // ========== 打印 MD5 加密后结果 ==========
    println("========== MD5 加密后结果 (前20条) ==========")
    encryptedDF.show(20, truncate = false)

    // 只保留 uuid 和 md5 后的手机号
    val outputDf = encryptedDF.select(col("uuid"), col("phone_md5").as("phone"))

    // 输出到 COS
    val outputPath = "cosn://bigdata-poc-1259646709/apps/spark/warehouse/tmp/dim/phone_num_md5"
    outputDf.repartition(1)
      .write
      .mode(SaveMode.Overwrite)
      .option("header", "false")
      .option("sep", ",")
      .option("encoding", "UTF-8")
      .csv(outputPath)

    println(s"========== 处理完成 ==========")
    println(s"手机号 MD5 加密完成，输出路径：$outputPath")
    println(s"最终输出数据量: ${outputDf.count()}")
  }
}
