package com.junbo.dw.scope.salecard.notification.salecacrd

import com.junbo.dw.analytics.util.{FileUtils, HttpUtil}
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.hive.BaseHiveDao
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.iflow.widetable.ads.ScopeSyncGrossProfitReportCloud.setCosnConfig
import com.junbo.dw.scope.salecard.util.TxCloudUtil
import com.junbo.dw.service.media.tianmao.ods.{OdsMediaWanXiangTaiPromotionDiService, OdsMediaXingHaiPayFlowDiService}
import com.junbo.dw.service.operator.ods.OdsBeaconWebJingmaiAdCostDiService
import com.junbo.dw.service.salecard.ToOrderService
import com.junbo.dw.service.salecard.td.TdChannelInfoWideTableService
import org.apache.hadoop.fs.{FileSystem, Path}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, Row, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

import java.io.File


object ScopeSaleCardEcOrderCostNotification extends AppBase {

  override val appName: String = "店铺下单成本通报"


  /**
   * 媒体账号
   */
  private val MEDIA_ACCOUNT = List("CherryGZ1212", "gzjunjue", "京东互联运营商专营店")

  /**
   * 媒体名称
   */
  private val MEDIA_NAME = List("天猫骏爵", "天猫神乐", "天猫乐享", "天猫店铺", "京东手机自营", "京东骏爵", "京东互联")

  /**
   * M0226单价
   */
  private val M0226_PRICE = 30
  /**
   * M0494单价
   */
  private val M0494_PRICE = 15
  /**
   * M0495单价
   */
  private val M0495_PRICE = 20

  /**
   * 最小排序数
   */
  private val LEQ_NUM = 1

  // 设置 COS 的相关配置
  private val cosBucket = "bigdata-poc-1259646709"
  private val cosBasePath = s"cosn://$cosBucket/"


  private def logger: Logger = LoggerFactory.getLogger(this.getClass)

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    setCosnConfig()

    logger.info(s"加载媒体消耗数据...")
    var mediaDF = getMediaData()
    mediaDF.cache()

    logger.info(s"获取天猫消耗数据...")
    val tianMaoDF = getTianMaoData()
    tianMaoDF.cache()

    logger.info(s"提取媒体最新消耗时间...")
    val maxTime = getMaxTime(mediaDF, tianMaoDF)
    if (maxTime == "") {

      logger.info(s"当前没有爬虫数据，无法告警...")
    } else {

      logger.info(s"转化媒体消耗数据...")
      mediaDF = convertMediaData(mediaDF)

      logger.info(s"处理京东数据...")
      val jdDF = handleJdData(maxTime)

      logger.info(s"处理订单数据...")
      val orderDF = handleOrderData(maxTime)

      logger.info(s"合并结果数据...")
      val result = mergeResult(mediaDF, jdDF, tianMaoDF, orderDF)

      logger.info(s"发送告警")
      pushData(result)

      mediaDF.unpersist()
      tianMaoDF.unpersist()
    }
  }

  /**
   * 获取天猫数据
   *
   * @param spark
   */
  def getTianMaoData()(implicit spark: SparkSession): DataFrame = {

    val xingHaiDetailDF = new OdsMediaXingHaiPayFlowDiService().getDF()
      .filter(filterPtDay)
    val xingHaiDF = getLastData(xingHaiDetailDF)
      .filter(col("amount") < 0)
      .withColumn("media_name", getMediaName(col("account")))
      .withColumn("amount", col("amount") * lit(-1))
      .withColumn("create_date", col("date"))
      .select("create_date", "media_name", "amount", "spider_time")

    val wanXiangTaiDetailDF = new OdsMediaWanXiangTaiPromotionDiService().getDF()
      .filter(filterPtDay)
    val wanXiangTaiDF = getLastData(wanXiangTaiDetailDF)
      .withColumn("media_name", getMediaName(col("account")))
      .withColumnRenamed("charge", "amount")
      .withColumn("create_date", col("date"))
      .select("create_date", "media_name", "amount", "spider_time")

    xingHaiDF.unionByName(wanXiangTaiDF)
  }

  /**
   * 获取媒体名称
   */
  val getMediaName = udf((account: String) => {
    if (account == "移动骏爵通信专卖店") {
      "天猫骏爵"
    } else if (account == "移动神乐通信专卖店") {
      "天猫神乐"
    } else if (account == "移动乐享无限通信专卖店") {
      "天猫乐享"
    } else if (account == "骏伯通信专营店") {
      "天猫店铺"
    } else {
      ""
    }
  })

  /**
   * 获取最新数据
   *
   * @param detailDF
   * @return
   */
  private def getLastData(detailDF: DataFrame): DataFrame = {

    val win = Window.partitionBy("pt_day", "account")

    detailDF.filter(filterPtDay)
      .withColumn("max_batch_no", max("batch_no").over(win))
      .filter(col("batch_no").equalTo(col("max_batch_no")))
  }

  /**
   * 推送数据
   *
   * @param result
   * @param spark
   */
  def pushData(result: DataFrame)(implicit spark: SparkSession) {

    // 本地路径配置
    val localTmpPath = "/local/tmp/notification/"
    val saleCardPath = "salecard/SaleCardEc/"
    val localFullPath = localTmpPath + saleCardPath
    // COS路径配置
    val cosRootPath = "apps/spark/warehouse/notification/"
    val cosFullPath = cosBasePath + cosRootPath + saleCardPath

    // ========== 新增：写入前清理旧路径 ==========
    logger.info(s"开始清理旧数据路径...")
    cleanPath(localFullPath) // 清理本地旧路径
    cleanPath(cosFullPath) // 清理COS旧路径
    logger.info(s"旧路径清理完成")

    // 1. 创建本地目录（递归创建多级目录，避免路径不存在）
    val localDir = new File(localFullPath)
    if (!localDir.exists()) {
      if (localDir.mkdirs()) {
        logger.info(s"本地目录创建成功：$localFullPath")
      } else {
        logger.error(s"本地目录创建失败：$localFullPath，请检查权限")
        throw new RuntimeException(s"本地目录创建失败：$localFullPath")
      }
    }

    // 2. 写入本地目录（保留表头，覆盖模式）
    result.write
      .option("header", true)
      .mode("overwrite")
      .csv(localFullPath)
    logger.info(s"数据已成功写入本地目录：$localFullPath")

    // 3. 写入腾讯云COS桶（保留原有配置，优化路径拼接）
    result.write
      .option("header", true)
      .mode("overwrite")
      .csv(cosFullPath)
    logger.info(s"数据已成功写入COS桶：$cosFullPath")

    val textBodyMap = Map("monitorId" -> "202511101835001", "titleName" -> "店铺下单成本通报!")
    // 保留原有告警通知逻辑
    val alarmResult3 = cmsNotification(notifyUrl, cosFullPath, localFullPath, textBodyMap)
    println("店铺下单成本通报结果", alarmResult3)
  }

  /**
   * 发送告警
   *
   * @param url
   * @param hdfsPath
   * @param localPath
   * @param textBodyMap
   * @param spark
   * @return
   */
  def cmsNotification(url: String, hdfsPath: String, localPath: String, textBodyMap: Map[String, String])(implicit spark: SparkSession): String = {
    // 1. 复用Spark上下文的hadoop配置（已通过setCosnConfig加载cosn参数）
    val hadoopConf = spark.sparkContext.hadoopConfiguration
    // 2. 根据hdfsPath的协议（cosn://或file://）获取对应的文件系统
    val fs = FileSystem.get(new Path(hdfsPath).toUri, hadoopConf)

    // 3. 清理本地路径（确保只处理本地路径，避免传入COS路径）
    val localFile = new File(localPath)
    if (localFile.exists()) {
      FileUtils.deleteAll(localPath) // 仅删除本地文件，安全
      logger.info(s"清理本地临时目录成功：${localPath}")
    } else {
      localFile.mkdirs() // 确保本地目录存在
      logger.info(s"本地临时目录不存在，已创建：${localPath}")
    }

    // 4. 从COS/HDFS拉取文件到本地（自动识别cosn://路径）
    val sourcePath = new Path(hdfsPath)
    val destPath = new Path(localPath)
    // 补充：避免Windows系统权限问题，设置是否删除源文件（false=不删除）
    fs.copyToLocalFile(false, sourcePath, destPath, true) // 最后一个参数：是否使用原生FS
    logger.info(s"文件从 ${hdfsPath} 拉取到本地 ${localPath} 成功")

    // 5. 读取本地CSV文件（原有逻辑不变，确保localPath是本地路径）
    val fileList = readCsvFile(localFile)
    if (fileList.isEmpty) {
      throw new RuntimeException(s"本地路径 ${localPath} 中未找到CSV文件")
    }
    val filePath = fileList.head
    logger.info(s"获取到本地CSV文件：${filePath.getPath}")

    // 6. 发送POST请求
    val response = HttpUtil.postFormData(url, filePath.getPath, textBodyMap)
    response
  }


  /**
   * 合并结果
   *
   * @param mediaDF
   * @param jdDF
   * @param orderDF
   * @return
   */
  private def mergeResult(mediaDF: DataFrame, jdDF: DataFrame, tianMaoDF: DataFrame, orderDF: DataFrame): DataFrame = {

    mediaDF.unionByName(jdDF, true)
      .unionByName(tianMaoDF, true)
      .groupBy("create_date", "media_name")
      .agg(
        round(sum("amount"), 2).as("amount"),
        sum("from_cnt").as("from_cnt"))
      .join(orderDF, Seq("create_date", "media_name"), "full")
      .na.fill("")
      .na.fill(0)
      .withColumnRenamed("create_date", "时间")
      .withColumnRenamed("media_name", "媒体")
      .withColumnRenamed("amount", "账面消耗")
      .withColumnRenamed("order_cnt", "下单数")
      .withColumn("下单成本",
        when(col("下单数").gt(0),
          round(col("账面消耗") / col("下单数"), 2) // 先四舍五入再转decimal
        ).otherwise(col("账面消耗"))
          .cast("decimal(10,2)")
      )
      .withColumnRenamed("from_cnt", "表单数")
      // 表单成本补充保留2位小数处理
      .withColumn("表单成本",
        when(col("表单数").gt(0),
          round(col("账面消耗") / col("表单数"), 2) // 四舍五入确保精度
        ).otherwise(col("账面消耗"))
          .cast("decimal(10,2)")
      )
      .select("时间", "媒体", "账面消耗", "下单数", "下单成本", "表单数", "表单成本")

  }

  /**
   * 处理订单数据
   *
   * @param maxTime
   * @param spark
   * @return
   */
  private def handleOrderData(maxTime: String)(implicit spark: SparkSession)
  : DataFrame = {

    logger.info(s"加载订单数据...")
    val orderDF = getOrderData(maxTime)

    logger.info(s"转化渠道数据...")
    val channelDF = getChannelData()

    logger.info(s"合并订单渠道信息...")
    val result = mergeOrderChannelData(orderDF, channelDF)

    result
  }

  /**
   * 合并订单渠道信息
   *
   * @param orderDF
   * @param channelDF
   * @return
   */
  private def mergeOrderChannelData(orderDF: DataFrame, channelDF: DataFrame): DataFrame = {

    orderDF.join(channelDF, Seq("channel"))
      .groupBy("media_name", "create_date")
      .agg(sum("order_cnt").as("order_cnt"))

  }

  /**
   * 获取渠道信息
   *
   * @param spark
   * @return
   */
  private def getChannelData()(implicit spark: SparkSession): DataFrame = {

    new TdChannelInfoWideTableService().getDF()
      .filter(col("media_name").isin(MEDIA_NAME: _*))
      .select("channel", "media_name")
      .distinct()
  }

  /**
   * 获取订单数据
   *
   * @param maxTime
   * @param spark
   * @return
   */
  private def getOrderData(maxTime: String)(implicit spark: SparkSession): DataFrame = {

    // 订单状态过滤条件
    val validStatus = List(4, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 25, 26)

    val odsTableName = "ods_salecard_sale_card_jim_di"
    val resultOrderDF = if (BaseHiveDao.getDataSource() == "tx") {
      val dorisTable = s"(select * from $odsTableName) t"
      TxCloudUtil.getDorisData(dorisTable)
    } else {
      new ToOrderService().getDF()
    }
    resultOrderDF
      .filter(filterPtDay)
      .filter(col("create_time") <= maxTime)
      .filter(col("sys_order_status").isin(validStatus: _*)) // 订单状态过滤
      .withColumn("og_pid", com.junbo.dw.scope.salecard.util.basic.regex_first_og_pid(col("url")))
      // 取溯源pid，当原始pid无值时，取pid
      .withColumn("channel", when(col("og_pid").equalTo(""), col("channel")).otherwise(col("og_pid")))
      .withColumn("create_date", date_format(col("create_time"), "yyyy-MM-dd"))
      .groupBy("channel", "create_date")
      .agg(countDistinct("sys_order_id").as("order_cnt"))
  }

  /**
   * 处理京东数据
   *
   * @param maxTime
   * @param spark
   * @return
   */
  private def handleJdData(maxTime: String)(implicit spark: SparkSession): DataFrame = {

    logger.info(s"加载京东数据...")
    var jdDF = getJdData(maxTime)
    jdDF.select("order_time", "create_date")

    logger.info(s"转化京东数据...")
    jdDF = convertJdData(jdDF)

    jdDF
  }

  /**
   * 获取媒体数据
   *
   * @param spark
   * @return
   */
  private def getMediaData()(implicit spark: SparkSession): DataFrame = {

    new OdsBeaconWebJingmaiAdCostDiService().getDF()
      .filter(filterPtDay)
  }

  /**
   * 获取最大时间
   *
   * @param mediaDF
   * @return
   */
  def getMaxTime(mediaDF: DataFrame, tianMaoDF: DataFrame): String = {

    val tmpDF = mediaDF.select("spider_time")
      .unionByName(tianMaoDF.select("spider_time"))

    val maxTimeRows: Array[Row] = tmpDF.agg(max("spider_time").as("max_spider_time")).take(1)

    // 处理结果
    if (maxTimeRows.nonEmpty && !maxTimeRows(0).isNullAt(0)) {
      maxTimeRows(0).getAs[String]("max_spider_time")
    } else {
      ""
    }
  }

  /**
   * 转化媒体数据
   *
   * @param mediaDF
   * @param spark
   * @return
   */
  private def convertMediaData(mediaDF: DataFrame)(implicit spark: SparkSession): DataFrame = {

    val win = Window.partitionBy("account").orderBy(desc("batch_no"))

    mediaDF.filter(col("account").isin(this.MEDIA_ACCOUNT: _*))
      // 取最新一条数据
      .withColumn("rn", row_number().over(win))
      .filter(col("rn").equalTo(this.LEQ_NUM))
      .withColumn("media_name", when(col("account").equalTo("CherryGZ1212"), lit("京东手机自营"))
        .when(col("account").equalTo("gzjunjue"), lit("京东骏爵"))
        .when(col("account").equalTo("京东互联运营商专营店"), lit("京东互联")))
      .withColumn("create_date", col("date"))
      .groupBy("create_date", "media_name")
      .agg(sum("total").as("amount"))
  }

  /**
   * 获取京东数据
   *
   * @param maxTime
   * @param spark
   * @return
   */
  private def getJdData(maxTime: String)(implicit spark: SparkSession): DataFrame = {

    var whereSql = "where order_time>='" + paramStartTimeString + "'"
    whereSql += "and order_time<='" + paramEndTimeString + " 23:59:59'"
    whereSql += "and order_time<='" + maxTime + "'"
    whereSql += "and media_code in ('M0226','M0494','M0495')"
    val odsTableName = "ods_salecard_jd_push_record_di"
    val dorisTable = s"(select * from $odsTableName $whereSql) t"
    TxCloudUtil.getDorisData(dorisTable)
      .withColumn("create_date", date_format(col("order_time"), "yyyy-MM-dd"))
  }

  /**
   * 转化京东数据
   *
   * @param jdDF
   * @param spark
   * @return
   */
  private def convertJdData(jdDF: DataFrame)(implicit spark: SparkSession): DataFrame = {

    jdDF.groupBy("create_date", "media_code")
      .agg(countDistinct("jd_order_id").as("from_cnt"))
      .withColumn("amount", when(col("media_code").equalTo("M0226"), col("from_cnt") * this.M0226_PRICE)
        .when(col("media_code").equalTo("M0494"), col("from_cnt") * this.M0494_PRICE)
        .when(col("media_code").equalTo("M0495"), col("from_cnt") * this.M0495_PRICE))
      // 规整媒体名称
      .withColumn("media_name", when(col("media_code").equalTo("M0226"), lit("京东手机自营"))
        .when(col("media_code").equalTo("M0494"), lit("京东骏爵"))
        .when(col("media_code").equalTo("M0495"), lit("京东互联")))
      .select("create_date", "media_name", "amount", "from_cnt")
  }

  // 清理路径（支持本地file://和cosn://）
  private def cleanPath(path: String)(implicit spark: SparkSession): Unit = {
    logger.info(s"开始清理路径：$path")
    try {
      // 获取Hadoop配置（包含cosn的配置）
      val hadoopConf = spark.sparkContext.hadoopConfiguration
      // 根据路径获取对应的文件系统（自动识别file://或cosn://）
      val fs = FileSystem.get(new Path(path).toUri, hadoopConf)
      val targetPath = new Path(path)

      // 若路径存在则删除（递归删除子目录和文件）
      if (fs.exists(targetPath)) {
        fs.delete(targetPath, true) // true表示递归删除
        logger.info(s"路径清理成功：$path")
      } else {
        logger.info(s"路径不存在，无需清理：$path")
      }
    } catch {
      case e: Exception =>
        logger.error(s"路径清理失败：$path，原因：${e.getMessage}", e)
        throw e // 清理失败时终止任务，避免脏数据
    }
  }
}
