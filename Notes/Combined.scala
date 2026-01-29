// ================== DwAnalyticsApp.scala ==================
/*============================================
 * filename :   DwAnalyticsApp.scala
 * author   :   tangf
 * date     :   2023/07/18
 * desc     :   分析启动器
 * version  :   2.0.0
 * Copyright (c) 2023-Junbo www.gzjunbo.net
==============================================*/

package com.junbo.dw.context

import com.junbo.dw.framework.app.{AppBase, DwAnalyticsAppBase}
import com.junbo.dw.scope.mcn.{TestApp, TestApp2}
import com.junbo.dw.scope.mcn.applet.ScopeSyncMcnPageAnalyseReportDi
import com.junbo.dw.scope.mcn.douyin.ads.AdsJunBoDouYinLittleYellowCarIncomeDi
import com.junbo.dw.scope.mcn.kuaishoustar.dim._
import com.junbo.dw.scope.mcn.xingtu.dim._
import com.junbo.dw.scope.mcn.kuaishoustar.etl._
import com.junbo.dw.scope.mcn.kuaishoustar.notification._
import com.junbo.dw.scope.mcn.kuaishoustar.tm._
import com.junbo.dw.scope.mcn.xingtu.notification._
import com.junbo.dw.scope.mcn.xingtu.td._
import com.junbo.dw.scope.mcn.xingtu.tm._
import com.junbo.dw.scope.mcn.xingtu_star_task.di._
import com.junbo.dw.scope.mcn.xingtu_star_task.etl._


/**
 * 分析入口应用
 * 该应用含有标准使用模板
 *
 * @author tangfan 2023-07-18 16:02
 */
object DwAnalyticsApp extends DwAnalyticsAppBase {
  override val appList: Map[Symbol, AppBase] = Map(
    'ScopeMcnMaterialTable -> ScopeMcnMaterialTable,
    'scopeMcnRebuidDi -> ScopeMcnRebuidDi,
    'ScopeMcnRebuidDim -> ScopeMcnRebuidDim,
    'DimMcnStarInfoImportTableDf -> DimMcnStarInfoImportTableDf,
    'scopeXingTuAnalysisDi -> ScopeXingTuAnalysisDi,
    'ScopeMcnNotification -> ScopeMcnNotification,
    'ScopeStarInfoWideTable -> ScopeStarInfoWideTable,
    'ScopeMcnXingTuETL -> ScopeMcnXingTuETL,
    'ScopeMcnOrderStat -> ScopeMcnOrderStat,
    'ScopeTouTiaoMaterial -> ScopeTouTiaoMaterial,
    'ScopeMcnUserPurchaseAnalysis -> ScopeMcnUserPurchaseAnalysis,
    'ScopeMcnXingTuMaterialTable -> ScopeMcnXingTuMaterialTable,
    'AdsBiMcnAnchorCommercialStatsDi -> AdsBiMcnAnchorCommercialStatsDi,
    'AdsBiXingtuCommissionSettlementDi -> AdsBiXingtuCommissionSettlementDi,

    //  星图星任务-直播
    'scopeMcnXingTuQuickTaskLiveTaskETL -> ScopeMcnXingTuQuickTaskLiveTaskETL,
    'scopeMcnXingTuQuickTaskLiveOrderETL -> ScopeMcnXingTuQuickTaskLiveOrderETL,
    'scopeMcnXingTuQuickTaskLiveOrderDi -> ScopeMcnXingTuQuickTaskLiveOrderDi,
    'scopeMcnXingTuQuickTaskLiveLinkDi -> ScopeMcnXingTuQuickTaskLiveLinkDi,
    'ScopeMcnXingTuQuickTaskLiveOrderDailyDataETL -> ScopeMcnXingTuQuickTaskLiveOrderDailyDataETL,

    //  星图星任务-视频
    'scopeQuickTaskVideoTaskETL -> ScopeMcnXingTuQuickTaskVideoTaskETL,
    'scopeQuickTaskVideoOrderETL -> ScopeMcnXingTuQuickTaskVideoOrderETL,
    'scopeQuickTaskVideoOrderDailyDataETL -> ScopeMcnXingTuQuickTaskVideoOrderDailyDataETL,
    'scopeQuickTaskVideoOrderDi -> ScopeMcnXingTuQuickTaskVideoOrderDi,
    'scopeQuickTaskVideoLinkDi -> ScopeMcnXingTuQuickTaskVideoLinkDi,

    // 快手聚星
    'ScopeKsStarVideoTaskETL -> ScopeKsStarVideoTaskETL,
    'ScopeKsStarLiveETL -> ScopeKsStarLiveETL,
    'ScopeKuaiShouStarFullLinkDi -> ScopeKuaiShouStarFullLinkDi,
    'ScopeKsStarSupplementOrderDim -> ScopeKsStarSupplementOrderDim,
    'ScopeKsStarVideoTaskDim -> ScopeKsStarVideoTaskDim,
    'ScopeKuaiShouStarETL -> ScopeKsStarLiveETL,
    'ScopeKuaiShouStartBiAlarm -> ScopeKuaiShouStartBiAlarm,
    'ScopeKuaiShouStartNotification -> ScopeKuaiShouStartNotification,
    'ScopeKuaiShouStarDi -> ScopeKuaiShouStarDi,
    'ScopeKuaiShouStartBiTable -> ScopeKuaiShouStartBiTable,
    'ScopeKuaiShouStarOrderWideTable -> ScopeKuaiShouStarOrderWideTable,
    'ScopeKuaiShouStarVideoTaskReport -> ScopeKuaiShouStarVideoTaskReport,
    'ScopeMcnFullLinkConversionDi -> ScopeMcnFullLinkConversionDi,
    'DimMcnStarInfoScanDf -> DimMcnStarInfoScanDf,

    // MCN落地页
    'scopeSyncMcnPageAnalyseReportDi -> ScopeSyncMcnPageAnalyseReportDi,
    'TestApp -> TestApp,
    'TestApp2 -> TestApp2,

    // 抖音小黄车
    'AdsJunBoDouYinLittleYellowCarIncomeDi -> AdsJunBoDouYinLittleYellowCarIncomeDi,
  )
}


// ================== ScopeMcnMaterialTable.scala ==================
package com.junbo.dw.scope.mcn.xingtu.tm

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.basis.basic.{cardOrderStatusList, getProductTypeStr, replaceComma}
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.mcn.xingtu.dim.ScopeStarInfoWideTable.getImportStarInfo
import com.junbo.dw.scope.mcn.xingtu.tm.ScopeMcnOrderStat.handleMcnData
import com.junbo.dw.service.analyse.mcn.{TdMcnDrswgxEffectTimeService, TdMcnXingTuETLService, TdStarInfoWideTableCommercialService, TdStarInfoWideTableETLService, TmMcnMaterialTableDiService}
import com.junbo.dw.service.fullbusiness.FullBusinessIncomeService
import com.junbo.dw.service.media.kuaishou.star.td.{TdKuaiShouStarVideoTaskDimService, TdKuaiShouStarVideoTaskService}
import com.junbo.dw.service.media.kuaishou.star.tm.TmKuaishouStartDiService
import com.junbo.dw.service.salecard.di.SalecardOrderTopicService
import com.junbo.dw.service.salecard.td.{TdChannelInfoWideTableService, TdSalecardProductWideTableService}
import com.junbo.dw.service.salecard.{AccountService, RebateService}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions.{sum, _}
import org.apache.spark.sql.types._
import org.apache.spark.sql.{DataFrame, Dataset, Row, SaveMode, SparkSession}

/**
 * 作者：kzj
 * <p> 时间:2023-09-22
 * <p> 需求文档：https://gz-junbo.feishu.cn/sheets/PWflsJmxJhjp1gtcYlXcnZPInWe?sheet=A9S9CE
 * <p> https://docs.qq.com/sheet/DU0lYbEd2V29ackFh?tab=i0b0yz&_t=1695805429213
 */
object ScopeMcnMaterialTable extends AppBase{
  override val appName: String = "MCN素材日表"
  val filterOldMedia = col("old_media_name").isin("快手聚星","星图")
  val filterMedia = col("media_name").isin("快手聚星","星图")

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    // 快手聚星
    val tdKuaiShouStarVideoTask = new TdKuaiShouStarVideoTaskService().getDF().filter(filterPtDay)
    val kuaishouStartDi = new TmKuaishouStartDiService().getDF()
    val KuaiShouStarVideoTaskDim = new TdKuaiShouStarVideoTaskDimService().getDF()

    // 维度信息表
    val accountDF = new AccountService().getDF()
    val channelInfoWideTable = new TdChannelInfoWideTableService().getDF()
    val productWideTable = new TdSalecardProductWideTableService().getDF()
    val talentContentRelation =  spark.read.table("TO_TALENT_CONTENT_RELATION")
    val commercial = handleMcnData().filter(col("cop_type").contains("短视频"))
      .withColumnRenamed("COMMERCIAL_NAME", "COMMERCIAL_NAME_DRSWGX")
      // 拉链表使用日期区间字段
      .select("MAIN_CHANNEL", "EFFECT_START_TIME", "EFFECT_END_TIME", "COMMERCIAL_NAME_DRSWGX")

    val commercialWide = new TdStarInfoWideTableCommercialService().getDF()
      .filter(col("clean_cop_type").equalTo("短视频"))
      .withColumnRenamed("COMMERCIAL_NAME","COMMERCIAL_NAME_WIDE")
      .withColumnRenamed("EFFECT_TIME","EFFECT_TIME_MONTH")
      .select("anchor_uid","EFFECT_TIME_MONTH", "COMMERCIAL_NAME_WIDE", "BUSINESS_NAME")

    val starInfo: DataFrame = new TdStarInfoWideTableETLService().getDF().filter(col("clean_cop_type").equalTo("短视频"))
      .select("ANCHOR_UID",  "BUSINESS_NAME","FIRST_TAG_NAME","SECOND_TAG_NAME")
    val rebate: DataFrame = new RebateService().getDF().filter(filterPtDay)
      .select("ST_TM","ACCOUNT_ID","REBATE","BOOST_REBATE")

    // 订单域表
    val fullBusinessDF = new FullBusinessIncomeService().getDF().filter(filterPtDay)

    val salecardOrderTopic = new SalecardOrderTopicService().getDF().filter(filterPtDay)
    val channelConsume: DataFrame = spark.read.table("ds116059_channel_consume_details")

    // 星图
    val mcnXingTuETLDF = new TdMcnXingTuETLService().getDF().filter(filterPtDay)


    val consume = increaseConsume(channelConsume,paramStartTimeString,paramEndTimeString)
    val videoTaskResult = kuaiShouStarVideoTaskResult(tdKuaiShouStarVideoTask)
    val supplementOrderResult = kuaishouStartDiHandle(kuaishouStartDi)
    val xingtuTaskResultDF = xingtuTaskResult(mcnXingTuETLDF,consume)
    val incomeDataResult = incomeHandle(fullBusinessDF)
    val orderData = orderStat(salecardOrderTopic)
    val channelInfoData: DataFrame = channelInfo( channelInfoWideTable, talentContentRelation, productWideTable)


    paramStartTimeString = DateTimeUtil.getDateString(paramStartTimeString,2)
    val mcnMaterialTableDiResultData = mcnMaterialTableDiResult(videoTaskResult, supplementOrderResult,
      incomeDataResult, xingtuTaskResultDF, orderData, commercial, commercialWide, consume, KuaiShouStarVideoTaskDim,
      accountDF, channelInfoData, starInfo, rebate)
      .filter(col("ST_TM").between(paramStartTimeString,paramEndTimeString))

    mcnMaterialTableDiResultData.cache()
    val mcnMaterialTableDiService = new TmMcnMaterialTableDiService()
    insertDF(mcnMaterialTableDiResultData, mcnMaterialTableDiService)
    insertTiDB(mcnMaterialTableDiResultData, mcnMaterialTableDiService)
    mcnMaterialTableDiService.syncFineData()

    // 测试
//    val tableName = "TM_MCN_MATERIAL_TABLE_DI_TEST"
//    mcnMaterialTableDiResultData.select(spark.read.table(tableName).schema.fieldNames.map(col): _*)
//        .write.mode(SaveMode.Overwrite).insertInto(tableName)
    mcnMaterialTableDiResultData.unpersist()
  }

  /**
   * 快手聚星视频任务统计
   * @param kuaiShouStarVideoTask
   * @return
   */
  def kuaiShouStarVideoTaskResult(kuaiShouStarVideoTaskCleanResult : Dataset[Row]):DataFrame ={
    val newkuaiShouStarVideoTaskWindow = Window.partitionBy("order_id").orderBy(col("ST_TM").desc)

    val videoTaskResult = kuaiShouStarVideoTaskCleanResult
      .filter(col("order_status").isin(22,31) or (col("order_id").isin("881603240053715904") and col("order_status").isin(41))) //订单成功

      // 计算每日新增值
      .withColumn("play_add",  coalesce(col("play") - lead(col("play"), 1,0).over(newkuaiShouStarVideoTaskWindow),lit(0)))
      .withColumn("item_impression_cnt_add",  coalesce(col("item_impression_cnt") - lead(col("item_impression_cnt"), 1,0).over(newkuaiShouStarVideoTaskWindow),lit(0)))
      .withColumn("item_click_cnt_add",  coalesce(col("item_click_cnt") - lead(col("item_click_cnt"), 1,0).over(newkuaiShouStarVideoTaskWindow),lit(0)))
      .withColumn("evocation_cnt_add",  coalesce(col("evocation_cnt") - lead(col("evocation_cnt"), 1,0).over(newkuaiShouStarVideoTaskWindow),lit(0)))
      .withColumn("admire_add",  coalesce(col("admire") - lead(col("admire"), 1,0).over(newkuaiShouStarVideoTaskWindow),lit(0)))
      .withColumn("comment_add",  coalesce(col("comment") - lead(col("comment"), 1,0).over(newkuaiShouStarVideoTaskWindow),lit(0)))
      .withColumn("play_5s_cnt_add",  coalesce(col("play_5s_cnt") - lead(col("play_5s_cnt"), 1,0).over(newkuaiShouStarVideoTaskWindow),lit(0)))
      .withColumn("play_end_cnt_add",  coalesce(col("play_end_cnt") - lead(col("play_end_cnt"), 1,0).over(newkuaiShouStarVideoTaskWindow),lit(0)))
      .withColumn("user_cnt_add",  coalesce(col("user_cnt") - lead(col("user_cnt"), 1,0).over(newkuaiShouStarVideoTaskWindow),lit(0)))
      .withColumn("clue_cnt_add",lit(0))
      .withColumn("share_add",lit(0))
      .withColumn("interaction_cnt_add",lit(0))

      .withColumnRenamed("user_id","anchor_uid")
      .withColumnRenamed("advertiser_id","account_id")
      .withColumn("media_name",lit("快手聚星"))
      .select("ST_TM","order_id", "account_id","pid", "media_name","order_status","caption", "play_add", "item_impression_cnt_add", "item_click_cnt_add", "evocation_cnt_add", "admire_add", "comment_add",
        "play_5s_cnt_add", "play_end_cnt_add", "user_cnt_add", "clue_cnt_add", "share_add", "interaction_cnt_add","avg_uv_duration"
      )
      .distinct()
    videoTaskResult
  }

  /**
   * 快手助推订单结果
   * @param kuaishouSupplementOrder
   * @return
   */
  def kuaishouStartDiHandle(kuaishouStartDi : Dataset[Row]):DataFrame={

    val supplementOrderResult = kuaishouStartDi
      .withColumn("ST_TM",date_format(col("ST_TM"),"yyyy-MM-dd").cast(DateType))
      .groupBy("ST_TM","order_id")
      .agg(
        sum("PLAY_DIFF").as("view"),
        sum("ACTION_DIFF").as("action"),
        sum("SUBMISSIONS_NUMBER_DIFF").as("submissions_number"),
        sum("CONSUME_AMOUNT_DIFF").as("consume_amount"),
        sum("PLAYED3S_CNT_DIFF").as("played3s_cnt_add")
      )
      .select( "ST_TM","order_id", "view", "action", "submissions_number", "consume_amount","played3s_cnt_add")

    supplementOrderResult
  }

  /**
   * 星图数据统计
   * @param mcnXingTuETLDF
   * @return
   */
  def xingtuTaskResult(mcnXingTuETLDF:DataFrame,consume:DataFrame):DataFrame={
    mcnXingTuETLDF
      .filter(col("cop_type").contains("短视频"))
      .withColumnRenamed("LIVE_ROOM_ID","ORDER_ID")
      .withColumnRenamed("CHALLENGE_ID","TASK_ID")
      .withColumnRenamed("TITLE","CAPTION")
      .withColumnRenamed("ANCHOR_NAME","STAR_NAME")
      .withColumnRenamed("START_TIME","STAR_RELEASE_TIME")
      .withColumnRenamed("TASK_CREATE_TIME","CREATION_TIME")
      .withColumnRenamed("LIKE_AMOUNT_ADD","ADMIRE_ADD")
      .withColumnRenamed("COMMENTS_AMOUNT_ADD","COMMENT_ADD")
      .withColumnRenamed("SHARE_AMOUNT_ADD","SHARE_ADD")
      .withColumnRenamed("COMPONENT_ACTIONS_ADD","ITEM_CLICK_CNT_ADD")
      .withColumnRenamed("COMPONENT_DISPLAY_ADD","ITEM_IMPRESSION_CNT_ADD")
      .withColumnRenamed("COMPLETION_CNT_ADD","PLAY_END_CNT_ADD")
      .withColumnRenamed("BUDGET","AMOUNT")
      .withColumnRenamed("AVERAGE_PLAY_TIME","AVG_UV_DURATION")
      .withColumnRenamed("CLUE_CNT","SUBMISSIONS_NUMBER")
      .withColumnRenamed("CHANNEL","PID")
      .withColumn("USER_CNT_ADD",lit(0).cast(IntegerType))
      .withColumn("CLUE_CNT_ADD",lit(0).cast(IntegerType))

      .withColumn("view",lit(0).cast(IntegerType))
      .withColumn("action",lit(0).cast(IntegerType))
      .withColumn("consume_amount",lit(0).cast(DecimalType(18,4)))
      .withColumn("played3s_cnt_add",lit(0).cast(IntegerType))
      .withColumn("play_5s_cnt_add",lit(0).cast(IntegerType))
      .withColumn("order_status",lit(0).cast(IntegerType))
      .withColumn("evocation_cnt_add",lit(0).cast(IntegerType))
      .withColumn("media_name",lit("星图"))

      .withColumn("consume_time",date_format(col("star_release_time"),"yyyy-MM-dd").cast(DateType))
      .join(consume, Seq("consume_time", "pid","media_name"), "left")
      .withColumn("AMOUNT",
        when(col("cop_type").contains("CPA"),col("MEDIA_CONSUME"))
        .when(col("cop_type").contains("一口价") and col("AMOUNT").equalTo(0),col("MEDIA_CONSUME"))
          .otherwise(col("AMOUNT")))
      .na.fill(0)
      .select("ST_TM","ORDER_ID","TASK_ID","PID","MEDIA_NAME","ACCOUNT_ID","CAPTION","ANCHOR_UID","STAR_NAME","STAR_RELEASE_TIME","CREATION_TIME",
        "PLAY_ADD","ADMIRE_ADD","COMMENT_ADD","SHARE_ADD","CLUE_CNT_ADD","ITEM_CLICK_CNT_ADD","ITEM_IMPRESSION_CNT_ADD","PLAY_END_CNT_ADD","INTERACTION_CNT_ADD",
        "AVG_UV_DURATION","AMOUNT","USER_CNT_ADD", "VIEW", "ACTION", "SUBMISSIONS_NUMBER", "CONSUME_AMOUNT","PLAYED3S_CNT_ADD","PLAY_5S_CNT_ADD","ORDER_STATUS","EVOCATION_CNT_ADD"
      )
      .distinct()
    }


  /**
   * 处理收入
   * @param fullBusinessDF
   * @return
   */
  def incomeHandle(fullBusinessDF:DataFrame):DataFrame={

    fullBusinessDF
      .filter(filterOldMedia)
      .withColumn("PID", when(col("OG_PID").isNotNull and col("OG_PID").notEqual(""), col("OG_PID"))
        .otherwise(col("PID")))
      .withColumn("ST_TM",date_format(col("ST_TM"),"yyyy-MM-dd").cast(DateType))
      .withColumn("MEDIA_NAME",col("OLD_MEDIA_NAME"))
      .groupBy("ST_TM",    "PID","MEDIA_NAME")
      .agg(
        sum("ORDER_CNT").as("ORDER_CNT"), //下单数
        sum("FILL_CNT").as("FILL_CNT"), //填单数
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"), //全量有效数
        sum("ACTIVE_CNT").as("ACTIVE_CNT"), //激活数
        sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"), //预测激活数
        sum("ACTIVATE_INCOME").as("INCOME"), //收入
        sum("PRED_ACTIVATE_INCOME").as("PRED_INCOME"),//预测收入
        sum("TAIL_INCOME").as("TAIL_INCOME"), // 尾量收入
        sum("PROMOTE_RECHARGE_COST").as("PROMOTE_RECHARGE_COST"), //  促充值或促留存成本
        sum("PROMOTE_ACTIVE_COST").as("PROMOTE_ACTIVE_COST"), // 促激活成本
        sum("CUS_COMPLAIN_COST").as("CUS_COMPLAIN_COST"), // 客诉成本
        sum("SUPPLEMENT_COST").as("SUPPLEMENT_COST"), // 刷单成本
        sum("SERVICE_CHARGE").as("SERVICE_CHARGE") // 服务费
      )
  }



  /**
   * 订单统计
   * @return
   */
  def orderStat(salecardOrderTopic:DataFrame):DataFrame={
    val filterFlow = col("PRODUCT_TYPE_STR").isin("组合包")

    val flowOrderData = salecardOrderTopic
      .filter(filterFlow)
      .filter(filterOldMedia)
      .withColumn("ST_TM",date_format(col("ST_TM"),"yyyy-MM-dd").cast(DateType))
      .withColumnRenamed("OG_PID", "PID")
      .withColumn("MEDIA_NAME",col("OLD_MEDIA_NAME"))

      .groupBy("ST_TM","PID","media_name")
      .agg(
        countDistinct(when(col("IS_PUSH_MEDIA").equalTo(6), col("sys_order_id"))).as("deduct_order"), //组合包扣量表单数
        countDistinct(when(col("IS_PUSH_MEDIA").equalTo(4), col("sys_order_id"))).as("increase_order"), //组合包增量表单数
        countDistinct(when(col("IS_PUSH_MEDIA").equalTo(6) and col("sys_order_status").isin(7,14,22), col("sys_order_id"))).as("deduct_success_order"), //组合包扣量成功数
        countDistinct(when(col("IS_PUSH_MEDIA").equalTo(4) and !col("sys_order_status").isin(7,14,22), col("sys_order_id"))).as("increase_fail_order") //组合包增量非成功数
      )

    val filterSaleCard = col("PRODUCT_TYPE_STR").isin("号卡")
    val salecardOrderData = salecardOrderTopic
      .filter(filterSaleCard)
      .filter(filterOldMedia)
      .withColumn("ST_TM",date_format(col("ST_TM"),"yyyy-MM-dd").cast(DateType))
      .withColumnRenamed("OG_PID", "PID")
      .withColumn("MEDIA_NAME",col("OLD_MEDIA_NAME"))
      .groupBy("ST_TM","pid","media_name")
      .agg(
        countDistinct(when(col("IS_PUSH_MEDIA").equalTo(0), col("sys_order_id"))).as("deduct_order"), //号卡扣量表单数
        countDistinct(when(col("IS_PUSH_MEDIA").equalTo(0) and col("sys_order_status").isin(cardOrderStatusList:_*), col("sys_order_id"))).as("deduct_success_order") //号卡扣量成功数
      )
      .withColumn("increase_order",lit(0))
      .withColumn("increase_fail_order",lit(0))

    flowOrderData.unionByName(salecardOrderData)
  }


  /**
   * 退款金额消耗
   * @param channelConsume
   * @return
   */
  def increaseConsume(channelConsume:DataFrame,startTime:String,endTime:String):DataFrame={
    val consumeWindow = Window.partitionBy("pid","consume_time","media_name").orderBy(col("update_time").desc)

    print(startTime,endTime)
    channelConsume
      .filter(filterMedia)
      .withColumn("consume_time",date_format(col("consume_time"),"yyyy-MM-dd").cast(DateType))
      .filter(col("consume_time").between(startTime,endTime))  // 单测需要注释掉
      .withColumn("rn", row_number().over(consumeWindow))
      .filter(col("rn").equalTo(1))
      .select("consume_time","pid","media_name","media_consume")

  }

  /**
   * 渠道信息
   * @param channelInfoWideTable
   * @param talentContentRelation
   * @param productWideTable
   * @return
   */
  def channelInfo(channelInfoWideTable:DataFrame,talentContentRelation:DataFrame,productWideTable:DataFrame):DataFrame={
    val kuaiShouStarVideoTaskWindow = Window.partitionBy("pid").orderBy(col("update_time").desc)

    val newtalentContentRelation: Dataset[Row] = talentContentRelation
      .withColumn("rn", row_number().over(kuaiShouStarVideoTaskWindow))
      .filter(col("rn").equalTo(1)).drop("rn")

      .withColumn("script",replaceComma(col("script")))
      .withColumn("title",replaceComma(col("title")))
      .withColumn("content_element",replaceComma(col("content_element")))
      .withColumn("prime_time",replaceComma(col("prime_time")))
      .withColumn("test_expressiveness",replaceComma(col("test_expressiveness")))
      .withColumn("video_url",lit(""))
      .drop("first_classification")
      .drop("second_classification")


    // 匹配维度数据
    channelInfoWideTable
    .withColumnRenamed("channel","pid")
    .select("pid","product_code").distinct()
      .join(productWideTable.select("product_code","product_name","product_type").distinct(),Seq("product_code"),"left")
    .join(newtalentContentRelation, Seq("pid"), "left")
      .withColumn("product_type_str",getProductTypeStr(col("product_type")))
      .distinct()
  }


  /**
   * 结果合并
   * @param videoTaskResult
   * @param supplementOrderResult
   * @param incomeDataResult
   * @param orderData
   * @param channelInfoData
   * @param commercial
   * @param consume
   * @return
   */
  def mcnMaterialTableDiResult(videoTaskResult:DataFrame,supplementOrderResult:DataFrame,incomeDataResult:DataFrame,xingtuTaskResultDF:DataFrame,
                               orderData:DataFrame, commercial:DataFrame, commercialWide: DataFrame,consume:DataFrame, KuaiShouStarVideoTaskDim:DataFrame,accountDF:DataFrame,
                               channelInfoData:DataFrame,starInfo:DataFrame,rebate:DataFrame)(implicit spark: SparkSession):DataFrame={
    val resultWindow = Window.partitionBy("ST_TM","pid","media_name").orderBy(col("temp_sum").desc)
    val resultWindow2 = Window.partitionBy("ST_TM","pid","media_name","new_star_release_time").orderBy(asc("star_release_time"))

    val rnWindow = Window.partitionBy("order_id","media_name").orderBy(asc("ST_TM"))

    // 获取达人信息新录入表
    val (importTagDF, importCommercialDF) = getImportStarInfo()
    val starTagNew = importTagDF.filter(col("clean_cop_type").equalTo("短视频"))
    val commercialNew = importCommercialDF.filter(col("clean_cop_type").equalTo("短视频"))
      .withColumnRenamed("EFFECT_TIME", "EFFECT_TIME_MONTH")
      .select("effect_time_month", "PID", "business_name", "commercial_name_import")

    videoTaskResult
      .join(supplementOrderResult, Seq("ST_TM", "order_id"), "left")
      .join(KuaiShouStarVideoTaskDim.select("ORDER_ID","STAR_RELEASE_TIME","REAL_AMOUNT","USER_ID", "STAR_NAME","TASK_ID","CREATION_TIME").distinct(),Seq("ORDER_ID"),"left")
      .withColumnRenamed("REAL_AMOUNT","amount")
      .withColumnRenamed("USER_ID","anchor_uid")
      .unionByName(xingtuTaskResultDF)
      .join(accountDF.select("account_id","business_name","account","data_affiliation_name").distinct(),Seq("account_id"),"left")
      .withColumn("ORDER_ID",col("ORDER_ID").cast(StringType))
      .withColumn("ANCHOR_UID",col("ANCHOR_UID").cast(StringType))
      .withColumn("TASK_ID",col("TASK_ID").cast(StringType))

      // 全连接订单数据
      .join(incomeDataResult, Seq("ST_TM", "pid","media_name"), "full")
      .join(orderData, Seq("ST_TM", "pid","media_name"), "full")
      .join(channelInfoData,Seq("pid"),"left")
      .join(rebate,Seq("ST_TM", "ACCOUNT_ID"),"left")


      // 处理订单金额
      .withColumn("rn",row_number().over(rnWindow))
      .withColumn("amount",when(col("rn").equalTo(1),col("amount")).otherwise(lit(0)))

      // 处理录入的消耗金额
      .withColumn("consume_time",date_format(col("star_release_time"),"yyyy-MM-dd").cast(DateType))

      .withColumn("date_diff",datediff(col("ST_TM"),col("star_release_time")) + lit(1))
      .join(consume, Seq("consume_time", "pid","media_name"), "left")
      // 消耗金额 归到发布时间那一天，保留一个值，避免重复
      // 快手聚星 : 爬虫时间和发布时间相等
      // 星图:由于星图数据在发布时间当天可能没有爬到数据，则缺少爬虫时间和发布时间相等的 数据，采用  消耗金额 归到爬虫时间最早的那天
      .withColumn("media_consume", when(col("media_name").equalTo("快手聚星") and col("date_diff").equalTo(1),col("media_consume"))
        .when(col("media_name").equalTo("星图") and col("rn").equalTo(1),col("media_consume"))
        .otherwise(lit(0))
      )
      // 处理退款金额
      .withColumn("refund_amount",
        when(col("media_name").isin("快手聚星") ,col("media_consume"))
        .when(col("media_name").isin("星图") ,col("amount")-col("media_consume"))
          .otherwise(lit(0)))
      .na.fill(0)
      // 处理最终金额
      .withColumn("final_amount",
        when(col("media_name").isin("快手聚星") ,col("amount")+col("media_consume"))
        .when(col("media_name").isin("星图") ,col("media_consume"))
        .otherwise(lit(0)))

     // 匹配商务和标签
//      .withColumn("effect_time", date_format(col("ST_TM"), "yyyy-MM"))
//      .join(commercial, Seq("anchor_uid", "effect_time","business_name"), "left")
      // ============ 拉链表关联（使用日期范围匹配）============
      // 基于日期范围关联 TD_MCN_DRSWGX_EFFECT_TIME（拉链表）
      .join(commercial,
        col("PID") === commercial("MAIN_CHANNEL") &&
        col("ST_TM") >= commercial("EFFECT_START_TIME") &&
        col("ST_TM") <= commercial("EFFECT_END_TIME"),
        "left"
      )

      // 基于 effect_time_month 月有效时间粒度关联 宽表
      .withColumn("effect_time_month", date_format(col("ST_TM"), "yyyy-MM"))
      .join(commercialWide, Seq("effect_time_month", "anchor_uid", "business_name"),"left")

      .join(starInfo, Seq("anchor_uid", "business_name"), "left")
      // 关联 录入标签和商务名称
      .join(commercialNew, Seq("effect_time_month", "PID", "business_name"),"left")
      .join(starTagNew, Seq("business_name", "PID"),"left")
      .withColumnRenamed("FIRST_TAG_NAME","FIRST_CLASSIFICATION")
      .withColumnRenamed("SECOND_TAG_NAME","SECOND_CLASSIFICATION")
      .withColumn("commercial_name",
        when(col("commercial_name_import").isNotNull && col("commercial_name_import").notEqual(""),
          col("commercial_name_import"))
          .when(col("commercial_name_wide").isNotNull && col("commercial_name_wide").notEqual(""),
            col("commercial_name_wide"))
          .otherwise(col("commercial_name_drswgx"))
      )
      .withColumn("FIRST_CLASSIFICATION",
        when(col("tag_name_import").isNotNull && col("tag_name_import").notEqual(""),
          col("tag_name_import")).otherwise(col("FIRST_CLASSIFICATION"))
      )

      .withColumn("ST_TM",date_format(col("ST_TM"),"yyyy-MM-dd").cast(DateType))
      .withColumn("pt_day",date_format(col("ST_TM"),"yyyyMMdd").cast(StringType))
      .na.fill(0)
      .na.fill("")

      // 去除重复PID导致的订单数据重复
      .withColumn("temp_sum",col("PLAY_ADD")+col("ITEM_CLICK_CNT_ADD"))
      .withColumn("rn2", row_number().over(resultWindow))
      .withColumn("INCREASE_FAIL_ORDER",when(col("rn2").equalTo(1),col("INCREASE_FAIL_ORDER")).otherwise(lit(0)))
      .withColumn("DEDUCT_SUCCESS_ORDER",when(col("rn2").equalTo(1),col("DEDUCT_SUCCESS_ORDER")).otherwise(lit(0)))
      .withColumn("DEDUCT_ORDER",when(col("rn2").equalTo(1),col("DEDUCT_ORDER")).otherwise(lit(0)))
      .withColumn("INCREASE_ORDER",when(col("rn2").equalTo(1),col("INCREASE_ORDER")).otherwise(lit(0)))
      .withColumn("FILL_CNT",when(col("rn2").equalTo(1),col("FILL_CNT")).otherwise(lit(0)))
      .withColumn("ORDER_CNT",when(col("rn2").equalTo(1),col("ORDER_CNT")).otherwise(lit(0)))
      .withColumn("EFFECTIVE_CNT",when(col("rn2").equalTo(1),col("EFFECTIVE_CNT")).otherwise(lit(0)))
      .withColumn("ACTIVE_CNT",when(col("rn2").equalTo(1),col("ACTIVE_CNT")).otherwise(lit(0)))
      .withColumn("PRED_ACTIVE_CNT",when(col("rn2").equalTo(1),col("PRED_ACTIVE_CNT")).otherwise(lit(0)))
      .withColumn("INCOME",when(col("rn2").equalTo(1),col("INCOME")).otherwise(lit(0)))
      .withColumn("PRED_INCOME",when(col("rn2").equalTo(1),col("PRED_INCOME")).otherwise(lit(0)))

      // 处理消耗金额，退款金额，最终金额
      .withColumn("new_star_release_time",date_format(col("star_release_time"),"yyyy-MM-dd").cast(DateType))
      .withColumn("rn3", row_number().over(resultWindow2))
      .withColumn("amount",
        when(col("media_name").equalTo("快手聚星") ,col("amount"))
          .when(col("media_name").equalTo("星图") and col("rn3").equalTo(1),col("amount"))
          .otherwise(lit(0)))
      .withColumn("refund_amount",
        when(col("media_name").equalTo("快手聚星") ,col("refund_amount"))
          .when(col("media_name").equalTo("星图") and col("rn3").equalTo(1),col("refund_amount"))
          .otherwise(lit(0)))
      .withColumn("final_amount",
        when(col("media_name").equalTo("快手聚星") ,col("final_amount"))
          .when(col("media_name").equalTo("星图") and col("rn3").equalTo(1),col("final_amount"))
          .otherwise(lit(0)))

      .select("ST_TM", "DATE_DIFF","DATA_AFFILIATION_NAME", "ACCOUNT", "ACCOUNT_ID", "BUSINESS_NAME","PRODUCT_TYPE_STR", "ORDER_ID", "ANCHOR_UID", "USER_CNT_ADD", "STAR_NAME", "PRODUCT_NAME", "PID", "ORDER_STATUS","MEDIA_NAME", "CAPTION", "STAR_RELEASE_TIME", "TASK_ID",
        "CREATION_TIME", "PLAY_ADD", "ITEM_IMPRESSION_CNT_ADD", "ITEM_CLICK_CNT_ADD", "EVOCATION_CNT_ADD", "CLUE_CNT_ADD", "ADMIRE_ADD", "COMMENT_ADD", "SHARE_ADD", "PLAYED3S_CNT_ADD", "PLAY_5S_CNT_ADD", "PLAY_END_CNT_ADD",
        "INTERACTION_CNT_ADD", "AVG_UV_DURATION", "VIEW", "ACTION", "SUBMISSIONS_NUMBER", "CONSUME_AMOUNT", "INCREASE_FAIL_ORDER", "DEDUCT_SUCCESS_ORDER", "DEDUCT_ORDER", "INCREASE_ORDER", "AMOUNT", "REFUND_AMOUNT", "FINAL_AMOUNT","FILL_CNT",
        "ORDER_CNT", "EFFECTIVE_CNT", "ACTIVE_CNT", "PRED_ACTIVE_CNT", "INCOME", "PRED_INCOME","TAIL_INCOME", "PROMOTE_RECHARGE_COST", "PROMOTE_ACTIVE_COST", "CUS_COMPLAIN_COST", "SUPPLEMENT_COST", "SERVICE_CHARGE", "REBATE","BOOST_REBATE",
        "COMMERCIAL_NAME", "VIDEO_URL", "FIRST_CLASSIFICATION", "SECOND_CLASSIFICATION", "CONTENT_QUALITY", "ACCOUNT_STATUS", "SCRIPT",
        "TEST_DIRECTION", "POINT", "SELLING_POINT", "TITLE", "CONTENT_ELEMENT", "PRIME_TIME", "EXPRESSIVE", "TEST_EXPRESSIVENESS", "CONCLUSION", "pt_day")
  }
}


// ================== ScopeMcnOrderStat.scala ==================
package com.junbo.dw.scope.mcn.xingtu.tm

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.analyse.mcn.{TdMcnDrswgxEffectTimeService, TmMcnOrderService}
import com.junbo.dw.service.fullbusiness.FullBusinessIncomeService
import com.junbo.dw.service.media.kuaishou.star.td.DimMcnStarInfoImportTableDfService
import com.junbo.dw.service.salecard.to.TabChannelInfoService
import org.apache.spark.sql.expressions.{UserDefinedFunction, Window, WindowSpec}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.DateType
import org.apache.spark.sql.{DataFrame, SaveMode, SparkSession}
import org.apache.spark.storage.StorageLevel

object ScopeMcnOrderStat extends AppBase{
  override val appName: String = "商务业绩表"

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    println("=======================  清洗达人商务关系表 =======================")
    val mcnResult: DataFrame = handleMcnData()
    mcnResult.cache()

    println("=======================  处理订单汇总 =======================")
    // 旧达人关系 - 拉链表（无需窗口函数去重，数据量已经很小）
    val mcnCommercial: DataFrame = mcnResult
      .select("EFFECT_START_TIME", "EFFECT_END_TIME", "MAIN_CHANNEL",
        "COP_TYPE", "ANCHOR_NAME", "COMMERCIAL_NAME", "ANCHOR_UID")
      .withColumnRenamed("MAIN_CHANNEL", "MAIN_CHANNEL_FROM_DIM")
      .filter(!col("MAIN_CHANNEL").equalTo(""))

    // 新达人关系
    val spec2: WindowSpec = Window.partitionBy("pid").orderBy(col("order_time").desc)

    val starInfo: DataFrame = new DimMcnStarInfoImportTableDfService().getDF()
      .withColumn("rn",row_number().over(spec2))
      .filter(col("rn").equalTo(1))
      .select("pid","cop_type","star_name","star_uid","commercial_name")
      .withColumnRenamed("pid","main_channel")
      .withColumnRenamed("cop_type","star_cop_type")
      .withColumnRenamed("commercial_name","star_commercial_name")
      .filter(!col("MAIN_CHANNEL").equalTo(""))


    val pidMap = new TabChannelInfoService().getDF()
      .withColumnRenamed("tab_pid","OG_PID")
      .withColumnRenamed("pid","main_channel")
      .select("main_channel", "OG_PID").distinct()

    val income = new FullBusinessIncomeService().getDF().filter(filterPtDay)

    val result: DataFrame = stat( income,pidMap,mcnCommercial,starInfo).distinct()

    val mcnOrderService = new TmMcnOrderService()
        insertDF(result,mcnOrderService)
        insertTiDB(result,mcnOrderService)
        mcnOrderService.syncFineData()

    //测试
//    val tableName = "tm_mcn_order_test_use_zip"
//    result.select(spark.read.table(tableName).schema.fieldNames.map(col): _*)
//      .write.mode(SaveMode.Overwrite).insertInto(tableName)


    // 清除缓存资源
    mcnResult.unpersist()
    //    mcnOrderService.getDF().filter(col("pt_day").geq("20250301"))
    //      .groupBy("pt_day")
    //      .agg(count("pt_day").as("cnt"))
    //      .orderBy(desc("pt_day"))
    //      .show(100)

  }

  // 处理MCN数据 - 拉链表方案
  def handleMcnData()(implicit spark: SparkSession):DataFrame={
    val mcnData: DataFrame = spark.read.table("to_ecology_uf_mcndrswgx")
    val starInfoCommercialWin = Window.partitionBy("start_time","main_channel").orderBy(col("create_time").desc)
    val starInfoCommercialWin2 = Window.partitionBy("main_channel").orderBy(col("start_time").asc)
    val nowDate: String = DateTimeUtil.getDateStr("yyyy-MM-dd")

    mcnData
      // 清洗
      .withColumnRenamed("ksrq","START_TIME")
      .withColumnRenamed("jsrq","END_TIME")
      .withColumnRenamed("zpid","MAIN_CHANNEL")
      .withColumnRenamed("hzlx","COP_TYPE")
      .withColumnRenamed("drid","ANCHOR_UID")
      .withColumnRenamed("drnc","ANCHOR_NAME")
      .withColumnRenamed("djsw","COMMERCIAL_NAME")
      .withColumn("CREATE_TIME",
        when(col("modedatamodifydatetime").isNotNull,col("modedatamodifydatetime"))
          .otherwise(concat_ws(" ",col("modedatacreatedate"),col("modedatacreatetime")))
      )
      .withColumn("rn_repeat", row_number().over(starInfoCommercialWin))
      .filter(col("rn_repeat").isin(1))
      .select("START_TIME", "END_TIME", "MAIN_CHANNEL", "COP_TYPE", "ANCHOR_UID", "ANCHOR_NAME", "COMMERCIAL_NAME","CREATE_TIME")

      // ============ 拉链表处理 ============
      .withColumn("end_time",lead(col("start_time"),1).over(starInfoCommercialWin2))
      .withColumn("rn",row_number().over(starInfoCommercialWin2))
      // 第一条记录的生效起始时间设为 2024-01-01
      .withColumn("EFFECT_START_TIME",
        when(col("rn").equalTo(1),lit("2024-01-01"))
          .otherwise(col("START_TIME"))
      )
      // 如果是最后一条（end_time为null），生效结束时间设为当前日期；否则为下一条记录开始日期的前一天
      .withColumn("EFFECT_END_TIME",
        when(col("end_time").isNull,lit(nowDate))
          .otherwise(date_sub(col("end_time"),1))
      )
      // 标记是否是当前有效记录
      .withColumn("IS_CURRENT",
        when(col("end_time").isNull,lit(1))
          .otherwise(lit(0))
      )
      .na.fill("")
      .select("START_TIME", "EFFECT_START_TIME", "EFFECT_END_TIME", "MAIN_CHANNEL",
        "COP_TYPE", "ANCHOR_UID", "ANCHOR_NAME", "COMMERCIAL_NAME", "CREATE_TIME", "IS_CURRENT")

  }

  // 处理最终结果
  def stat(income:DataFrame,pidMap:DataFrame,mcnCommercial:DataFrame,starInfo:DataFrame)(implicit spark: SparkSession):DataFrame={

    income
      .filter(col("OLD_DATA_AFFILIATION_NAME").isin("直播代播","微信站内"))
      .groupBy("ST_TM","OG_PID","PID","OLD_MEDIA_NAME","OLD_PRODUCT_NAME","PRODUCT_NAME","TWO_MARKET_STR","IS_HIJECT_STR","ACCOUNT","ACCOUNT_ID","OLD_ACCOUNT_ID",
        "HIJECT_STATUS_STR","BUSINESS_NAME","PRODUCT_TYPE_STR","OLD_OPTIMIZER")
      .agg(
        sum("REAL_CONSUME").as("STAT_COST"),
        sum("REAL_CONSUME_COST").as("REAL_COST"),
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("ACTIVE_CNT").as("ACTIVE_CNT"),
        sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"),
        sum("ACTIVATE_INCOME").as("ACTIVATE_INCOME"),
        sum("PRED_ACTIVATE_INCOME").as("PRED_ACTIVATE_INCOME"),


        sum("PUSH_MEDIA_CNT").as("PUSH_MEDIA_CNT"),
        sum("TAIL_INCOME").as("TAIL_INCOME"),
        sum("PROMOTE_RECHARGE_COST").as("PROMOTE_RECHARGE_COST"),
        sum("PROMOTE_ACTIVE_COST").as("PROMOTE_ACTIVE_COST"),
        sum("CUS_COMPLAIN_COST").as("CUS_COMPLAIN_COST"),
        sum("SUPPLEMENT_COST").as("SUPPLEMENT_COST"),
        sum("SERVICE_CHARGE").as("SERVICE_CHARGE")

      )
      .withColumn("ST_TM", date_format(col("ST_TM"),"yyyy-MM-dd").cast(DateType))
      .withColumn("pt_day", date_format(col("ST_TM"),"yyyyMMdd"))
      .withColumnRenamed("PID","CHANNEL")

      // 处理主PID
      .join(pidMap,Seq("OG_PID"),"left")
      .withColumn("MAIN_CHANNEL",
        when(col("MAIN_CHANNEL").isNotNull,col("MAIN_CHANNEL"))
          .when(col("MAIN_CHANNEL").isNull and (col("OG_PID").isNotNull and !col("OG_PID").equalTo("")),col("OG_PID"))
          .otherwise(col("CHANNEL"))
      ).as("")

      // ============ 拉链表关联 ============
      // 只使用主PID关联商务信息（旧表 - 拉链表）
      .join(mcnCommercial,
        col("MAIN_CHANNEL") === mcnCommercial("MAIN_CHANNEL_FROM_DIM") &&
          col("ST_TM") >= mcnCommercial("EFFECT_START_TIME") &&
          col("ST_TM") <= mcnCommercial("EFFECT_END_TIME"),
        "left"
      )

      // 只使用主PID关联商务信息（新表）
      .join(starInfo, Seq("MAIN_CHANNEL"), "left")

      // 最终取值：优先使用新表，其次使用旧表
      .withColumn("COP_TYPE", when(col("STAR_COP_TYPE").isNotNull,col("STAR_COP_TYPE")).otherwise(col("COP_TYPE")))
      .withColumn("ANCHOR_NAME", when(col("STAR_NAME").isNotNull,col("STAR_NAME")).otherwise(col("ANCHOR_NAME")))
      .withColumn("COMMERCIAL_NAME", when(col("STAR_COMMERCIAL_NAME").isNotNull,col("STAR_COMMERCIAL_NAME")).otherwise(col("COMMERCIAL_NAME")))
      .withColumn("ANCHOR_UID", when(col("STAR_UID").isNotNull,col("STAR_UID")).otherwise(col("ANCHOR_UID")))

      // OLD字段保持与当前字段一致（都使用主PID的值）
      .withColumn("OLD_ANCHOR_NAME", col("ANCHOR_NAME"))
      .withColumn("OLD_COMMERCIAL_NAME", col("COMMERCIAL_NAME"))
      .withColumn("OLD_ANCHOR_UID", col("ANCHOR_UID"))


      .na.fill("未录入")
      .select("ST_TM", "OG_PID", "CHANNEL", "MAIN_CHANNEL", "OLD_MEDIA_NAME", "PRODUCT_NAME", "OLD_PRODUCT_NAME", "TWO_MARKET_STR","IS_HIJECT_STR", "ACCOUNT", "ACCOUNT_ID", "OLD_ACCOUNT_ID",
        "HIJECT_STATUS_STR","BUSINESS_NAME","PRODUCT_TYPE_STR","OLD_OPTIMIZER",
        "COP_TYPE", "OLD_ANCHOR_NAME", "OLD_COMMERCIAL_NAME", "ANCHOR_NAME", "COMMERCIAL_NAME",
        "STAT_COST", "REAL_COST", "ORDER_CNT", "ACTIVE_CNT", "PRED_ACTIVE_CNT", "ACTIVATE_INCOME", "PRED_ACTIVATE_INCOME",
        "PUSH_MEDIA_CNT", "TAIL_INCOME", "PROMOTE_RECHARGE_COST", "PROMOTE_ACTIVE_COST", "CUS_COMPLAIN_COST", "SUPPLEMENT_COST", "SERVICE_CHARGE","ANCHOR_UID","OLD_ANCHOR_UID","pt_day")
  }

}


// ================== ScopeMcnXingTuETL.scala ==================
package com.junbo.dw.scope.mcn.xingtu.td

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.basis.basic.replaceComma
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.mcn.xingtu.dim.ScopeMcnRebuidDim.{finalHandle, getDwd}
import com.junbo.dw.service.analyse.mcn.{TdAnalystsMcnDimService, TdMcnXingTuETLService, TdStarInfoWideTableETLService}
import com.junbo.dw.service.media.xingtu.to.ToTouTiaoXingtuLiveDataTopicReportService
import com.junbo.dw.service.media.{LiveChuanBoV2Service, LiveTouGaoV2Service, VideoChuanBoV2Service, VideoTouGaoV2Service}
import com.junbo.dw.service.salecard.AccountService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.{DecimalType, IntegerType, StringType}
import org.apache.spark.sql._

object ScopeMcnXingTuETL extends AppBase{
  override val appName: String = "星图数据清洗"

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val livechuanboDF = new LiveChuanBoV2Service().getDF().filter(filterPtDay) //直播一口价
    val livetougaoDF = new LiveTouGaoV2Service().getDF().filter(filterPtDay) //直播CPA
    val videochuanboDF = new VideoChuanBoV2Service().getDF().filter(filterPtDay) //短视频一口价
    val videotougaoDF = new VideoTouGaoV2Service().getDF().filter(filterPtDay) //短视频CPA

    val touTiaoXingtuLiveDataTopicReport: Dataset[Row] = new ToTouTiaoXingtuLiveDataTopicReportService().getDF().filter(filterPtDay) // 直播CPA-new

    println("==================== 维表处理 =========================")
    val appendDimDF = getDwd(livechuanboDF, livetougaoDF, videochuanboDF, videotougaoDF,touTiaoXingtuLiveDataTopicReport)

    val starInfo: DataFrame = new TdStarInfoWideTableETLService().getDF()
    val accountDF = new AccountService().getDF()

    val oldDimDF = new TdAnalystsMcnDimService().getDF()
      .select("ST_TM", "start_time", "anchor_name", "anchor_uid", "challenge_id", "live_room_id", "channel", "cop_type", "big_prod_type","account","account_id")

    val dimResult: DataFrame = finalHandle(appendDimDF,oldDimDF,starInfo,accountDF).distinct()

    dimResult.cache()
    val service = new TdAnalystsMcnDimService
    writeBackToTable(service, dimResult)


      println("==================== 事实表处理 =========================")
    paramStartTimeString = DateTimeUtil.getDateString(paramStartTimeString,2)  // 跑历史需要注释掉
    val result = xingTuClean(livechuanboDF, livetougaoDF, videochuanboDF, videotougaoDF,touTiaoXingtuLiveDataTopicReport,dimResult)
      .filter(col("ST_TM").between(paramStartTimeString,paramEndTimeString))

    val mcnXingTuETLService = new TdMcnXingTuETLService()
    insertDF(result,mcnXingTuETLService)

  }

  /**
   * 星图清洗
   * @param livechuanboDF
   * @param livetougaoDF
   * @param videochuanboDF
   * @param videotougaoDF
   * @param dimResult
   * @param spark
   * @return
   */
  def xingTuClean(livechuanboDF: DataFrame, livetougaoDF: DataFrame, videochuanboDF: DataFrame, videotougaoDF: DataFrame,touTiaoXingtuLiveDataTopicReport:DataFrame,dimResult:DataFrame)(implicit spark: SparkSession): DataFrame = {
    val columns: List[Column] = List("ST_TM",   "demand_name", "live_room_id", "title", "task_type", "task_create_time", "task_release_time", "components_id",
      "page_url", "play", "component_actions", "comments_amount", "android_downloads", "ios_downloads", "share_amount", "like_amount", "component_display",
      "convert_unit_amount", "duration", "cost", "cop_type", "expiration_time_end", "last_update_time", "conversion_cost", "interaction_rate", "completion_rate", "average_play_time", "budget",
      "completion_cnt", "interaction_cnt").map(col)


    val livetougaoWin = Window.partitionBy("start_time", "live_room_id").orderBy(col("spider_time").desc)

    // 直播CPA-新接口
    val liveCpaNew: DataFrame = touTiaoXingtuLiveDataTopicReport
      .filter(col("universal_settlement_type").equalTo("CPA"))
      .withColumnRenamed("item_id", "live_room_id")
      .withColumn("rn", row_number().over(livetougaoWin))
      .filter(col("rn").leq(1))
      .withColumn("ST_TM", date_format(col("start_time"), "yyyy-MM-dd"))
      .withColumn("cop_type", lit("直播CPA-new"))

      .withColumnRenamed("task_cate", "task_type")
      .withColumnRenamed("enter_unt", "play")
      .withColumnRenamed("component_click", "component_actions")
      .withColumnRenamed("comment", "comments_amount")
      .withColumnRenamed("clue_android", "android_downloads")
      .withColumnRenamed("clue_ios", "ios_downloads")
      .withColumnRenamed("share", "share_amount")
      .withColumnRenamed("cost", "budget")
      .withColumnRenamed("consumption", "cost")

      .withColumn("title", lit(""))
      .withColumn("task_create_time", lit(""))
      .withColumn("task_release_time", lit(""))
      .withColumn("components_id", lit(""))
      .withColumn("page_url", lit(""))

      .withColumn("like_amount", lit(0))
      .withColumn("component_display", lit(0))
      .withColumn("convert_unit_amount", lit(0))
      .withColumn("duration", lit(0))

      .withColumn("expiration_time_end", lit(""))
      .withColumn("last_update_time", lit(""))
      .withColumn("conversion_cost", lit(0))
      .withColumn("interaction_rate", lit(0))
      .withColumn("completion_rate", lit(0))
      .withColumn("average_play_time", lit(""))

      .withColumn("completion_cnt", lit(0))
      .withColumn("interaction_cnt", lit(0))
      .select(columns: _*)




    //直播CPA
    val liveCpa = livetougaoDF
      .withColumn("rn", row_number().over(livetougaoWin))
      .filter(col("rn").leq(1))
      .withColumn("ST_TM", date_format(col("start_time"), "yyyy-MM-dd"))
      .withColumn("cop_type", lit("直播CPA"))
      .withColumnRenamed("total_view_people", "play")
      .filter(col("play").isNotNull and !col("play").equalTo(""))

      .withColumn("like_amount", lit(0))
      .withColumn("component_display", lit(0))
      .withColumn("task_type", lit(""))
      .withColumn("task_release_time", lit(""))
      .withColumn("last_update_time", lit(""))
      .withColumn("conversion_cost", lit(0))
      .withColumn("interaction_rate", lit(0))
      .withColumn("completion_rate", lit(0))
      .withColumn("average_play_time", lit(0))
      .withColumn("interaction_cnt",lit(0))
      .withColumn("completion_cnt",lit(0))
      .withColumn("cost", round((col("android_downloads") + col("convert_unit_amount")) * 1.1 + col("ios_downloads") + col("convert_unit_amount") * 1.1, 2))
      .select(columns:_*)

    //直播一口价
    val livechuanWin = Window.partitionBy( "live_room_id","ST_TM").orderBy(desc("spider_time"),desc("start_time"))
    val livechuanWin2 = Window.partitionBy( "challenge_id").orderBy(desc("spider_time"),desc("start_time"))


    val liveYkj = livechuanboDF
      .withColumn("ST_TM", date_format(col("start_time"), "yyyy-MM-dd"))
      .withColumn("cop_type", lit("直播一口价"))
      .withColumnRenamed("talent_nickname", "anchor_name")
      .withColumnRenamed("challenge_name", "demand_name")
      .withColumnRenamed("video_id", "live_room_id")
      .withColumnRenamed("total_component_actions_account", "component_actions")
      .withColumnRenamed("total_comments_account", "share_amount")
      .withColumnRenamed("total_share_account", "comments_amount")
      .withColumnRenamed("totay_pay", "convert_unit_amount")
      .withColumnRenamed("total_comments_account", "comments_amount")
      .withColumnRenamed("total_view_people", "play")
      .withColumn("cost", lit(col("convert_unit_amount")))
      .withColumn("android_downloads", lit(0))
      .withColumn("ios_downloads", lit(0))
      .filter(col("play").isNotNull and !col("play").equalTo(""))

      .withColumn("rn", row_number().over(livechuanWin))
      .filter(col("rn").leq(1))

      .withColumn("rn2", row_number().over(livechuanWin2))
      .withColumn("play",when(col("rn2").equalTo(1),col("play")).otherwise(lit(0)))
      .withColumn("component_actions",when(col("rn2").equalTo(1),col("component_actions")).otherwise(lit(0)))
      .withColumn("comments_amount",when(col("rn2").equalTo(1),col("comments_amount")).otherwise(lit(0)))
      .withColumn("android_downloads",when(col("rn2").equalTo(1),col("android_downloads")).otherwise(lit(0)))
      .withColumn("ios_downloads",when(col("rn2").equalTo(1),col("ios_downloads")).otherwise(lit(0)))
      .withColumn("share_amount",when(col("rn2").equalTo(1),col("share_amount")).otherwise(lit(0)))
      .withColumn("convert_unit_amount",when(col("rn2").equalTo(1),col("convert_unit_amount")).otherwise(lit(0)))
      .withColumn("duration",when(col("rn2").equalTo(1),col("duration")).otherwise(lit(0)))
      .withColumn("cost",when(col("rn2").equalTo(1),col("cost")).otherwise(lit(0)))

      .withColumn("like_amount", lit(0))
      .withColumn("component_display", lit(0))
      .withColumn("budget", lit(0))
      .withColumn("title", lit(""))
      .withColumn("conversion_cost", lit(0))
      .withColumn("interaction_rate", lit(0))
      .withColumn("completion_rate", lit(0))
      .withColumn("average_play_time", lit(0))
      .withColumn("interaction_cnt",lit(0))
      .withColumn("completion_cnt",lit(0))

      .select(columns:_*)


    //短视频CPA
    val videoWindow = Window.partitionBy("live_room_id",  "ST_TM").orderBy(col("spider_time").desc)

    val shortVideoCpa = videotougaoDF
      .withColumn("ST_TM", date_format(col("spider_time"), "yyyy-MM-dd"))
      .withColumn("cop_type", lit("短视频CPA"))
      .withColumnRenamed("release_time", "start_time")
      .withColumnRenamed("video_picture_id", "live_room_id")
      .withColumnRenamed("android_activation", "android_downloads")
      .withColumnRenamed("ios_activation", "ios_downloads")
      .withColumnRenamed("author_name", "anchor_name")
      .withColumnRenamed("author_uid", "anchor_uid")
      .withColumnRenamed("play_amount", "play")
      .withColumnRenamed("likes_amount", "like_amount")
      .filter(col("play").isNotNull and !col("play").isin("","0"))
      .withColumn("rn", row_number().over(videoWindow))
      .filter(col("rn").equalTo(1))
      .withColumn("task_type", lit(""))
      .withColumn("task_release_time", lit(""))
      .withColumn("last_update_time", lit(""))
      .withColumn("component_display", lit(0))
      .withColumn("conversion_cost", lit(0))
      .withColumn("interaction_rate", lit(0))
      .withColumn("completion_rate", lit(0))
      .withColumn("average_play_time", lit(0))
      .withColumn("interaction_cnt",lit(0))
      .withColumn("completion_cnt",lit(0))
      .withColumn("cost", (col("android_downloads") + col("convert_unit_amount")) * 1.1 + col("ios_downloads") + col("convert_unit_amount") * 1.1)
      .select(columns:_*)




    //短视频一口价
    val shortVideoYkj = videochuanboDF
      .withColumn("ST_TM", date_format(col("spider_time"), "yyyy-MM-dd"))
      .withColumn("cop_type", lit("短视频一口价"))
      .withColumnRenamed("release_time", "start_time")
      .withColumnRenamed("video_id", "live_room_id")
      .withColumnRenamed("alue_amount", "android_downloads")
      .withColumnRenamed("talent_nickname", "anchor_name")
      .withColumnRenamed("play_amount", "play")
      .withColumnRenamed("totay_pay", "convert_unit_amount")
      .withColumnRenamed("comment_amount", "comments_amount")
      .withColumnRenamed("video_name", "title")
      .withColumnRenamed("budget_amount", "budget")
      .filter(col("play").isNotNull and !col("play").isin("","0"))
      .withColumn("rn", row_number().over(videoWindow))
      .filter(col("rn").equalTo(1))
      .withColumn("ios_downloads", lit(0))
      .withColumn("cost", (col("android_downloads") + col("convert_unit_amount")) * 1.1 + col("ios_downloads") + col("convert_unit_amount") * 1.1)
      .withColumn("completion_rate", regexp_replace(col("completion_rate"),"%","").cast(DecimalType(18,6)) / 100)
      .withColumn("interaction_rate", regexp_replace(col("interaction_rate"),"%","").cast(DecimalType(18,6)) / 100)
      .withColumn("completion_cnt",col("completion_rate")*col("play"))
      .withColumn("interaction_cnt",lit(0))

      .select(columns:_*)



    // 多个渠道保留唯一最新的直播记录
    val winLive= Window.partitionBy("live_room_id").orderBy(col("cop_type").asc,col("ST_TM").desc)
    val liveData: DataFrame = liveCpa.unionByName(liveYkj).unionByName(liveCpaNew)
      .withColumn("rn", row_number().over(winLive))
      .filter(col("rn").equalTo(1)).drop("rn")

    val winShortVideo = Window.partitionBy("live_room_id", "ST_TM").orderBy(col("cop_type").asc,col("ST_TM").desc)
    val shortVideoData: DataFrame = shortVideoYkj.unionByName(shortVideoCpa)
      .withColumn("rn", row_number().over(winShortVideo))
      .filter(col("rn").equalTo(1)).drop("rn")

    val subWindow = Window.partitionBy("cop_type","live_room_id", "start_time").orderBy(col("ST_TM"))
    liveData.unionByName(shortVideoData)
      .join(dimResult.select("live_room_id","start_time","anchor_name","anchor_uid","challenge_id","account","account_id").distinct(),Seq("live_room_id"),"left")
      .withColumn("play",col("play").cast(IntegerType))
      .withColumn("component_actions",col("component_actions").cast(IntegerType))
      .withColumn("comments_amount",col("comments_amount").cast(IntegerType))
      .withColumn("android_downloads",col("android_downloads").cast(IntegerType))
      .withColumn("ios_downloads",col("ios_downloads").cast(IntegerType))
      .withColumn("share_amount",col("share_amount").cast(IntegerType))
      .withColumn("convert_unit_amount",col("convert_unit_amount").cast(DecimalType(18,6)))
      .withColumn("duration",col("duration").cast(DecimalType(18,6)))
      .withColumn("like_amount",col("like_amount").cast(IntegerType))
      .withColumn("component_display",col("component_display").cast(IntegerType))
      .withColumn("completion_cnt",col("completion_cnt").cast(IntegerType))
      .na.fill(0)

      // 星图的指标数据都是累计值，所以需要相邻日期的记录进行相减获得新增值
      .withColumn("play_add", coalesce(col("play") - lag(col("play"), 1, 0).over(subWindow), lit(0)))
      .withColumn("component_actions_add", coalesce(col("component_actions") - lag(col("component_actions"), 1, 0).over(subWindow), lit(0)))
      .withColumn("comments_amount_add", coalesce(col("comments_amount") - lag(col("comments_amount"), 1, 0).over(subWindow), lit(0)))
      .withColumn("android_downloads_add", coalesce(col("android_downloads") - lag(col("android_downloads"), 1, 0).over(subWindow), lit(0)))
      .withColumn("ios_downloads_add", coalesce(col("ios_downloads") - lag(col("ios_downloads"), 1, 0).over(subWindow), lit(0)))
      .withColumn("share_amount_add", coalesce(col("share_amount") - lag(col("share_amount"), 1, 0).over(subWindow), lit(0)))
      .withColumn("convert_unit_amount_add", coalesce(col("convert_unit_amount") - lag(col("convert_unit_amount"), 1, 0).over(subWindow), lit(0)))
      .withColumn("duration_add", coalesce(col("duration") - lag(col("duration"), 1, 0).over(subWindow), lit(0)))
      .withColumn("like_amount_add", coalesce(col("like_amount") - lag(col("like_amount"), 1, 0).over(subWindow), lit(0)))
      .withColumn("component_display_add", coalesce(col("component_display") - lag(col("component_display"), 1, 0).over(subWindow), lit(0)))
      .withColumn("completion_cnt_add", coalesce(col("completion_cnt") - lag(col("completion_cnt"), 1, 0).over(subWindow), lit(0)))

      // 直播的数据只有当天的，不需要新增值
      .withColumn("play_add", when(col("cop_type").contains("短视频"),col("play_add")).otherwise(lit(0)))
      .withColumn("component_actions_add", when(col("cop_type").contains("短视频"),col("component_actions_add")).otherwise(lit(0)))
      .withColumn("comments_amount_add", when(col("cop_type").contains("短视频"),col("comments_amount_add")).otherwise(lit(0)))
      .withColumn("android_downloads_add", when(col("cop_type").contains("短视频"),col("android_downloads_add")).otherwise(lit(0)))
      .withColumn("ios_downloads_add", when(col("cop_type").contains("短视频"),col("ios_downloads_add")).otherwise(lit(0)))
      .withColumn("share_amount_add", when(col("cop_type").contains("短视频"),col("share_amount_add")).otherwise(lit(0)))
      .withColumn("convert_unit_amount_add", when(col("cop_type").contains("短视频"),col("convert_unit_amount_add")).otherwise(lit(0)))
      .withColumn("duration_add", when(col("cop_type").contains("短视频"),col("duration_add")).otherwise(lit(0)))
      .withColumn("like_amount_add", when(col("cop_type").contains("短视频"),col("like_amount_add")).otherwise(lit(0)))
      .withColumn("component_display_add", when(col("cop_type").contains("短视频"),col("component_display_add")).otherwise(lit(0)))
      .withColumn("completion_cnt_add", when(col("cop_type").contains("短视频"),col("completion_cnt_add")).otherwise(lit(0)))
      .withColumn("interaction_cnt_add",lit(0))

      .withColumn("title",replaceComma(col("title")))
      .withColumn("page_id", regexp_extract(col("page_url"), "id=(.+?)(&|#|h|$|_)", 1))
      .withColumn("channel", regexp_extract(col("demand_name"), "=(\\d+)", 1))
      .withColumn("clue_cnt", when(col("cop_type").contains("短视频"), col("android_downloads_add") + col("ios_downloads_add"))
        .when(col("cop_type").contains("直播"), col("android_downloads") + col("ios_downloads"))
        .otherwise(lit(0)))
      // 短视频的数据当天爬取昨日的数据，故需要减去一天，为真实的日期
      .withColumn("ST_TM",when(col("cop_type").contains("短视频"),subDay(col("ST_TM"))).otherwise(col("ST_TM")))
      .withColumn("pt_day",date_format(col("ST_TM"),"yyyyMMdd").cast(StringType))

  }

  val subDay = udf((dateStr:String)=>{
    DateTimeUtil.getDateString(dateStr,-1)
  })
}




// ================== ScopeStarInfoWideTable.scala ==================
package com.junbo.dw.scope.mcn.xingtu.dim

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.analyse.mcn.{TdStarInfoWideTableCommercialService, TdStarInfoWideTableETLService}
import com.junbo.dw.service.media.kuaishou.star.td.{DimMcnStarInfoImportTableDfService, TdStartInfoWideTableService}
import org.apache.spark.sql.expressions.{UserDefinedFunction, Window}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, Dataset, Row, SparkSession}

object ScopeStarInfoWideTable extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "达人信息表"

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    // 合并达人信息，生成达人信息宽表
    val startInfo = starInfoWideTable()
    val service = new TdStartInfoWideTableService()
    insertDF(startInfo, service)

    // 达人信息宽表_清洗
    val starInfoETL: DataFrame = getStarInfo()
    val starInfoWideTableETLService = new TdStarInfoWideTableETLService()
    insertDF(starInfoETL, starInfoWideTableETLService)
    // 测试表
//    val testETLTable = "TEST_TD_STAR_INFO_WIDE_TABLE_ETL_HUANGX"
//    insertHiveWithTableName(starInfoETL, testETLTable)

    // 达人信息宽表_商务
    val starInfoCommercial: DataFrame = getCommercial()
    val starInfoWideTableCommercialService = new TdStarInfoWideTableCommercialService()
    insertDF(starInfoCommercial, starInfoWideTableCommercialService)
    // 测试表
//    val testCommTable = "TEST_TD_STAR_INFO_WIDE_TABLE_COMMERCIAL_HUANGX"
//    insertHiveWithTableName(starInfoCommercial, testCommTable)

  }

  /**
   * 合并达人信息
   *
   * @param spark
   * @return
   */
  def starInfoWideTable()(implicit spark: SparkSession): DataFrame = {
    //标签主表最开始是录入到ds137847_formtable_main_190，后面调整后新的录入到ds137847_formtable_main_190_dt1
    val a = spark.read.table("ds137847_formtable_main_190")
      .withColumnRenamed("drmc", "STAR_NAME")
      .withColumnRenamed("druid", "STAR_UID")
      .withColumnRenamed("xtksid", "KUAISHOU_ID")
      .withColumnRenamed("bq", "TAG_ID")
      .withColumnRenamed("sxsj", "EFFECT_TIME")
      .withColumnRenamed("dysw", "COMMERCIAL_ID")
      .withColumnRenamed("sqrq", "APPLY_TIME")
      .withColumnRenamed("xq", "ORDER_TYPE")
      .withColumnRenamed("cplb", "PRODUCT_TYPE_ID")
      .withColumn("PURCHASE_TYPE", lit(""))
      .withColumn("FIRST_TAG_NAME", lit(""))
      .withColumn("SECOND_TAG_NAME", lit(""))

      .select("STAR_NAME", "STAR_UID", "KUAISHOU_ID", "TAG_ID", "EFFECT_TIME", "id", "COMMERCIAL_ID", "APPLY_TIME", "ORDER_TYPE", "PRODUCT_TYPE_ID", "PURCHASE_TYPE", "FIRST_TAG_NAME", "SECOND_TAG_NAME")

    val a1 = a.filter(col("EFFECT_TIME").isNotNull)
    val a2 = a.select("id", "COMMERCIAL_ID", "APPLY_TIME", "ORDER_TYPE").distinct()

    val b = spark.read.table("ds137847_workflow_selectitem")
      .filter(col("FIELDID").isin(11062, 10949))
      .withColumnRenamed("SELECTVALUE", "TAG_ID")
      .withColumnRenamed("SELECTNAME", "TAG_NAME")
      .select("TAG_ID", "TAG_NAME", "FIELDID")

    val c = spark.read.table("ds137847_hrmresource")
      .withColumnRenamed("id", "COMMERCIAL_ID")
      .withColumnRenamed("LASTNAME", "COMMERCIAL_NAME")
      .select("COMMERCIAL_ID", "COMMERCIAL_NAME")

    val d = spark.read.table("ds137847_formtable_main_190_dt1")
      .withColumnRenamed("drmc", "STAR_NAME")
      .withColumnRenamed("bq", "TAG_ID")
      .drop("id")
      .withColumnRenamed("mainid", "id")
      .withColumnRenamed("druidid", "STAR_UID")
      .withColumnRenamed("xtksid", "KUAISHOU_ID")
      .withColumnRenamed("sxsj", "EFFECT_TIME")
      .withColumnRenamed("cplb", "PRODUCT_TYPE_ID")
      .withColumn("PURCHASE_TYPE", getPurchaseType(col("cmlx")))
      .withColumn("FIRST_TAG_NAME", getFirstTagName(col("yjbq")))
      .withColumn("SECOND_TAG_NAME", getSecondTagName(col("ejbq")))
      .filter(col("EFFECT_TIME").isNotNull)
      .select("STAR_NAME", "STAR_UID", "KUAISHOU_ID", "TAG_ID", "EFFECT_TIME", "id", "PRODUCT_TYPE_ID", "PURCHASE_TYPE", "FIRST_TAG_NAME", "SECOND_TAG_NAME")
      .join(a2, Seq("id"), "left")

    val e = a1.unionByName(d)
      .withColumn("product_type", getProductType(col("product_type_id")))
      .withColumn("business_name", getBusinessName(col("product_type")))

      .withColumn("EFFECT_TIME", date_format(col("EFFECT_TIME"), "yyyy-MM-dd"))
      .withColumn("APPLY_TIME", date_format(col("APPLY_TIME"), "yyyy-MM-dd"))

    // 2023-06-02 前后采用了2套不同的标签映射
    val oldData = e.filter(col("APPLY_TIME").lt("2023-06-02"))
      .join(b.filter(col("FIELDID").equalTo(10949)), Seq("TAG_ID"), "left")

    val newData = e.filter(col("APPLY_TIME").geq("2023-06-02"))
      .join(b.filter(col("FIELDID").equalTo(11062)), Seq("TAG_ID"), "left")

    val win = Window.partitionBy("COMMERCIAL_ID", "STAR_UID", "KUAISHOU_ID", "ORDER_TYPE", "PRODUCT_TYPE").orderBy(desc("APPLY_TIME"), desc("EFFECT_TIME"))

    oldData.unionByName(newData)
      .join(c, Seq("COMMERCIAL_ID"), "left")
      .withColumn("ORDER_TYPE",
        when(col("ORDER_TYPE").equalTo(0), lit("下单（短视频）"))
          .when(col("ORDER_TYPE").equalTo(1), lit("下单（直播）"))
          .otherwise("")
      )
      .filter(!col("ORDER_TYPE").equalTo(""))
      .withColumn("rn", row_number().over(win))
      .filter(col("rn").equalTo(1))
      .distinct()
      .na.fill("")
      .na.fill(-1)
  }

  /**
   * 处理达人信息
   * 20250721调整：新增达人录入新表数据源
   * @param spark
   * @return
   */
  def handleStarInfo()(implicit spark: SparkSession): DataFrame = {

    val startInfoData = new TdStartInfoWideTableService().getDF()
      .withColumnRenamed("star_uid", "anchor_uid")
      .withColumn("effect_time_day", date_format(col("effect_time"), "yyyy-MM-dd"))
      .withColumn("effect_time", date_format(col("effect_time"), "yyyy-MM"))
      .withColumn("clean_cop_type", when(col("order_type").contains("直播"), lit("直播"))
        when(col("order_type").contains("短视频"), lit("短视频"))
      )

    val commercialInfo1: DataFrame = startInfoData.select("ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME",
      "EFFECT_TIME", "EFFECT_TIME_DAY", "APPLY_TIME", "COMMERCIAL_NAME", "PRODUCT_TYPE", "TAG_NAME", "purchase_type", "FIRST_TAG_NAME", "SECOND_TAG_NAME")
    val commercialInfo2: DataFrame = startInfoData.select("KUAISHOU_ID", "CLEAN_COP_TYPE", "BUSINESS_NAME",
      "EFFECT_TIME", "EFFECT_TIME_DAY", "APPLY_TIME", "COMMERCIAL_NAME", "PRODUCT_TYPE", "TAG_NAME", "purchase_type", "FIRST_TAG_NAME", "SECOND_TAG_NAME")
      .withColumnRenamed("kuaishou_id", "anchor_uid")

    // 新增pid字段，用于新业务需求的关联
    commercialInfo1
      .unionByName(commercialInfo2)
      .withColumn("pid", lit(""))
      .distinct()

  }

  /**
   * 获取达人信息
   * 20250721调整：新增达人录入新表数据源
   * @param spark
   * @return
   */
  def getStarInfo()(implicit spark: SparkSession): DataFrame = {
    // 根据apply_time获取最新的达人信息
    val starInfoWin = Window.partitionBy("pid", "anchor_uid", "clean_cop_type", "business_name")
      .orderBy(col("apply_time").desc, col("effect_time").desc)

    handleStarInfo()
      .filter(!col("anchor_uid").equalTo(""))
      .withColumn("rn", row_number().over(starInfoWin))
      .filter(col("rn").isin(1))
      .withColumn("TAG_NAME", when(col("TAG_NAME").isNull or col("TAG_NAME").equalTo(""),
        col("FIRST_TAG_NAME")).otherwise(col("TAG_NAME")))
      .withColumn("FIRST_TAG_NAME", when(col("FIRST_TAG_NAME").isNull or col("FIRST_TAG_NAME").equalTo(""),
        col("TAG_NAME")).otherwise(col("FIRST_TAG_NAME")))
      .select("PID", "ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "EFFECT_TIME", "COMMERCIAL_NAME",
        "PRODUCT_TYPE", "TAG_NAME", "PURCHASE_TYPE", "FIRST_TAG_NAME", "SECOND_TAG_NAME")
  }


  /**
   * 获取商务名称,按生效时间生成
   * 20250721调整：新增达人录入新表数据源
   * @param spark
   * @return
   */
  def getCommercial()(implicit spark: SparkSession): DataFrame = {

    // 根据生效时间取最新的商务信息
    val starInfoCommercialWin = Window.partitionBy("anchor_uid", "clean_cop_type", "business_name").orderBy(col("effect_time_day").asc)
    val addOneMonth: String = DateTimeUtil.getMonthStr(addMonths = 1)

    // 按生效时间生成每个日期，再展开，获得每个日期的商务名称；新增PID字段
    handleStarInfo().select("PID", "ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "EFFECT_TIME", "COMMERCIAL_NAME", "EFFECT_TIME_DAY")
      .withColumn("next_effect_time", lead(col("effect_time"), 1).over(starInfoCommercialWin))
      .withColumn("rn", row_number().over(starInfoCommercialWin))
      .withColumn("start_effect_time", when(col("rn").equalTo(1), lit("2023-01")).otherwise(col("effect_time")))
      .withColumn("end_effect_time", when(col("next_effect_time").isNull, lit(addOneMonth)).otherwise(col("next_effect_time")))
      .withColumn("effect_time_list",
        split(getMonth(concat(col("start_effect_time"), lit("-01")), concat(col("end_effect_time"), lit("-01"))), ",")
      )
      .withColumn("final_effect_time", explode(col("effect_time_list")))
      .filter(!col("anchor_uid").equalTo(""))
      .select("FINAL_EFFECT_TIME", "PID", "ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "COMMERCIAL_NAME").distinct()
      .withColumnRenamed("FINAL_EFFECT_TIME", "EFFECT_TIME")
  }

  /**
   * 获取达人信息录入新表的标签和商务信息
   * @param spark
   * @return 录入的达人标签DF、录入的商务信息DF
   */
  def getImportStarInfo()(implicit spark: SparkSession): (DataFrame, DataFrame) = {

    // 新增 达人信息录入新表 为数据源，并且增加pid字段
    // 修改：使用order_time替代apply_time
    val startInfoNewData = new DimMcnStarInfoImportTableDfService().getDF()
      .withColumnRenamed("star_uid", "anchor_uid")
      .withColumn("effect_time_day", date_format(col("order_time"), "yyyy-MM-dd"))
      .withColumn("effect_time", date_format(col("order_time"), "yyyy-MM"))
      .withColumn("clean_cop_type", when(col("cop_type").contains("直播"), lit("直播"))
        when(col("cop_type").contains("短视频"), lit("短视频"))
      )
      .withColumnRenamed("tag_anme", "tag_name")
      .withColumn("first_tag_name", lit(""))
      .withColumn("second_tag_name", lit(""))
      // 过滤掉录入错误的脏数据 - 20250826 改动：录入的数据可能存在uid为空的情况，并且uid还会变化
//      .filter(col("ANCHOR_UID").isNotNull && col("ANCHOR_UID").notEqual("")
//        && col("ANCHOR_UID").notEqual("-"))
      .select("PID", "ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "EFFECT_TIME", "EFFECT_TIME_DAY",
        "ORDER_TIME", "COMMERCIAL_NAME", "PRODUCT_TYPE", "TAG_NAME", "PURCHASE_TYPE", "FIRST_TAG_NAME", "SECOND_TAG_NAME")
    startInfoNewData.cache()

    // 根据order_time获取最新的达人信息 录入的达人信息可能存在达人uid为空的情况，并且达人uid可能会变动，所以以pid开窗即可
    val starInfoWin = Window.partitionBy("pid", "clean_cop_type", "business_name")
      .orderBy(col("order_time").desc, col("effect_time").desc)
    val importTagNameDF = startInfoNewData.filter(!col("anchor_uid").equalTo(""))
      .withColumn("rn", row_number().over(starInfoWin))
      .filter(col("rn").isin(1))
      .withColumn("TAG_NAME", when(col("TAG_NAME").isNull or col("TAG_NAME").equalTo(""),
        col("FIRST_TAG_NAME")).otherwise(col("TAG_NAME")))
      .withColumn("FIRST_TAG_NAME", when(col("FIRST_TAG_NAME").isNull or col("FIRST_TAG_NAME").equalTo(""),
        col("TAG_NAME")).otherwise(col("FIRST_TAG_NAME")))
      .withColumnRenamed("TAG_NAME", "TAG_NAME_IMPORT")
      .select("PID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "TAG_NAME_IMPORT")

    // 根据生效时间取最新的商务信息 录入的达人信息可能存在达人uid为空的情况，并且达人uid可能会变动，所以以pid开窗即可
    val starInfoCommercialWin = Window.partitionBy("pid", "clean_cop_type", "business_name")
      .orderBy(col("effect_time_day").asc)
    val addOneMonth: String = DateTimeUtil.getMonthStr(addMonths = 1)
    val importCommercialDF = startInfoNewData
//      .filter(!col("anchor_uid").equalTo(""))
      .select("PID", "ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "EFFECT_TIME", "COMMERCIAL_NAME", "EFFECT_TIME_DAY")
      .withColumn("next_effect_time", lead(col("effect_time"), 1).over(starInfoCommercialWin))
      .withColumn("rn", row_number().over(starInfoCommercialWin))
      .withColumn("start_effect_time", when(col("rn").equalTo(1), lit("2023-01")).otherwise(col("effect_time")))
      .withColumn("end_effect_time", when(col("next_effect_time").isNull, lit(addOneMonth)).otherwise(col("next_effect_time")))
      .withColumn("effect_time_list",
        split(getMonth(concat(col("start_effect_time"), lit("-01")), concat(col("end_effect_time"), lit("-01"))), ",")
      )
      .withColumn("final_effect_time", explode(col("effect_time_list")))
      .withColumn("EFFECT_TIME", col("FINAL_EFFECT_TIME"))
      .withColumnRenamed("COMMERCIAL_NAME", "COMMERCIAL_NAME_IMPORT")
      .select("EFFECT_TIME", "PID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "COMMERCIAL_NAME_IMPORT")
      .distinct()

    (importTagNameDF, importCommercialDF)
  }

  def getMonth: UserDefinedFunction = udf((startDay: String, endDay: String) => {
    val newEndDay: String = DateTimeUtil.getMonthString(endDay, -1)
    DateTimeUtil.getMonthList(startDay, newEndDay).map(_.substring(0, 7)).mkString(",")
  })

  //产品类别 0-小卡，1-高值，2-权益包，3-拉新
  val getProductType = udf((productTypeId: Int) => {
    productTypeId match {
      case 0 => "小卡"
      case 1 => "高值"
      case 2 => "权益包"
      case 3 => "拉新"
      case 4 => "物联网卡"
      case 5 => "保险"
      case _ => productTypeId.toString
    }
  })

  //产品类别 0-小卡，1-高值，2-权益包，3-拉新
  val getBusinessName = udf((productTypeStr: String) => {
    productTypeStr match {
      case "小卡" => "酬金业务"
      case "高值" => "靓号业务"
      case "权益包" => "流量包"
      case "拉新" => "拉新业务"
      case "卡券" => "卡券业务"
      case "保险" => "保险业务"
      case "物联网卡" => "物联网卡"
      case _ => productTypeStr
    }
  })

  //采买类型
  val getPurchaseType = udf((productTypeId: Int) => {
    productTypeId match {
      case 0 => "自孵化"
      case 1 => "外部采买"
      case _ => ""
    }
  })


  //一级标签
  val getFirstTagName = udf((first_tag_id: Int) => {
    first_tag_id match {
      case 0 => "美食"
      case 1 => "短剧"
      case 2 => "生活"
      case 3 => "影视"
      case 4 => "游戏"
      case 5 => "三农"
      case 6 => "二次元"
      case 7 => "户外"
      case 8 => "汽车"
      case 9 => "语言互动"
      case 10 => "数码"
      case 11 => "艺术文化"
      case _ => first_tag_id.toString
    }
  })

  //二级标签
  val getSecondTagName = udf((second_tag_id: Int) => {
    second_tag_id match {
      case 0 => "美食测评"
      case 1 => "美食探店"
      case 2 => "美食自制"
      case 3 => "乡村美食"
      case 4 => "乡村短剧"
      case 5 => "都市短剧"
      case 6 => "校园短剧"
      case 7 => "家庭短剧"
      case 8 => "古装短剧"
      case 9 => "其他短剧"
      case 10 => "亲子生活"
      case 11 => "日常生活"
      case 12 => "种草测评"
      case 13 => "解压视频"
      case 14 => "好物测评"
      case 15 => "运动健身"
      case 16 => "旅游"
      case 17 => "随拍"
      case 18 => "房产家居"
      case 19 => "娱乐八卦"
      case 20 => "影视讲解"
      case 21 => "影视剪辑"
      case 22 => "知识科普"
      case 23 => "蛋仔派对"
      case 24 => "王者荣耀"
      case 25 => "和平精英"
      case 26 => "主机游戏"
      case 27 => "云顶之弈"
      case 28 => "三农剧情"
      case 29 => "三农手艺人"
      case 30 => "动画剧情"
      case 31 => "Cospaly（颜值）"
      case 32 => "旅行"
      case 33 => "捕鱼/钓鱼"
      case 34 => "野外求生"
      case 35 => "户外挑战"
      case 36 => "户外唱歌"
      case 37 => "卡车司机"
      case 38 => "汽车解说"
      case 39 => "语言互动"
      case 40 => "创意配音"
      case 41 => "3C数码"
      case 42 => "艺术文化"
      case _ => second_tag_id.toString
    }
  })


  /**
   * 获取达人标签
   *
   * @param cleanCopType
   * @param spark
   * @return
   */
  def getTagName(cleanCopType: String)(implicit spark: SparkSession): DataFrame = {

    new TdStarInfoWideTableETLService().getDF()
      .filter(col("CLEAN_COP_TYPE").equalTo(cleanCopType))
      .withColumnRenamed("ANCHOR_UID", "USER_ID")
      .select("USER_ID", "BUSINESS_NAME", "TAG_NAME")
      .distinct()
  }

  /**
   * 获取商务名称
   *
   * 商务名称存在按月生效时间
   *
   * @param cleanCopType
   * @param spark
   * @return
   */
  def getCommercialName(cleanCopType: String)(implicit spark: SparkSession): DataFrame = {

    new TdStarInfoWideTableCommercialService().getDF()
      .filter(col("CLEAN_COP_TYPE").equalTo(cleanCopType))
      .withColumnRenamed("ANCHOR_UID", "USER_ID")
      .select("EFFECT_TIME", "USER_ID", "BUSINESS_NAME", "COMMERCIAL_NAME")
      .distinct()
  }
}





































// ================== ScopeKuaiShouStarFullLinkDi.scala ==================
package com.junbo.dw.scope.mcn.kuaishoustar.tm

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.mcn.xingtu.tm.ScopeMcnMaterialTable.increaseConsume
import com.junbo.dw.service.fullbusiness.FullBusinessIncomeService
import com.junbo.dw.service.media.kuaishou.star.tm.{TmKuaishouFullLinkDiService, TmKuaishouStartDiService}
import com.junbo.dw.service.salecard.{AccountService, RebateService}
import com.junbo.dw.service.salecard.to.ToChannelConsumeDetailService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.DateType
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object ScopeKuaiShouStarFullLinkDi extends AppBase {
  override val appName: String = "快手聚星全链路日表"

  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 默认的溯源渠道名称
   */
  private val OLD_MEDIA_NAME = "快手聚星"

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    //    val filterColumn = col("OLD_MEDIA_NAME").equalTo("快手聚星")

    logger.info(s"加载快手聚星日表...")
    val kuaishouStartDi = new TmKuaishouStartDiService().getDF().filter(filterPtDay)

    logger.info(s"加载全业务营收日表...")
    val fullBusinessIncome = new FullBusinessIncomeService().getDF().filter(filterPtDay)

    logger.info(s"加载账号表...")
    val accountDF = new AccountService().getDF()

    logger.info(s"加载渠道消耗表...")
    val channelConsume: DataFrame = new ToChannelConsumeDetailService().getDF()

    logger.info(s"加载返点表...")
    val rebate: DataFrame = new RebateService().getDF().filter(filterPtDay)
      .select("st_tm","account_id","rebate","boost_rebate")

    logger.info(s"清洗渠道消耗表...")
    val consume = increaseConsume(channelConsume,paramStartTimeString,paramEndTimeString)
      .withColumnRenamed("consume_time","ST_TM")
      .select("ST_TM","pid","media_consume")


    logger.info(s"筛选全业务营收日表...")
    val filterFullBusinessIncomeDF = filterFullBusinessIncome(fullBusinessIncome, this.OLD_MEDIA_NAME, accountDF)


    logger.info(s"处理快手聚星数据，合并新增表单提交数为0数据...")
    val mediaResult: DataFrame = getKuaishouStartDiResult(kuaishouStartDi)

    logger.info(s"合并结果数据...")
    val result = mergeData(mediaResult, filterFullBusinessIncomeDF,rebate,consume)


//    insertHiveWithTableName(result,"TM_KUAISHOU_START_FULL_LINK_DI_TEST")

    val service = new TmKuaishouFullLinkDiService
    result.cache()
    insertDF(result, service)
    insertTiDB(result, service)
    service.syncFineData()
    result.unpersist()

  }

  /**
   * 合并数据
   *
   * @param mediaDF
   * @param fullBusinessDF
   * @return
   */
  def mergeData(mediaDF: DataFrame, fullBusinessDF: DataFrame,rebate: DataFrame,consume: DataFrame): DataFrame = {

    mediaDF.join(fullBusinessDF, Seq("ST_TM", "PID"), "full")
      // 业务逻辑计算,均摊全业务数据指标值
      .withColumn("FILL_CNT", col("FILL_CNT") * col("SUBMISSIONS_NUMBER_DIFF_RATE"))
      .withColumn("EFFECTIVE_CNT", col("EFFECTIVE_CNT") * col("SUBMISSIONS_NUMBER_DIFF_RATE"))
      .withColumn("ORDER_CNT", col("ORDER_CNT") * col("SUBMISSIONS_NUMBER_DIFF_RATE"))
      .withColumn("ACTIVE_CNT", col("ACTIVE_CNT") * col("SUBMISSIONS_NUMBER_DIFF_RATE"))
      .withColumn("PRED_ACTIVE_CNT", col("PRED_ACTIVE_CNT") * col("SUBMISSIONS_NUMBER_DIFF_RATE"))
      .withColumn("ACTIVATE_INCOME", col("ACTIVATE_INCOME") * col("SUBMISSIONS_NUMBER_DIFF_RATE"))
      .withColumn("PRED_ACTIVATE_INCOME", col("PRED_ACTIVATE_INCOME") * col("SUBMISSIONS_NUMBER_DIFF_RATE"))
      .withColumn("PUSH_MEDIA_CNT", col("PUSH_MEDIA_CNT") * col("SUBMISSIONS_NUMBER_DIFF_RATE"))
      .withColumn("pt_day", date_format(col("ST_TM"), "yyyyMMdd"))

      .withColumn("DATA_AFFILIATION_NAME", when(col("DATA_AFFILIATION_NAME").isNotNull, col("DATA_AFFILIATION_NAME")).otherwise(col("OLD_DATA_AFFILIATION_NAME")))
      .withColumn("ACCOUNT_ID", when(col("ACCOUNT_ID").isNotNull, col("ACCOUNT_ID")).otherwise(col("OLD_ACCOUNT_ID")))
      .withColumn("OPTIMIZER", when(col("OPTIMIZER").isNotNull, col("OPTIMIZER")).otherwise(col("OLD_OPTIMIZER")))
      .withColumn("BUSINESS_NAME", when(col("BUSINESS_NAME").isNotNull, col("BUSINESS_NAME")).otherwise(col("OLD_BUSINESS_NAME")))
      // 保留 flag = 1的 或者 flag = 0的并且均摊数据有一个不为0的
      .filter(col("flag").equalTo(1) or
        (col("flag").equalTo(0) and (
          col("FILL_CNT").gt(0) or
            col("EFFECTIVE_CNT").gt(0) or
            col("ORDER_CNT").gt(0) or
            col("ACTIVE_CNT").gt(0) or
            col("PRED_ACTIVE_CNT").gt(0) or
            col("ACTIVATE_INCOME").gt(0) or
            col("PRED_ACTIVATE_INCOME").gt(0) or
            col("PUSH_MEDIA_CNT").gt(0)
          )))

      .join(rebate,Seq("ST_TM", "ACCOUNT_ID"),"left")
      .join(consume,Seq("ST_TM", "PID"),"left")
      .withColumn("MEDIA_CONSUME",when(col("real_amount").equalTo(0),0).otherwise(col("MEDIA_CONSUME")))
      .withColumn("PRODUCT_BIG_TYPE",when(col("PRODUCT_NAME").contains("集运"),lit("集运")).otherwise(lit("分省")))

      .na.fill("").na.fill(0)
      .select("ST_TM", "PID", "SUBMISSIONS_NUMBER_DIFF", "ORDER_ID", "ACCOUNT_ID", "ACCOUNT", "STAR_NAME",
        "USER_ID", "STAR_INFO", "PAGE_URL", "PAGE_ID", "STAR_RELEASE_TIME", "TASK_ID", "TASK_NAME", "CLEAN_TASK_NAME",
        "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "AMOUNT", "COMMERCIAL_NAME", "PRODUCT_NAME", "AGENT", "MAKE_COLLECTIONS",
        "MEDIA_NAME", "OPTIMIZER", "ACCOUNT_NAME", "ACCOUNT_OPERATE_TYPE", "CREATION_TIME", "SUPPLEMENT_ORDER_ID", "TARGET_TYPE",
        "STATUS", "PROJECT_CODE", "PROMOTION_BEGIN_TIME", "CLOSING_TIME", "UNIT_PRICE", "REAL_AMOUNT", "CONSUME_AMOUNT_DIFF",
        "PLAY_DIFF", "ACTION_DIFF", "COMMENT_DIFF", "ADMIRE_DIFF", "PLAYED3S_CNT_DIFF", "CONVERSION_DIFF", "FILL_CNT", "EFFECTIVE_CNT",
        "ORDER_CNT", "ACTIVE_CNT", "PRED_ACTIVE_CNT", "ACTIVATE_INCOME", "PRED_ACTIVATE_INCOME","REBATE","BOOST_REBATE","MEDIA_CONSUME",
        "PRODUCT_BIG_TYPE", "ORDER_PLAY_DIFF","ORDER_ACTION_DIFF","ORDER_VIEW_DIFF","PUSH_MEDIA_CNT","pt_day")
  }

  /**
   * 筛选全业务营收数据
   * 筛选溯源媒体名称，所有指标均为0的数据做剔除
   *
   * @param dataDF       原始数据
   * @param oldMediaName 溯源媒体名称
   * @param spark
   */
  def filterFullBusinessIncome(dataDF: DataFrame, oldMediaName: String, accountDF: DataFrame)(implicit spark: SparkSession): DataFrame = {

    dataDF.filter(col("OLD_MEDIA_NAME").equalTo(oldMediaName))
      .withColumn("ST_TM", date_format(col("ST_TM"), "yyyy-MM-dd").cast(DateType))
      .withColumn("PID", col("OG_PID"))
      // 删除全业务多余的业务类型、优化师
      .drop("BUSINESS_NAME", "OPTIMIZER")
      .join(accountDF.withColumnRenamed("ACCOUNT_ID", "OLD_ACCOUNT_ID"), Seq("OLD_ACCOUNT_ID"), "left")
      .na.fill("")
      // 将账号表中的业务类型、优化师替换到全业务数据中
      .withColumn("OLD_BUSINESS_NAME", col("BUSINESS_NAME"))
      .withColumn("OLD_OPTIMIZER", col("OPTIMIZER"))
      .groupBy("ST_TM", "OLD_BUSINESS_NAME", "OLD_DATA_AFFILIATION_NAME", "OLD_ACCOUNT_ID", "PID", "OLD_OPTIMIZER")
      .agg(
        sum("FILL_CNT").as("FILL_CNT"), // 订单总数
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"), //有效数
        sum("ORDER_CNT").as("ORDER_CNT"), //下单成功数
        sum("ACTIVE_CNT").as("ACTIVE_CNT"), //激活数
        sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"), //预存激活数
        sum("ACTIVATE_INCOME").as("ACTIVATE_INCOME"), //激活收入
        sum("PRED_ACTIVATE_INCOME").as("PRED_ACTIVATE_INCOME"), //预估激活收入
        sum("PUSH_MEDIA_CNT").as("PUSH_MEDIA_CNT") //媒体上报数
      )
      .filter(
        col("FILL_CNT").gt(0) or col("EFFECTIVE_CNT").gt(0)
          or col("ORDER_CNT").gt(0) or col("ACTIVE_CNT").gt(0)
          or col("PRED_ACTIVE_CNT").gt(0) or col("ACTIVATE_INCOME").gt(0)
          or col("PRED_ACTIVATE_INCOME").gt(0)
      )
      .select("ST_TM", "OLD_BUSINESS_NAME", "OLD_DATA_AFFILIATION_NAME", "OLD_ACCOUNT_ID", "PID", "OLD_OPTIMIZER",
        "FILL_CNT", "EFFECTIVE_CNT", "ORDER_CNT", "ACTIVE_CNT", "PRED_ACTIVE_CNT", "ACTIVATE_INCOME", "PRED_ACTIVATE_INCOME","PUSH_MEDIA_CNT")
      .na.fill(0).na.fill("")
  }

  /**
   * 对快手的表数据进行处理，增加一个“新增表单提交数占比率”的字段
   *
   * 根据 ST_TM 与 PID 进行开窗，求出当前助推id下面的新增表单提交数的占比 当前助推id表单提交数差值 / 当前pid表单提交数差值总值
   *
   * 假设当前pid对应下面的所有的助推id下面的新增表单提交的值全部都为0，那就新增一条数据，用来展示
   *
   * @param kuaishouStartDi
   * @return
   */
  def getKuaishouStartDiResult(kuaishouStartDi: DataFrame): DataFrame = {
    val pidWin = Window.partitionBy("ST_TM", "PID")

    // 所有维度明细数据
    val kuaishouStartDiDF = kuaishouStartDi.withColumn("ST_TM", date_format(col("ST_TM"), "yyyy-MM-dd").cast(DateType))
      // 累计计算同一日期同一pid累计新增表单提交数
      .withColumn("TOTAL_SUBMISSIONS_NUMBER_DIFF", sum("SUBMISSIONS_NUMBER_DIFF").over(pidWin))
      // 计算各指标下新增表单提交数占比
      .withColumn("SUBMISSIONS_NUMBER_DIFF_RATE",
        when(col("TOTAL_SUBMISSIONS_NUMBER_DIFF").equalTo(0), 0)
          .otherwise(col("SUBMISSIONS_NUMBER_DIFF") / col("TOTAL_SUBMISSIONS_NUMBER_DIFF")))
      .withColumn("flag", lit(1))

    //  同一日期同一pid累计新增表单提交数为0数据
    val zeroDF = kuaishouStartDiDF.filter(col("TOTAL_SUBMISSIONS_NUMBER_DIFF").equalTo(0))
      // 将助推ID抹除，进行汇总，得到唯一一条增表单提交数为0数据
      .withColumn("SUPPLEMENT_ORDER_ID", lit(0))
      .select("ST_TM", "ORDER_ID", "ACCOUNT_ID", "ACCOUNT", "STAR_NAME", "USER_ID",
        "STAR_INFO", "PAGE_URL", "PAGE_ID", "STAR_RELEASE_TIME", "TASK_ID", "TASK_NAME", "CLEAN_TASK_NAME",
        "PID", "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "CREATION_TIME", "COMMERCIAL_NAME", "PRODUCT_NAME",
        "AGENT", "MAKE_COLLECTIONS", "MEDIA_NAME", "OPTIMIZER", "ACCOUNT_NAME", "ACCOUNT_OPERATE_TYPE")
      .distinct()
      // 补全数据，分摊率默认为1
      .withColumn("SUBMISSIONS_NUMBER_DIFF_RATE", lit(1))
      .withColumn("flag", lit(0))

    // 合并补全快手聚星数据，
    val result = kuaishouStartDiDF.unionByName(zeroDF, allowMissingColumns = true).na.fill(0)

    result
  }
}


// ================== ScopeKuaiShouStarOrderWideTable.scala ==================
package com.junbo.dw.scope.mcn.kuaishoustar.tm

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.mcn.xingtu.dim.ScopeStarInfoWideTable.getImportStarInfo
import com.junbo.dw.service.analyse.mcn._
import com.junbo.dw.service.media.kuaishou.star.td.{DwsKuaishouStarWideTableDiService, TdKuaiShouStarLiveOrderService, TdKuaiShouStarLiveTaskService, TdKuaishouStarOrderWideTableService}
import com.junbo.dw.service.media.kuaishou.star.tm.TmKuaishouStartDiService
import com.junbo.dw.service.salecard.AccountService
import com.junbo.dw.service.salecard.td.TdChannelInfoWideTableService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, Dataset, Row, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object ScopeKuaiShouStarOrderWideTable extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "快手聚星宽表"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 任务消耗比例
   * 1.05 表示1.05倍
   */
  private val COST_RATIO: Double = 1.05
  /**
   * 助推消耗比例
   * 1.03 表示1.03倍
   */
  private val CONSUME_AMOUNT_RATIO: Double = 1.03


  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    logger.info(s"加载快手聚星-星任务(视频)分天订单数据...")
    val taskVideoOrderDailyDataDF = new TdKsQuickTaskVideoOrderDailyDataService().getDF().filter(filterPtDay)

    logger.info(s"加载快手聚星-星任务(视频)订单数据...")
    val taskVideoOrderDF = new TdKsQuickTaskVideoOrderService().getDF()

    logger.info(s"加载快手聚星-星任务(视频)任务数据...")
    val taskVideoTaskDF = new TdKsQuickTaskVideoTaskService().getDF()

    logger.info(s"合并快手聚星-星任务(视频)订单数据...")
    val taskVideoOrderMergeDataDF = mergeTaskVideoOrder(taskVideoOrderDailyDataDF, taskVideoOrderDF, taskVideoTaskDF)


    logger.info(s"加载快手聚星-星任务(直播)分日订单数据...")
    val taskLiveOrderDailyDataDF: DataFrame = new TdKsQuickTaskLiveOrderDailyDataService().getDF()

    logger.info(s"加载快手聚星-星任务(直播)订单数据...")
    val taskLiveOrderDF = new TdKsQuickTaskLiveOrderService().getDF().filter(filterPtDay)

    logger.info(s"加载快手聚星-星任务(直播)任务数据...")
    val taskLiveTaskDF = new TdKsQuickTaskLiveTaskService().getDF()

    logger.info(s"合并快手聚星-星任务(直播)订单数据...")
    val taskLiveOrderMergeDataDF: DataFrame = mergeTaskLiveOrder(taskLiveOrderDailyDataDF, taskLiveOrderDF, taskLiveTaskDF)


    logger.info(s"加载快手聚星-星直播订单数据...")
    val liveOrderDF: DataFrame = new TdKuaiShouStarLiveOrderService().getDF()

    logger.info(s"加载快手聚星-星直播任务数据...")
    val liveTaskDF: DataFrame = new TdKuaiShouStarLiveTaskService().getDF()

    logger.info(s"合并快手聚星-星直播订单数据...")
    val liveOrderMergeDataDF: DataFrame = mergeLiveOrder(liveOrderDF, liveTaskDF)


    logger.info(s"加载快手聚星-星视频订单数据...")
    val videoOrderMergeDataDF = new TmKuaishouStartDiService().getDF().filter(filterPtDay)

    logger.info(s"合并成宽表...")
    val ksStarwideTableData = ksStarWideTable(videoOrderMergeDataDF,liveOrderMergeDataDF, taskVideoOrderMergeDataDF,taskLiveOrderMergeDataDF)


    logger.info(s"获取账号数据...")
    val accountDF: DataFrame = new AccountService().getDF().distinct()
      .select("ACCOUNT_ID", "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "AGENT", "MAKE_COLLECTIONS", "PROJECT_CODE", "OPTIMIZER", "ACCOUNT_NAME", "ACCOUNT_OPERATE_TYPE", "MEDIA_NAME")

    logger.info(s"获取渠道信息宽表数据...")
    val channelDF: DataFrame = new TdChannelInfoWideTableService().getDF().distinct()

    logger.info(s"加载达人标签数据...")
    val tagNameDF = new TdStarInfoWideTableETLService().getDF()

    logger.info(s"加载商务名称数据...")
    val commercialNameDF = new TdStarInfoWideTableCommercialService().getDF()

    logger.info(s"合并维度数据...")
    val result: DataFrame = mergeDimData(ksStarwideTableData, accountDF, channelDF, tagNameDF, commercialNameDF)
      .filter(col("ST_TM").geq(paramStartTimeString))

    logger.info(s"输出快手聚星宽表数据...")
    val service = new DwsKuaishouStarWideTableDiService()
    insertDF(result, service)

    // 测试
//    val testTable = "TEST_DWS_MCN_KUAI_SHOU_STAR_WIDE_TABLE_DI_HUANGX"
//    insertHiveWithTableName(result, testTable)

  }

  /**
   * 合并快手聚星-星直播订单数据
   * @param liveOrderDF
   * @param liveTaskDF
   * @return
   */
  def  mergeLiveOrder(liveOrderDF:DataFrame,liveTaskDF:DataFrame):DataFrame={

    val winowSpec = Window.partitionBy("ORDER_ID", "TASK_ID").orderBy(col("CREATE_TIME").desc)
    val liveOrderData: DataFrame = liveOrderDF
      .filter(col("LIVE_STREAM_ID").isNotNull)
      .withColumn("STAR_NAME",first("STAR_NAME").over(winowSpec))
      .withColumnRenamed("LIVE_START_TIME", "STAR_RELEASE_TIME")
      //  单位为“厘”，化为“元”，除以1000
      .withColumn("AMOUNT", col("AMOUNT") / 1000)
      .groupBy("ORDER_ID", "TASK_ID", "USER_ID")
      .agg(
        max("LIVE_DURATION").as("LIVE_DURATION"),
        max("PLAY_UV").as("PLAY_UV"),
        sum("ITEM_CLICK_CNT").as("ITEM_CLICK_CNT"),
        max("PLAY_CNT").as("PLAY_CNT"),
        max("AMOUNT").as("AMOUNT"),
        min("STAR_RELEASE_TIME").as("STAR_RELEASE_TIME"),
        max("STAR_NAME").as("STAR_NAME")
      )
      .withColumn("CONVERSION_NUM",lit(0))
      .withColumn("FORM_SUBMISSION_NUM",lit(0))
      .select("STAR_RELEASE_TIME", "LIVE_DURATION", "ORDER_ID", "TASK_ID", "STAR_NAME", "USER_ID", "PLAY_UV","AMOUNT", "ITEM_CLICK_CNT", "PLAY_CNT","CONVERSION_NUM","FORM_SUBMISSION_NUM")


    val liveTaskData: DataFrame = liveTaskDF
      .withColumn("URL", when(col("brand_component").isNotNull, get_json_object(col("brand_component"),"$[0].activity_title_jump_url")).otherwise(lit("")))
      .withColumn("CREATE_TIME",col("CREATION_TIME"))
      .withColumnRenamed("ADVERTISER_ID", "ACCOUNT_ID")
      .withColumn("PID", regexp_extract(col("URL"), "[&|#|$|\\?]pid=(.+?)(&|#|$|\\?)", 1)) //pid
      .select("ACCOUNT_ID", "ACCOUNT", "TASK_NAME", "TASK_ID", "TASK_STATUS_DESC", "PID", "CREATE_TIME")

    liveOrderData
      .join(liveTaskData, Seq("TASK_ID"), "left")
      .filter(col("TASK_STATUS_DESC").isin("执行中","结束"))
      .withColumnRenamed("PLAY_UV", "ORDER_PLAY")
      .withColumnRenamed("ITEM_CLICK_CNT", "ORDER_ACTION")
      .withColumnRenamed("PLAY_CNT", "ORDER_VIEW")

      .withColumnRenamed("LIVE_DURATION", "DURATION")
      .withColumnRenamed("CREATE_TIME", "TASK_CREATE_TIME")
      .withColumn("COLLABORATION_TYPE", lit("直播一口价"))
      .withColumn("ST_TM",date_format(col("STAR_RELEASE_TIME"), "yyyy-MM-dd"))
      .withColumn("REAL_AMOUNT",col("AMOUNT"))
      .withColumn("COST",lit(0))
      .withColumn("PLAY_3S", lit(0))
      .withColumn("AMOUNT", lit(0))

      .select("ST_TM", "ACCOUNT_ID", "ACCOUNT", "STAR_RELEASE_TIME", "DURATION", "TASK_NAME", "TASK_ID", "TASK_STATUS_DESC",
      "COLLABORATION_TYPE", "ORDER_ID", "STAR_NAME", "USER_ID","ORDER_PLAY", "ORDER_ACTION", "ORDER_VIEW","PID", "REAL_AMOUNT","COST", "CONVERSION_NUM",
      "TASK_CREATE_TIME","FORM_SUBMISSION_NUM","PLAY_3S")


  }



  /**
   * 合并快手聚星-星任务(直播)订单
   *
   * @param taskLiveOrderDailyDataDF
   * @param taskLiveOrderDF
   * @param taskLiveTaskDF
   * @return
   */
  def mergeTaskLiveOrder(taskLiveOrderDailyDataDF: DataFrame, taskLiveOrderDF: DataFrame,taskLiveTaskDF:DataFrame)(implicit spark: SparkSession): DataFrame = {

    val orderDailyDF: DataFrame = taskLiveOrderDailyDataDF
      .withColumn("FORM_SUBMISSION_NUM", col("FORM_SUBMISSION_NUM").cast("int"))
      .filter(col("FORM_SUBMISSION_NUM").gt(0))
      .groupBy("ORDER_ID")
      .agg(sum("FORM_SUBMISSION_NUM").as("FORM_SUBMISSION_NUM"))
      .select("ORDER_ID", "FORM_SUBMISSION_NUM")


    val orderData: DataFrame = taskLiveOrderDF
      //  单位为“厘”，化为“元”，除以1000
      .withColumn("AMOUNT", col("AMOUNT") / 1000)
      // 直播时间转成日期
      .select("STAR_RELEASE_TIME", "TASK_ID", "LIVE_DURATION", "ORDER_ID", "STAR_NAME", "USER_ID", "PLAY_UV",
        "PLAY_CNT",  "ITEM_CLICK_CNT", "CONVERSION_NUM", "AMOUNT", "pt_day")

    val taskData: DataFrame = taskLiveTaskDF
      .withColumnRenamed("ACTIVITY_TITLE_JUMP_URL", "URL")
      .withColumnRenamed("ADVERTISER_ID", "ACCOUNT_ID")
      .withColumn("PID", regexp_extract(col("URL"), "[&|#|$|\\?]pid=(.+?)(&|#|$|\\?)", 1)) //pid
      .select("ACCOUNT_ID", "ACCOUNT", "TASK_NAME", "TASK_ID", "TASK_STATUS_DESC", "PID", "CREATE_TIME")


    orderData
      .join(orderDailyDF, Seq("ORDER_ID"), "left")
      .join(taskData, Seq("TASK_ID"), "left")
      .withColumnRenamed("PLAY_UV", "ORDER_PLAY")
      .withColumnRenamed("ITEM_CLICK_CNT", "ORDER_ACTION")
      .withColumnRenamed("PLAY_CNT", "ORDER_VIEW")

      .withColumnRenamed("LIVE_DURATION", "DURATION")
      .withColumnRenamed("CREATE_TIME", "TASK_CREATE_TIME")
      .withColumn("COLLABORATION_TYPE", lit("直播CPA"))
      .withColumn("ST_TM",date_format(col("STAR_RELEASE_TIME"), "yyyy-MM-dd"))
      .withColumn("REAL_AMOUNT",lit(0))
      .withColumn("COST",col("AMOUNT"))
      .withColumn("PLAY_3S", lit(0))
      .withColumn("AMOUNT",lit(0))

      .select("ST_TM", "ACCOUNT_ID", "ACCOUNT", "STAR_RELEASE_TIME", "DURATION", "TASK_NAME", "TASK_ID", "TASK_STATUS_DESC",
        "COLLABORATION_TYPE", "ORDER_ID", "STAR_NAME", "USER_ID","ORDER_PLAY", "ORDER_ACTION", "ORDER_VIEW","PID", "REAL_AMOUNT","COST", "CONVERSION_NUM",
        "TASK_CREATE_TIME","FORM_SUBMISSION_NUM","PLAY_3S")

  }



  /**
   * 合并快手聚星-星任务(视频)订单数据
   *
   * @param taskVideoOrderDailyDataDF
   * @param taskVideoOrderDF
   * @param taskVideoTaskDF
   * @return
   */
  def mergeTaskVideoOrder(taskVideoOrderDailyDataDF: DataFrame, taskVideoOrderDF: DataFrame, taskVideoTaskDF: DataFrame)(implicit spark: SparkSession): DataFrame = {

    val orderDailyDataDF = taskVideoOrderDailyDataDF
      .withColumnRenamed("DATA_TIME_STR", "ST_TM")
      .withColumnRenamed("ADVERTISER_ID", "ACCOUNT_ID")
      .withColumn("COST", col("cost") / 1000)
      .select("ST_TM", "TASK_ID", "ORDER_ID", "ACCOUNT_ID", "ACCOUNT", "VIEW", "PLAY", "ADMIRE", "ACTION", "CONVERSION_NUM", "COST",
        "ITEM_IMPRESSION_CNT", "ITEM_CLICK_CNT","PLAY_3S","FORM_SUBMISSION_NUM","ACTIVATION_NUM","PAY_NUM")

    val orderDF = taskVideoOrderDF
      .select("STAR_RELEASE_TIME", "VIDEO_DURATION", "ORDER_ID", "USER_ID", "STAR_NAME")
      .distinct()


    val taskDF = taskVideoTaskDF
      .withColumn("PID", regexp_extract(col("url"), "[&|#|$|\\?]pid=(.+?)(&|#|$|\\?)", 1))
      .withColumnRenamed("CREATE_TIME", "TASK_TIME")
      .select("TASK_NAME", "TASK_ID", "TASK_STATUS", "TASK_TIME", "PID")
      .distinct()

    orderDailyDataDF.join(orderDF, Seq("ORDER_ID"), "left")
      .join(taskDF, Seq("TASK_ID"), "left")

      .withColumnRenamed("VIDEO_DURATION", "DURATION")
      .withColumnRenamed("TASK_STATUS", "TASK_STATUS_DESC")
      .withColumnRenamed("TASK_TIME", "TASK_CREATE_TIME")
      .withColumnRenamed("PLAY", "ORDER_PLAY")
      .withColumnRenamed("ACTION", "ORDER_ACTION")
      .withColumnRenamed("VIEW", "ORDER_VIEW")
      .withColumnRenamed("ACTIVATION_NUM", "ORDER_ACTIVATION_NUM")
      .withColumnRenamed("PAY_NUM", "ORDER_PAY_NUM")
      .withColumn("COLLABORATION_TYPE", lit("短视频CPA"))
      .withColumn("REAL_AMOUNT", lit(0))

      .select("ST_TM", "ACCOUNT_ID", "ACCOUNT", "STAR_RELEASE_TIME", "DURATION", "TASK_NAME", "TASK_ID", "TASK_STATUS_DESC",
        "COLLABORATION_TYPE", "ORDER_ID", "STAR_NAME", "USER_ID","PID","TASK_CREATE_TIME",

        "ORDER_PLAY", "ORDER_ACTION", "ORDER_VIEW", "REAL_AMOUNT","COST", "CONVERSION_NUM",
        "FORM_SUBMISSION_NUM","PLAY_3S","ORDER_ACTIVATION_NUM","ORDER_PAY_NUM")

  }

  /**
   * 宽表合并
   * @param videoOrderMergeDataDF
   * @param liveOrderMergeDataDF
   * @param taskVideoOrderMergeDataDF
   * @param taskLiveOrderMergeDataDF
   * @return
   */
  def ksStarWideTable(videoOrderMergeDataDF: DataFrame,liveOrderMergeDataDF:DataFrame, taskVideoOrderMergeDataDF: DataFrame,taskLiveOrderMergeDataDF:DataFrame): DataFrame = {

    val supplementOrder: DataFrame = videoOrderMergeDataDF
      .select("ST_TM", "ORDER_ID", "SUPPLEMENT_ORDER_ID", "PROMOTION_BEGIN_TIME", "CLOSING_TIME", "TARGET_TYPE",
        "AMOUNT", "UNIT_PRICE", "STATUS", "PLAY_DIFF", "ACTION_DIFF", "COMMENT_DIFF", "SUBMISSIONS_NUMBER_DIFF",
        "CONSUME_AMOUNT_DIFF", "ADMIRE_DIFF", "PLAYED3S_CNT_DIFF", "CONVERSION_DIFF",
    "APP_INVOKED_CNT_DIFF", "PAY_CNT_DIFF", "ACTIVATE_TIME_RETAIN_CNT_DIFF", "PASS_BACK_TIME_RETAIN_CNT_DIFF", "APP_INVOKED_COST", "PAY_COST", "ACTIVATE_TIME_RETAIN_COST", "PASS_BACK_TIME_RETAIN_COST","CPA")


    val mergeData: DataFrame = liveOrderMergeDataDF.unionByName(taskVideoOrderMergeDataDF,allowMissingColumns = true).unionByName(taskLiveOrderMergeDataDF,allowMissingColumns = true)


    // 【快手聚星-星视频数据】包含星视频的维度信息+4个媒体的助推订单数据
    // 这里是除了星视频的其他3个媒体，通过关联【快手聚星-星视频数据】获取对应媒体的助推订单数据，即3个媒体的维度信息+3个媒体的助推订单数据

    val newMergeData: Dataset[Row] = mergeData
      // 关联后是有助推订单的数据。
      // 由于一个ORDER_ID是对应多个SUPPLEMENT_ORDER_ID，所以关联后，会导致ORDER_ID的指标数据重复，所以ORDER_ID的指标数据置0
      .join(supplementOrder, Seq("ST_TM", "ORDER_ID"))
      .withColumn("ORDER_PLAY", lit(0))
      .withColumn("ORDER_ACTION", lit(0))
      .withColumn("ORDER_VIEW", lit(0))
      .withColumn("REAL_AMOUNT", lit(0))
      .withColumn("COST", lit(0))
      .withColumn("CONVERSION_NUM", lit(0))
      .withColumn("FORM_SUBMISSION_NUM", lit(0))
      .withColumn("PLAY_3S", lit(0))
      .withColumn("ORDER_ACTIVATION_NUM", lit(0))
      .withColumn("ORDER_PAY_NUM", lit(0))
      // 再合并无助推订单的数据，这样，ORDER_ID的指标数据就可以合并起来
      .unionByName(mergeData, allowMissingColumns = true)




    // 这里是【快手聚星-星视频数据】 剔除上面3个媒体的数据，得到纯粹的【快手聚星-星视频数据】，即星视频的维度信息+星视频的助推订单数据
    val unifyKuaishouStarDi: DataFrame = videoOrderMergeDataDF
      .join(newMergeData,Seq("SUPPLEMENT_ORDER_ID"),"left_anti")
      .withColumn("COLLABORATION_TYPE", lit("短视频一口价"))
      .withColumn("DURATION", lit(0))
      .withColumn("PLAY_3S", lit(0))
      .withColumn("COST", lit(0))
      .withColumn("CONVERSION_NUM", lit(0))
      .withColumn("FORM_SUBMISSION_NUM", lit(0))
      .withColumnRenamed("CREATION_TIME", "TASK_CREATE_TIME")
      .withColumnRenamed("STAR_INFO", "TAG_NAME")
      .withColumnRenamed("ORDER_PLAY_DIFF", "ORDER_PLAY")
      .withColumnRenamed("ORDER_ACTION_DIFF", "ORDER_ACTION")
      .withColumnRenamed("ORDER_VIEW_DIFF", "ORDER_VIEW")


    // 星视频 和其他3个媒体的数据进行合并
    unifyKuaishouStarDi.unionByName(newMergeData, allowMissingColumns = true)
      .na.fill(0)
      .na.fill("")
      .withColumnRenamed("CLOSING_TIME", "PROMOTION_CLOSING_TIME")
      .withColumnRenamed("STATUS", "PROMOTION_STATUS")
      .withColumnRenamed("PLAY_3S", "PLAY_3S_CNT")

      .withColumn("CALCULATE_REAL_AMOUNT", col("REAL_AMOUNT").cast("decimal(18,6)"))

      .withColumn("CALCULATE_COST",
        when(col("COLLABORATION_TYPE").isin("短视频CPA","直播CPA"),(col("COST") * this.COST_RATIO).cast("decimal(18,6)")).otherwise(col("COST"))
      )
      .withColumn("CALCULATE_CONSUME_AMOUNT", col("CONSUME_AMOUNT_DIFF"))
      .withColumn("pt_day",date_format(col("ST_TM"),"yyyyMMdd"))

    .select("ST_TM", "ACCOUNT_ID", "ACCOUNT", "STAR_RELEASE_TIME", "DURATION", "TASK_NAME", "TASK_ID", "TASK_STATUS_DESC", "COLLABORATION_TYPE",
      "ORDER_ID", "STAR_NAME", "USER_ID", "SUPPLEMENT_ORDER_ID", "PROMOTION_BEGIN_TIME", "PROMOTION_CLOSING_TIME", "TARGET_TYPE",
      "PROMOTION_STATUS", "PLAY_DIFF", "ADMIRE_DIFF", "ACTION_DIFF", "SUBMISSIONS_NUMBER_DIFF", "COMMENT_DIFF", "PLAY_3S_CNT",
      "CONVERSION_DIFF", "REAL_AMOUNT", "COST", "AMOUNT", "TASK_CREATE_TIME", "CONVERSION_NUM", "UNIT_PRICE",
      "CONSUME_AMOUNT_DIFF", "FORM_SUBMISSION_NUM", "ORDER_PLAY", "ORDER_ACTION", "ORDER_VIEW",  "PID","CALCULATE_REAL_AMOUNT","CALCULATE_COST","CALCULATE_CONSUME_AMOUNT",
      "APP_INVOKED_CNT_DIFF", "PAY_CNT_DIFF", "ACTIVATE_TIME_RETAIN_CNT_DIFF", "PASS_BACK_TIME_RETAIN_CNT_DIFF", "APP_INVOKED_COST", "PAY_COST", "ACTIVATE_TIME_RETAIN_COST",
      "PASS_BACK_TIME_RETAIN_COST","ORDER_ACTIVATION_NUM","ORDER_PAY_NUM","CPA",
    "pt_day")
  }


  /**
   * 合并维表数据
   * @param ksStarwideTableData
   * @param accountDF
   * @param channelDF
   * @param tagNameDF
   * @param commercialNameDF
   * @param spark
   * @return
   */
  def mergeDimData(ksStarwideTableData: DataFrame, accountDF: DataFrame, channelDF: DataFrame,
                   tagNameDF: DataFrame, commercialNameDF: DataFrame)(implicit spark: SparkSession):DataFrame={

    val (importTagDF, importCommercialDF) = getImportStarInfo()
    // 新调整
    val commercialNew = commercialNameDF
      .filter(col("pid").notEqual(""))
      .select("effect_time", "pid", "clean_cop_type", "business_name", "commercial_name")
      .withColumnRenamed("commercial_name", "commercial_name_new")

    val starTagNew = tagNameDF
      .filter(col("pid").notEqual(""))
      .select("PID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "TAG_NAME")
      .withColumnRenamed("tag_name", "tag_name_new")

    ksStarwideTableData
      .na.fill("")
      .join(accountDF, Seq("ACCOUNT_ID"), "left")
      .join(channelDF.withColumnRenamed("CHANNEL", "PID").select("PID", "PRODUCT_NAME"), Seq("PID"), "left")
      // 匹配商务和标签
      .withColumn("EFFECT_TIME", date_format(col("STAR_RELEASE_TIME"), "yyyy-MM"))
      .withColumn("CLEAN_COP_TYPE", when(col("COLLABORATION_TYPE").contains("直播"), lit("直播"))
        .when(col("COLLABORATION_TYPE").contains("短视频"), lit("短视频"))
        .otherwise(lit("其他"))
      )
      .withColumn("ANCHOR_UID",col("USER_ID"))
      // 20250730 - 新逻辑：优先导入的标签和商务名称
      .join(importCommercialDF, Seq("EFFECT_TIME", "PID", "CLEAN_COP_TYPE", "BUSINESS_NAME"), "left")
      .join(broadcast(importTagDF), Seq("PID", "CLEAN_COP_TYPE", "BUSINESS_NAME"), "left")
      // 原逻辑 - 现在这个优先级更低
      .join(commercialNameDF.select("EFFECT_TIME", "ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "COMMERCIAL_NAME"),
        Seq("EFFECT_TIME", "ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME"), "left")
      .join(tagNameDF.select("ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME", "TAG_NAME"),
        Seq("ANCHOR_UID", "CLEAN_COP_TYPE", "BUSINESS_NAME"), "left")
      // 废除逻辑
//      .join(commercialNew, Seq("EFFECT_TIME", "PID", "CLEAN_COP_TYPE", "BUSINESS_NAME"), "left")
//      .join(broadcast(starTagNew), Seq("PID", "CLEAN_COP_TYPE", "BUSINESS_NAME"), "left")
      .withColumn("commercial_name",
        when(col("commercial_name_import").isNotNull && col("commercial_name_import").notEqual(""),
          col("commercial_name_import")).otherwise(col("commercial_name"))
      )
      .withColumn("tag_name",
        when(col("tag_name_import").isNotNull && col("tag_name_import").notEqual(""),
          col("tag_name_import")).otherwise(col("tag_name"))
      )
      // 规范化输出类型 - 与表字段类型一致
      .withColumn("REAL_AMOUNT", col("REAL_AMOUNT").cast("decimal(18,6)")) // double
      .withColumn("COST", col("COST").cast("decimal(18,6)")) // double
      .withColumn("CALCULATE_COST", col("CALCULATE_COST").cast("decimal(18,6)")) // double
      .select("ST_TM", "ACCOUNT_ID", "ACCOUNT", "STAR_RELEASE_TIME", "DURATION", "TASK_NAME", "TASK_ID", "TASK_STATUS_DESC", "COLLABORATION_TYPE", "ORDER_ID", "STAR_NAME",
        "USER_ID", "SUPPLEMENT_ORDER_ID", "PROMOTION_BEGIN_TIME", "PROMOTION_CLOSING_TIME", "TARGET_TYPE", "PROMOTION_STATUS", "PLAY_DIFF", "ADMIRE_DIFF", "ACTION_DIFF", "SUBMISSIONS_NUMBER_DIFF", "COMMENT_DIFF",
        "PLAY_3S_CNT", "CONVERSION_DIFF", "REAL_AMOUNT", "COST", "AMOUNT", "TASK_CREATE_TIME", "CONVERSION_NUM", "UNIT_PRICE", "CONSUME_AMOUNT_DIFF", "ORDER_PLAY", "ORDER_ACTION", "ORDER_VIEW",
        "TAG_NAME", "COMMERCIAL_NAME", "PID", "PRODUCT_NAME", "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "AGENT", "MAKE_COLLECTIONS", "PROJECT_CODE", "OPTIMIZER", "ACCOUNT_NAME",
        "ACCOUNT_OPERATE_TYPE", "MEDIA_NAME","FORM_SUBMISSION_NUM","CALCULATE_REAL_AMOUNT","CALCULATE_COST","CALCULATE_CONSUME_AMOUNT",
        "APP_INVOKED_CNT_DIFF", "PAY_CNT_DIFF", "ACTIVATE_TIME_RETAIN_CNT_DIFF", "PASS_BACK_TIME_RETAIN_CNT_DIFF", "APP_INVOKED_COST", "PAY_COST", "ACTIVATE_TIME_RETAIN_COST",
        "PASS_BACK_TIME_RETAIN_COST","ORDER_ACTIVATION_NUM","ORDER_PAY_NUM","CPA",
        "pt_day")
      .distinct()
      .na.fill("")
      .na.fill(0)

  }
}





// ================== ScopeMcnFullLinkConversionDi.scala ==================
package com.junbo.dw.scope.mcn.kuaishoustar.tm

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.mcn.xingtu.dim.ScopeStarInfoWideTable.getImportStarInfo
import com.junbo.dw.scope.mcn.xingtu.tm.ScopeMcnMaterialTable.increaseConsume
import com.junbo.dw.service.fullbusiness.FullBusinessIncomeService
import com.junbo.dw.service.media.kuaishou.star.td.{DimMcnStarInfoImportTableDfService, DwsKuaishouStarWideTableDiService}
import com.junbo.dw.service.media.kuaishou.star.tm.AdsMcnFullLinkConversionDiService
import com.junbo.dw.service.salecard.RebateService
import com.junbo.dw.service.salecard.di.{SalecardOrderTopicService, ToChannelInfoService}
import com.junbo.dw.service.salecard.to.{TabChannelInfoService, ToChannelConsumeDetailService}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.DateType
import org.apache.spark.sql.{DataFrame, Dataset, Row, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object ScopeMcnFullLinkConversionDi extends AppBase {

  override val appName: String = "MCN全链路转化日表"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 用于筛选直播一口价
   */
  private val FILTER_COLLABORATION_TYPE = "直播一口价"

  /**
   * 溯源数据最大间隔时间（默认20）
   */
  private val OLD_DATA_MAX_DAY = 20

    private val businessMap = udf((businessName: String) => {
        // 酬金业务和号卡都归类“号卡”；流量包和组合包都叫“组合包”
        businessName match {
            case "酬金业务" => "号卡"
            case "号卡" => "号卡"
            case "流量包" => "组合包"
            case "组合包" => "组合包"
            case _ => businessName
        }
    })

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

      logger.info(s"--------------------------------------------")
      logger.info(s"开始处理快手聚星营收信息...")
      // 快手聚星
      val mcnResult = handleKsData()
        .withColumn("media_name", lit("快手聚星"))

      logger.info(s"--------------------------------------------")
      logger.info(s"开始处理抖音小黄车营收信息...")
      // 小黄车
      val yellowCarResult = handleYellowCarData()
        .withColumn("media_name", lit("抖音小黄车"))

      logger.info(s"--------------------------------------------")
      logger.info(s"合并快手聚星和抖音小黄车营收记录...")
      val result = mcnResult
        .unionByName(yellowCarResult, true)
        .na.fill("").na.fill(0)
      result.cache()

      val service = new AdsMcnFullLinkConversionDiService()
      insertDF(result, service)
      insertTiDB(result, service)
      service.syncFineData()

    //    // 测试
//    val testTable = "TEST_ADS_MCN_FULL_LINK_CONVERSION_DI_HUANGX"
//    insertHiveWithTableName(result, testTable, 10)

    result.unpersist()
  }

    /**
     * 处理快手聚星全链路报表
     * @param spark
     * @return
     */
    def handleKsData()(implicit spark: SparkSession): DataFrame = {

        logger.info(s"获取快手聚星宽表数据...")
        val ksStarOrderWideTable = getKsStarOrderWideTable()

        logger.info(s"获取一口价PId...")
        val ykjPId = getYkjPidData(ksStarOrderWideTable)
        logger.info(s"获取一口价PId: ${ykjPId.mkString(",")}")

        logger.info(s"获取全业务营收数据...")
        val fullBusinessDF = getFullBusinessData()

        logger.info(s"获取tabChannel、标签和商务数据...")
        val tabChannelDF = new TabChannelInfoService().getDF()
        val (importTagDF, importCommercialDF) = getImportStarInfo()

        logger.info(s"获取订单域数据...")
        val orderDF = getOrderData()

        logger.info(s"获取渠道消耗表...")
        val channelConsume: DataFrame = new ToChannelConsumeDetailService().getDF()

        logger.info(s"清洗渠道消耗表...")
        val consume = increaseConsume(channelConsume, paramStartTimeString, paramEndTimeString)
          .withColumnRenamed("consume_time", "ST_TM")
          .select("ST_TM", "PID", "MEDIA_CONSUME")

        logger.info(s"获取返点表...")
        val rebate: DataFrame = new RebateService().getDF().filter(filterPtDay)
          .select("ST_TM", "ACCOUNT_ID", "REBATE", "BOOST_REBATE")

        logger.info(s"处理常规数据...")
        val normalDF = handNormalData(ksStarOrderWideTable, orderDF, fullBusinessDF, consume,
            rebate, ykjPId, tabChannelDF, importTagDF, importCommercialDF)

        logger.info(s"处理自播一口价数据...")
        val ykjDF = handYKJData(ksStarOrderWideTable, orderDF, fullBusinessDF, consume, rebate, ykjPId)

        val result = normalDF.unionByName(ykjDF, true)
          .withColumn("business_name", businessMap(col("business_name")))
          .na.fill("").na.fill(0)

        result
    }


    /**
     * 处理小黄车数据
     * @param spark
     * @return
     */
    def handleYellowCarData()(implicit spark: SparkSession): DataFrame = {
        logger.info(s"加载订单域1.0日表...")
        val orderDataSource = getOrderDataDouyin()

        logger.info(s"获取渠道消耗表...")
        val channelConsume: DataFrame = new ToChannelConsumeDetailService().getDF()
        logger.info(s"清洗渠道消耗表...")
        val consume = increaseConsume(channelConsume, paramStartTimeString, paramEndTimeString)
          .withColumnRenamed("consume_time", "ST_TM")
          .select("ST_TM", "PID", "MEDIA_CONSUME")

        logger.info(s"获取返点表...")
        val rebate: DataFrame = new RebateService().getDF().filter(filterPtDay)
          .select("ST_TM", "ACCOUNT_ID", "REBATE", "BOOST_REBATE")

        logger.info(s"获取全业务营收数据...")
        val fullBusinessDF = getFullBusinessDataDouyin()

        logger.info(s"合并数据...")
        val result = mergeData(orderDataSource, consume, rebate, fullBusinessDF)
        result
    }

    /**
     * 订单数据关联融合收入、返点和退款金额信息
     *
     * @param orderDataSource
     * @param consume
     * @param rebate
     * @param fullBusinessDF
     * @return
     */
    def mergeData(orderDataSource: DataFrame, consume: DataFrame, rebate: DataFrame, fullBusinessDF: DataFrame): DataFrame = {
        orderDataSource
          .join(fullBusinessDF, Seq("ST_TM", "PID"), "left")
          .join(rebate, Seq("ST_TM", "ACCOUNT_ID"), "left")
          .join(consume, Seq("ST_TM", "PID"), "left")
          .withColumn("st_tm", to_date(col("st_tm")))
          .select("st_tm", "account_id", "account", "collaboration_type", "pid", "business_name",
              "data_affiliation_name", "product_name", "fill_cnt", "effective_cnt", "order_cnt", "active_cnt",
              "push_media_cnt", "tag_name", "commercial_name", "star_name", "user_id", "pred_active_cnt", "activate_income",
              "pred_activate_income", "rebate", "boost_rebate", "media_consume", "pt_day")
          .na.fill("").na.fill(0)
    }


    /**
     * 获取订单数据
     * 基于 ds1152_channel_info 表得到投放场景
     *
     * @param spark
     * @return
     */
    def getOrderDataDouyin()(implicit spark: SparkSession): DataFrame = {
        // 1、读取订单域数据
        val orderDF = new SalecardOrderTopicService().getDF()
          .filter(filterPtDay and col("old_media_name").equalTo("抖音小黄车"))
          .withColumn("PID",
              when(col("OG_PID").isNotNull and col("OG_PID").notEqual(""),
                  col("OG_PID")).otherwise(col("channel")))

        // 2、读取pid对应业务类型
        val channelJoinDF = new ToChannelInfoService().getDF()
          .withColumn("pid", regexp_extract(col("url"), "[&|#|$|\\?]pid=([0-9]+)", 1))
          .select("pid", "delivery_type")
        // udf：合作类型名称的映射关系
        val deliveryTypeMapName = udf((delivery_type: String) => {
            delivery_type match {
                case "1" => "直播"
                case "2" => "短视频"
                case "3" => "短视频投流"
                case "4" => "直播投流"
                case _ => "其他"
            }
        })

        // 3、tab页信息 - 用于关联主pid
        val tabChannelDF = new TabChannelInfoService().getDF()
          .withColumnRenamed("pid", "main_pid")
          .select("main_pid", "tab_pid")

        // 4、处理 标签和商务信息数据
        val (importTagDF, importCommercialDF) = getImportStarInfo()
        val commercialJoinDF = importCommercialDF
          .select("effect_time", "pid", "clean_cop_type", "commercial_name_import")
          .withColumnRenamed("commercial_name_import", "commercial_name")
        //        val tagJoinDF = importTagDF
        //          .select("pid", "clean_cop_type", "tag_name_import")
        //          .withColumnRenamed("tag_name_import", "tag_name")
        // 5、获取 达人名称
        val starNameWin = Window.partitionBy("star_uid", "clean_cop_type")
          .orderBy(col("order_time").desc, col("effect_time").desc)
        val startNameInfo = new DimMcnStarInfoImportTableDfService().getDF()
          // 需要基于uid进行关联，则过滤掉uid为空的部分
          .filter(col("star_uid").isNotNull and col("star_uid").notEqual(""))
          .withColumn("effect_time", date_format(col("order_time"), "yyyy-MM"))
          .withColumn("clean_cop_type", when(col("cop_type").contains("直播"), lit("直播"))
            when(col("cop_type").contains("短视频"), lit("短视频"))
          )
          .withColumn("rn", row_number().over(starNameWin))
          .filter(col("rn").equalTo(1))
          .select("star_uid", "clean_cop_type", "star_name", "tag_anme")
          .withColumnRenamed("star_uid", "aweme_id")
          .withColumnRenamed("tag_anme", "tag_name")

        // 6、获取达人ID
        val startIDDF = spark.read.table("DS1152_SALE_CARD_JIM_EXT")
          .filter(filterPtDay).select("pt_day", "sys_order_id", "aweme_id")

        // 7、关联补充订单信息，并且计算订单相关的指标信息
        orderDF.as("o")
          .join(channelJoinDF.as("c"), expr("o.pid = c.pid"), "left")
          .selectExpr("o.*", "c.delivery_type")
          .withColumn("collaboration_type", deliveryTypeMapName(col("delivery_type"))) // 补充业务类型
          .as("o")
          .join(tabChannelDF.as("tab"), expr("o.pid = tab.tab_pid"), "left")
          .select("o.*", "tab.main_pid")
          .withColumn("pid",
              when(col("main_pid").isNotNull and col("main_pid").notEqual(""),
                  col("main_pid")).otherwise(col("pid"))) // 获取主pid，没有主pid则取原pid
          // 关联标签、商务信息和达人名称
          .withColumn("EFFECT_TIME", date_format(col("st_tm"), "yyyy-MM"))
          .withColumn("CLEAN_COP_TYPE", when(col("collaboration_type").contains("直播"), lit("直播"))
            .when(col("collaboration_type").contains("短视频"), lit("短视频"))
            .otherwise(lit("其他")))
          .join(commercialJoinDF, Seq("effect_time", "pid", "clean_cop_type"), "left")
          //          .join(broadcast(tagJoinDF), Seq("pid", "clean_cop_type"), "left")
          .join(startIDDF, Seq("pt_day", "sys_order_id"), "left")
          .join(broadcast(startNameInfo), Seq("aweme_id", "clean_cop_type"), "left")
          .groupBy("st_tm", "old_account_id", "old_account", "collaboration_type", "pid", "product_type_str",
              "old_data_affiliation_name", "product_name_channel", "pt_day", "tag_name", "commercial_name", "star_name", "aweme_id")
          .agg(
              count("sys_order_id").as("fill_cnt"),
              sum("is_effective").as("effective_cnt"),
              sum("is_order_success").as("order_cnt"),
              sum("is_active").as("active_cnt"),
              sum("is_push_media").as("push_media_cnt")
          )
          .select("st_tm", "old_account_id", "old_account", "collaboration_type", "pid", "product_type_str",
              "old_data_affiliation_name", "product_name_channel", "fill_cnt", "effective_cnt", "order_cnt",
              "active_cnt", "push_media_cnt", "tag_name", "commercial_name", "star_name", "aweme_id", "pt_day")
          // 调整字段名称
          .withColumnRenamed("old_account_id", "account_id")
          .withColumnRenamed("old_account", "account")
          .withColumnRenamed("aweme_id", "user_id")
          .withColumnRenamed("product_type_str", "business_name")
          .withColumnRenamed("old_data_affiliation_name", "data_affiliation_name")
          .withColumnRenamed("product_name_channel", "product_name")
    }

    /**
     * 获取全业务营收数据
     * 数据范围：溯源媒体：抖音小黄车
     *
     * @param spark
     * @return
     */
    def getFullBusinessDataDouyin()(implicit spark: SparkSession): DataFrame = {
        val fullBusinessDF = new FullBusinessIncomeService().getDF().filter(filterPtDay)
          .filter(col("OLD_MEDIA_NAME").equalTo("抖音小黄车"))
          .withColumn("PID",
              when(col("OG_PID").isNotNull and col("OG_PID").notEqual(""),
                  col("OG_PID")).otherwise(col("PID")))
          .groupBy("ST_TM", "PID")
          .agg(
              sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"),
              sum("ACTIVATE_INCOME").as("ACTIVATE_INCOME"),
              sum("PRED_ACTIVATE_INCOME").as("PRED_ACTIVATE_INCOME")
          )
          .select("st_tm", "pid", "pred_active_cnt", "activate_income", "pred_activate_income")

        fullBusinessDF
    }

  /**
   * 处理一口价数据
   *
   * @param ksStarOrderWideTable
   * @param orderDF
   * @param fullBusinessDF
   * @param consume
   * @param rebate
   * @return
   */
  private def handYKJData(ksStarOrderWideTable: DataFrame, orderDF: DataFrame, fullBusinessDF: DataFrame,
                          consume: DataFrame, rebate: DataFrame, ykjPId: List[String]): DataFrame = {

    logger.info(s"汇总一口价全业务营收数据...")
    val liveIncomeData = summaryYkjFullBusinessData(fullBusinessDF.filter(col("PID").isin(ykjPId: _*)))

    logger.info(s"计算一口价订单数据...")
    val liveOrderData = getYkjOrderResult(orderDF.filter(col("PID").isin(ykjPId: _*)))

    logger.info(s"合并一口价直播数据...")
    val liveResult = mergeYkjLiveResult(
      ksStarOrderWideTable.filter(col("IS_ZBYKJ").equalTo("1")),
      liveOrderData, liveIncomeData, consume)

    val result = liveResult.withColumn("ST_TM", col("ST_TM").cast(DateType))
      .na.fill(0).na.fill("")

    result
  }


  /**
   * 处理常规数据
   *
   * @param ksStarOrderWideTable
   * @param orderDF
   * @param fullBusinessDF
   * @param consume
   * @param rebate
   * @return
   */
  private def handNormalData(ksStarOrderWideTable: DataFrame, orderDF: DataFrame, fullBusinessDF: DataFrame,
                             consume: DataFrame, rebate: DataFrame, ykjPId: List[String], tabChannelDF: DataFrame,
                             importTagDF: DataFrame, importCommercialDF: DataFrame): DataFrame = {

    logger.info(s"汇总常规全业务营收数据...")
    val (videoIncomeData, liveIncomeData) = summaryNormalFullBusinessData(
      fullBusinessDF.filter(!col("PID").isin(ykjPId: _*))
    )

    logger.info(s"计算常规订单数据...")
    val (videoOrderData, liveOrderData) = getNormalOrderResult(
        ksStarOrderWideTable.filter(col("IS_ZBYKJ").equalTo("0")),
      orderDF.filter(!col("PID").isin(ykjPId: _*)))

    logger.info(s"合并常规视频数据...")
    val videoResult = mergeNormalVideoResult(
      ksStarOrderWideTable.filter(col("IS_ZBYKJ").equalTo("0")),
      videoOrderData, videoIncomeData, rebate, consume)

    logger.info(s"合并常规直播数据...")
    val liveResult = mergeNormalLiveResult(
      ksStarOrderWideTable.filter(col("IS_ZBYKJ").equalTo("0")),
      liveOrderData, liveIncomeData, consume)

      // 补充维度信息
    val result = mergeNormalData(videoResult, liveResult, tabChannelDF, importTagDF, importCommercialDF)

    result
  }

    /**
     * 合并直播视频数据已经补充标签和商务名称
     * @param videoResult
     * @param liveResult
     * @param tabChannelDF
     * @param importTagDF
     * @param importCommercialDF
     * @return
     */
    def mergeNormalData(videoResult: DataFrame, liveResult: DataFrame, tabChannelDF: DataFrame,
                        importTagDF: DataFrame, importCommercialDF: DataFrame): DataFrame = {

        // 基于 pid 关联标签和商务信息
        val tabChannelJoinDF = tabChannelDF
          .select("pid", "tab_pid")
          .withColumnRenamed("pid", "main_pid")
        val commercialJoinDF = importCommercialDF
          .select("effect_time", "pid", "clean_cop_type", "commercial_name_import")
          .withColumnRenamed("pid", "main_pid")
          .withColumnRenamed("commercial_name_import", "order_commercial_name")
        val tagJoinDF = importTagDF
          .select("pid", "clean_cop_type", "tag_name_import")
          .withColumnRenamed("pid", "main_pid")
          .withColumnRenamed("tag_name_import", "order_tag_name")
        // 补充维度信息
        val unionResult = videoResult
          .unionByName(liveResult, allowMissingColumns = true)
          .as("o")
        unionResult.cache()

        val result = unionResult.filter(col("is_order").equalTo(1))
          // 关联 tab pid 信息，使用主pid进行关联标签和商务
          .join(tabChannelJoinDF.as("tab"), expr("o.pid = tab.tab_pid"), "left")
          .select("o.*", "tab.main_pid")
          .withColumn("main_pid",
              when(col("main_pid").isNull, col("pid")).otherwise(col("main_pid")))
          .withColumn("EFFECT_TIME", date_format(col("st_tm"), "yyyy-MM"))
          .withColumn("CLEAN_COP_TYPE", when(col("collaboration_type").contains("直播"), lit("直播"))
            .when(col("collaboration_type").contains("短视频"), lit("短视频"))
            .otherwise(lit("其他")))
          // 关联标签和商务信息
          .join(commercialJoinDF, Seq("effect_time", "main_pid", "clean_cop_type"), "left")
          .join(broadcast(tagJoinDF), Seq("main_pid", "clean_cop_type"), "left")
          .withColumn("ST_TM", col("ST_TM").cast(DateType))
          .na.fill(0).na.fill("")
          // 补充标签和商务信息
          .withColumn("tag_name", col("order_tag_name"))
          .withColumn("commercial_name", col("order_commercial_name"))
          .unionByName(unionResult.filter(!col("is_order").equalTo(1)), true)
          .select("ST_TM", "ACCOUNT_ID", "ACCOUNT", "STAR_RELEASE_TIME", "DURATION", "TASK_NAME", "TASK_ID", "TASK_STATUS_DESC", "TASK_CREATE_TIME", "ORDER_ID", "STAR_NAME",
              "USER_ID", "COLLABORATION_TYPE", "TAG_NAME", "COMMERCIAL_NAME", "PID", "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "ORDER_VIEW", "ORDER_PLAY", "ORDER_ACTION", "CONVERSION_NUM",
              "COST", "SUPPLEMENT_ORDER_ID", "PROMOTION_BEGIN_TIME", "PROMOTION_CLOSING_TIME", "TARGET_TYPE", "AMOUNT", "UNIT_PRICE", "PROMOTION_STATUS", "PLAY_DIFF",
              "ACTION_DIFF", "COMMENT_DIFF", "SUBMISSIONS_NUMBER_DIFF", "CONSUME_AMOUNT_DIFF", "ADMIRE_DIFF", "PLAY_3S_CNT", "CONVERSION_DIFF", "PRODUCT_NAME", "FILL_CNT", "EFFECTIVE_CNT",
              "ORDER_CNT", "ACTIVE_CNT", "PRED_ACTIVE_CNT", "ACTIVATE_INCOME", "PRED_ACTIVATE_INCOME", "CALCULATE_COST", "CALCULATE_CONSUME_AMOUNT", "REBATE", "BOOST_REBATE", "MEDIA_CONSUME",
              "PRODUCT_BIG_TYPE", "PUSH_MEDIA_CNT", "FORM_SUBMISSION_NUM", "REAL_AMOUNT",
              "APP_INVOKED_CNT_DIFF", "PAY_CNT_DIFF", "ACTIVATE_TIME_RETAIN_CNT_DIFF", "PASS_BACK_TIME_RETAIN_CNT_DIFF", "APP_INVOKED_COST", "PAY_COST", "ACTIVATE_TIME_RETAIN_COST",
              "PASS_BACK_TIME_RETAIN_COST", "ORDER_ACTIVATION_NUM", "ORDER_PAY_NUM", "CPA", "pt_day")

        unionResult.unpersist()
        result
    }

  /**
   * 获取全业务营收数据
   *
   * @param spark
   * @return
   */
  def getFullBusinessData()(implicit spark: SparkSession): DataFrame = {
    val fullBusinessDF = new FullBusinessIncomeService().getDF().filter(filterPtDay)
      .filter(col("OLD_MEDIA_NAME").equalTo("快手聚星"))
      .withColumn("PID", when(col("OG_PID").isNotNull and col("OG_PID").notEqual(""), col("OG_PID")).otherwise(col("PID")))
      .withColumn("ACTIVE_CNT", when(col("PRODUCT_TYPE_STR").equalTo("号卡"), col("ACTIVE_CNT")).otherwise(col("ORDER_CNT")))

    fullBusinessDF
  }

  /**
   * 获取订单数据
   *
   * @param spark
   * @return
   */
  def getOrderData()(implicit spark: SparkSession): DataFrame = {
    val orderDF = new SalecardOrderTopicService().getDF().filter(filterPtDay)
      .withColumn("PID", when(col("OG_PID").isNotNull and col("OG_PID").notEqual(""), col("OG_PID")).otherwise(col("channel")))
      .withColumn("ORDER_ID", regexp_extract(col("URL"), "orderid=(.+?)(&|#|h|$)", 1))
      // 判断组合包业务的激活数，取ORDER_CNT
      .withColumn("IS_ACTIVE", when(col("PRODUCT_TYPE_STR").equalTo("号卡"), col("IS_ACTIVE")).otherwise(col("IS_ORDER_SUCCESS")))

      val channelJoinDF = new ToChannelInfoService().getDF()
        .withColumn("pid", regexp_extract(col("url"), "[&|#|$|\\?]pid=([0-9]+)", 1))
        .select("pid", "delivery_type")
      // udf：合作类型名称的映射关系
      val deliveryTypeMapName = udf((delivery_type: String) => {
          delivery_type match {
              case "1" => "直播"
              case "2" => "短视频"
              case "3" => "短视频投流"
              case "4" => "直播投流"
              case _ => "其他"
          }
      })

      // 关联得到订单的业务类型
      orderDF.as("o")
        .join(channelJoinDF.as("c"), expr("o.pid = c.pid"), "left")
        .selectExpr("o.*", "c.delivery_type")
        .withColumn("order_collaboration_type", deliveryTypeMapName(col("delivery_type")))
        .drop("delivery_type")
  }

  /**
   * 获取快手聚星宽表数据
   *
   * @param spark
   */
  def getKsStarOrderWideTable()(implicit spark: SparkSession): DataFrame = {

    new DwsKuaishouStarWideTableDiService().getDF().filter(filterPtDay)
      // 增加一个关联字段，如果是直播一口价则使用PID，否则使用ORDER_ID
//    // 测试
//    spark.read.table("TEST_DWS_MCN_KUAI_SHOU_STAR_WIDE_TABLE_DI_HUANGX").filter(filterPtDay)
      .withColumn("IS_ZBYKJ", when(col("COLLABORATION_TYPE").equalTo(FILTER_COLLABORATION_TYPE), lit(1))
        .otherwise(lit(0)))
  }

  /**
   * 获取一口价pid信息
   *
   * @param ksStarOrderDF
   */
  def getYkjPidData(ksStarOrderDF: DataFrame): List[String] = {

    ksStarOrderDF.filter(col("IS_ZBYKJ").equalTo(1))
      .select("PID")
      .distinct()
      .collect()
      .map(row => row.getString(0))
      .toList
  }


  /**
   * 汇总常规全业务营收数据
   *
   * @param fullBusinessDataDF
   * @return
   */
  def summaryNormalFullBusinessData(fullBusinessDataDF: DataFrame): (DataFrame, DataFrame) = {

    val videoIncomeData: DataFrame = fullBusinessDataDF
      .groupBy("ST_TM", "PID")
      .agg(

        sum("ACTIVE_CNT").as("ACTIVE_CNT"),
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"),
        sum("ACTIVATE_INCOME").as("ACTIVATE_INCOME"),
        sum("PRED_ACTIVATE_INCOME").as("PRED_ACTIVATE_INCOME")
      )
      .withColumn("SINGLE_PRED_ACTIVE_CNT",
        when(col("ACTIVE_CNT").gt(0),col("PRED_ACTIVE_CNT") / col("ACTIVE_CNT"))
          .otherwise(col("PRED_ACTIVE_CNT").cast("decimal(18,6)"))
      )
      .withColumn("SINGLE_ACTIVATE_INCOME",
        when(col("ACTIVE_CNT").gt(0),col("ACTIVATE_INCOME") / col("ACTIVE_CNT"))
          .otherwise(col("ACTIVATE_INCOME").cast("decimal(18,6)"))
      )
      .withColumn("SINGLE_PRED_ACTIVATE_INCOME",
        when(col("ACTIVE_CNT").gt(0),col("PRED_ACTIVATE_INCOME") / col("ACTIVE_CNT"))
          .otherwise(col("PRED_ACTIVATE_INCOME").cast("decimal(18,6)"))
      )
      .select("ST_TM", "PID", "SINGLE_PRED_ACTIVE_CNT", "SINGLE_ACTIVATE_INCOME", "SINGLE_PRED_ACTIVATE_INCOME")

    val liveIncomeData: DataFrame = fullBusinessDataDF
      .groupBy("PID")
      .agg(

        sum("ACTIVE_CNT").as("ACTIVE_CNT"),
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"),
        sum("ACTIVATE_INCOME").as("ACTIVATE_INCOME"),
        sum("PRED_ACTIVATE_INCOME").as("PRED_ACTIVATE_INCOME")
      )
      .withColumn("SINGLE_PRED_ACTIVE_CNT",
        when(col("ACTIVE_CNT").gt(0),col("PRED_ACTIVE_CNT") / col("ACTIVE_CNT"))
          .otherwise(col("PRED_ACTIVE_CNT").cast("decimal(18,6)"))
      )
      .withColumn("SINGLE_ACTIVATE_INCOME",
        when(col("ACTIVE_CNT").gt(0),col("ACTIVATE_INCOME") / col("ACTIVE_CNT"))
          .otherwise(col("ACTIVATE_INCOME").cast("decimal(18,6)"))
      )
      .withColumn("SINGLE_PRED_ACTIVATE_INCOME",
        when(col("ACTIVE_CNT").gt(0),col("PRED_ACTIVATE_INCOME") / col("ACTIVE_CNT"))
          .otherwise(col("PRED_ACTIVATE_INCOME").cast("decimal(18,6)"))
      )
      .select("PID", "SINGLE_PRED_ACTIVE_CNT", "SINGLE_ACTIVATE_INCOME", "SINGLE_PRED_ACTIVATE_INCOME")


    (videoIncomeData, liveIncomeData)
  }

  /**
   * 汇总一口价全业务营收数据
   *
   * @param fullBusinessDataDF
   * @return
   */
  def summaryYkjFullBusinessData(fullBusinessDataDF: DataFrame): DataFrame = {

    val liveIncomeData: DataFrame = fullBusinessDataDF
      .groupBy("ST_TM", "PID")
      .agg(
        sum("ACTIVE_CNT").as("INCOME_ACTIVE_CNT"),
        sum("ORDER_CNT").as("INCOME_ORDER_CNT"),
        sum("PRED_ACTIVE_CNT").as("INCOME_PRED_ACTIVE_CNT"),
        sum("ACTIVATE_INCOME").as("INCOME_ACTIVATE_INCOME"),
        sum("PRED_ACTIVATE_INCOME").as("INCOME_PRED_ACTIVATE_INCOME")
      )
      .select("ST_TM", "PID", "INCOME_ACTIVE_CNT", "INCOME_ORDER_CNT", "INCOME_PRED_ACTIVE_CNT",
        "INCOME_ACTIVATE_INCOME", "INCOME_PRED_ACTIVATE_INCOME")

    liveIncomeData
  }

  /**
   * 计算常规订单数
   *
   * @param orderDF
   * @return
   */
  def getNormalOrderResult(ksStarOrderWideTable: DataFrame, orderDF: DataFrame): (DataFrame, DataFrame) = {

      // 用于排除订单ID，为了后续的full join做准备
      val ksOrderIdDF = ksStarOrderWideTable.select("order_id", "st_tm").distinct()
      ksOrderIdDF.cache()
      val ksVideoOrderId = ksOrderIdDF.filter(col("COLLABORATION_TYPE").contains("短视频"))
      val ksLiveOrderId = ksOrderIdDF.filter(col("COLLABORATION_TYPE").contains("直播"))
        .select("order_id").distinct()

    val ksOrderDF: DataFrame = orderDF
      .filter(col("old_data_affiliation_name").equalTo("直播代播")
        and col("old_media_name").equalTo("快手聚星"))
      .withColumn("ORDER_ID",
          when(col("ORDER_ID").equalTo("__ORDER_ID__"), lit("")).otherwise(col("ORDER_ID")))
      ksOrderDF.cache()

      // 处理短视频订单
      val videoOrderDF = ksOrderDF.filter(col("order_collaboration_type").isin("短视频", "短视频投流", "其他"))
      // 关联得上的视频订单处理
      val videoWithOrderIdDF = videoOrderDF.join(broadcast(ksVideoOrderId), Seq("order_id", "st_tm"), "inner")
      val videoAggByOrderID = getVideoOrderResultByOrderId(videoWithOrderIdDF)
      // 关联不上的视频订单处理
      val videoWithoutOrderIdDF = videoOrderDF.join(broadcast(ksVideoOrderId), Seq("order_id", "st_tm"), "left_anti")
      val videoAggByAccountID = getVideoOrderResultByAccountId(videoWithoutOrderIdDF)
      val videoOrderResult = videoAggByOrderID
        .unionByName(videoAggByAccountID, true)
        .na.fill("").na.fill(0)

      // 处理直播订单
      val liveOrderDF = ksOrderDF.filter(col("order_collaboration_type").isin("直播", "直播投流"))
      // 关联得上的视频订单处理
      val liveWithOrderIdDF = liveOrderDF.join(broadcast(ksLiveOrderId), Seq("order_id"), "inner")
      val liveAggByOrderID = getLiveOrderResultByOrderId(liveWithOrderIdDF)
      // 关联不上的视频订单处理
      val liveWithoutOrderIdDF = liveOrderDF.join(broadcast(ksLiveOrderId), Seq("order_id"), "left_anti")
      val liveAggByAccountID = getVideoOrderResultByAccountId(liveWithoutOrderIdDF)
      val liveOrderResult = liveAggByOrderID
        .unionByName(liveAggByAccountID, true)
        .na.fill("").na.fill(0)

      ksOrderDF.unpersist()
      ksOrderIdDF.unpersist()
      (videoOrderResult, liveOrderResult)
  }


    /**
     * 计算订单数（订单不为空的部分）
     *
     * @param orderWithOrderIdDF
     * @return
     */
    def getOrderResultByOrderId(orderWithOrderIdDF: DataFrame): (DataFrame, DataFrame) = {
        val videoOrderData: DataFrame = orderWithOrderIdDF
          .groupBy("ST_TM", "ORDER_ID")
          .agg(
              count("SYS_ORDER_ID").as("FILL_CNT"),
              sum("IS_EFFECTIVE").as("EFFECTIVE_CNT"),
              sum("IS_ORDER_SUCCESS").as("ORDER_CNT"),
              sum("IS_ACTIVE").as("ACTIVE_CNT"),
              sum("IS_PUSH_MEDIA").as("PUSH_MEDIA_CNT")
          )
          .select("ST_TM", "ORDER_ID", "FILL_CNT", "EFFECTIVE_CNT", "ORDER_CNT", "ACTIVE_CNT", "PUSH_MEDIA_CNT")

        val liveOrderData: DataFrame = videoOrderData
          .groupBy("ORDER_ID")
          .agg(
              sum("FILL_CNT").as("FILL_CNT"),
              sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
              sum("ORDER_CNT").as("ORDER_CNT"),
              sum("ACTIVE_CNT").as("ACTIVE_CNT"),
              sum("PUSH_MEDIA_CNT").as("PUSH_MEDIA_CNT")
          )
          .select("ORDER_ID", "FILL_CNT", "EFFECTIVE_CNT", "ORDER_CNT", "ACTIVE_CNT", "PUSH_MEDIA_CNT")

        (videoOrderData, liveOrderData)
    }

    /**
     * 计算订单数（订单不为空的部分）
     *
     * @param orderWithOrderIdDF
     * @return
     */
    def getVideoOrderResultByOrderId(orderWithOrderIdDF: DataFrame): DataFrame = {
        val videoOrderData: DataFrame = orderWithOrderIdDF
          .groupBy("ST_TM", "ORDER_ID")
          .agg(
              count("SYS_ORDER_ID").as("FILL_CNT"),
              sum("IS_EFFECTIVE").as("EFFECTIVE_CNT"),
              sum("IS_ORDER_SUCCESS").as("ORDER_CNT"),
              sum("IS_ACTIVE").as("ACTIVE_CNT"),
              sum("IS_PUSH_MEDIA").as("PUSH_MEDIA_CNT")
          )
          .select("ST_TM", "ORDER_ID", "FILL_CNT", "EFFECTIVE_CNT", "ORDER_CNT", "ACTIVE_CNT", "PUSH_MEDIA_CNT")

        videoOrderData
    }

    /**
     * 计算订单数（订单不为空的部分）
     *
     * @param orderWithOrderIdDF
     * @return
     */
    def getLiveOrderResultByOrderId(orderWithOrderIdDF: DataFrame): DataFrame = {
        val videoOrderData: DataFrame = orderWithOrderIdDF
          .groupBy("ORDER_ID")
          .agg(
              count("SYS_ORDER_ID").as("FILL_CNT"),
              sum("IS_EFFECTIVE").as("EFFECTIVE_CNT"),
              sum("IS_ORDER_SUCCESS").as("ORDER_CNT"),
              sum("IS_ACTIVE").as("ACTIVE_CNT"),
              sum("IS_PUSH_MEDIA").as("PUSH_MEDIA_CNT")
          )
          .select("ORDER_ID", "FILL_CNT", "EFFECTIVE_CNT", "ORDER_CNT", "ACTIVE_CNT", "PUSH_MEDIA_CNT")

        videoOrderData
    }

    /**
     * 计算订单数（订单不为空的部分）
     *
     * @param orderWithOrderIdDF
     * @return
     */
    def getVideoOrderResultByAccountId(orderWithAccountIdDF: DataFrame): DataFrame = {
        val videoOrderData: DataFrame = orderWithAccountIdDF
          .groupBy("st_tm", "order_id", "old_account_id", "old_account", "og_pid",
              "old_product_name", "old_product_type_str", "old_data_affiliation_name", "order_collaboration_type")
          .agg(
              count("SYS_ORDER_ID").as("FILL_CNT"),
              sum("IS_EFFECTIVE").as("EFFECTIVE_CNT"),
              sum("IS_ORDER_SUCCESS").as("ORDER_CNT"),
              sum("IS_ACTIVE").as("ACTIVE_CNT"),
              sum("IS_PUSH_MEDIA").as("PUSH_MEDIA_CNT")
          )
          .withColumnRenamed("old_account_id", "order_account_id")
          .withColumnRenamed("old_account", "order_account")
          .withColumnRenamed("og_pid", "order_pid")
          .withColumnRenamed("old_product_name", "order_product_name")
          .withColumnRenamed("old_product_type_str", "order_product_type_str")
          .withColumnRenamed("old_data_affiliation_name", "order_data_affiliation_name")
          .select("st_tm", "order_id", "fill_cnt", "effective_cnt", "order_cnt", "active_cnt", "push_media_cnt", "order_collaboration_type",
              "order_account_id", "order_account", "order_pid", "order_product_name", "order_product_type_str", "order_data_affiliation_name")

        videoOrderData
    }

    /**
     * 计算订单数（订单空的部分基于溯源账户来统计）
     *
     * @param orderWithOrderIdDF
     * @return
     */
    def getOrderResultByAccountId(orderWithoutOrderIdDF: DataFrame, channelDF: DataFrame, tabChannelDF: DataFrame, importTagDF: DataFrame, importCommercialDF: DataFrame): (DataFrame, DataFrame) = {

        var orderTempResult: DataFrame = orderWithoutOrderIdDF
          .groupBy("st_tm", "order_id", "old_account_id", "old_account", "og_pid",
              "old_product_name", "old_product_type_str", "old_data_affiliation_name")
          .agg(
              count("SYS_ORDER_ID").as("FILL_CNT"),
              sum("IS_EFFECTIVE").as("EFFECTIVE_CNT"),
              sum("IS_ORDER_SUCCESS").as("ORDER_CNT"),
              sum("IS_ACTIVE").as("ACTIVE_CNT"),
              sum("IS_PUSH_MEDIA").as("PUSH_MEDIA_CNT")
          )
          .withColumnRenamed("old_account_id", "order_account_id")
          .withColumnRenamed("old_account", "order_account")
          .withColumnRenamed("og_pid", "order_pid")
          .withColumnRenamed("old_product_name", "order_product_name")
          .withColumnRenamed("old_product_type_str", "order_product_type_str")
          .withColumnRenamed("old_data_affiliation_name", "order_data_affiliation_name")
          .select("st_tm", "order_id", "fill_cnt", "effective_cnt", "order_cnt", "active_cnt", "push_media_cnt",
              "order_account_id", "order_account", "order_pid", "order_product_name", "order_product_type_str", "order_data_affiliation_name")

        /*
        用于补充的维度信息有：
        账号ID： old_account_id
        账号：   old_account
        合作类型: 基于og_pid关联【ds1152_channel_info】中url解析出来的pid，取到投放场景字段 delivery_type，并映射出中文，中文枚举如下：1直播、2短视频、3短视频投流、4直播投流
        PID： og_pid
        产品名称: old_product_name
        业务类型: old_product_type_str
        数据归属: old_data_affiliation_name
        */
        // 新增订单域数据的维度信息 - 用于全关联
        val channelJoinDF = channelDF
          .withColumn("pid", regexp_extract(col("url"), "[&|#|$|\\?]pid=([0-9]+)", 1))
          .select("pid", "delivery_type")
        // udf：合作类型名称的映射关系
        val deliveryTypeMapName = udf((delivery_type: String) => {
            delivery_type match {
                case "1" => "直播"
                case "2" => "短视频"
                case "3" => "短视频投流"
                case "4" => "直播投流"
                case _ => "其他"
            }
        })

        // 基于 pid 关联标签和商务信息
        val tabChannelJoinDF = tabChannelDF
          .select("pid", "tab_pid")
          .withColumnRenamed("pid", "main_pid")
        val commercialJoinDF = importCommercialDF
          .select("effect_time", "pid", "clean_cop_type", "commercial_name_import")
          .withColumnRenamed("pid", "main_pid")
          .withColumnRenamed("commercial_name_import", "order_commercial_name")
        val tagJoinDF = importTagDF
          .select("pid", "clean_cop_type", "tag_name_import")
          .withColumnRenamed("pid", "main_pid")
          .withColumnRenamed("tag_name_import", "order_tag_name")

        // 订单缺失的必要维度信息补充完成
        orderTempResult = orderTempResult.as("o")
          // 关联业务类型
          .join(channelJoinDF.as("c"), expr("o.order_pid = c.pid"), "left")
          .selectExpr("o.*", "c.delivery_type")
          .na.fill("")
          .withColumn("order_collaboration_type", deliveryTypeMapName(col("delivery_type")))
          .drop("delivery_type")
          .as("o")
          // 关联 tab pid 信息，使用主pid进行关联标签和商务
          .join(tabChannelJoinDF.as("tab"), expr("o.order_pid = tab.tab_pid"), "left")
          .select("o.*", "tab.main_pid")
          .withColumn("main_pid",
              when(col("main_pid").isNull, col("order_pid")).otherwise(col("main_pid")))
          .withColumn("EFFECT_TIME", date_format(col("st_tm"), "yyyy-MM"))
          .withColumn("CLEAN_COP_TYPE", when(col("order_collaboration_type").contains("直播"), lit("直播"))
            .when(col("order_collaboration_type").contains("短视频"), lit("短视频"))
            .otherwise(lit("其他")))
          // 关联标签和商务信息
          .join(commercialJoinDF, Seq("effect_time", "main_pid", "clean_cop_type"), "left")
          .join(broadcast(tagJoinDF), Seq("main_pid", "clean_cop_type"), "left")
          .select("st_tm", "order_account_id", "order_account", "order_pid", "order_product_name", "order_product_type_str",
              "order_data_affiliation_name", "order_collaboration_type", "order_commercial_name", "order_tag_name",
              "order_id", "fill_cnt", "effective_cnt", "order_cnt", "active_cnt", "push_media_cnt")
          .na.fill("").na.fill(0)
        orderTempResult.cache()

        // 筛选视频和直播的部分订单信息
        val videoOrderData = orderTempResult.filter(col("order_collaboration_type").isin("短视频", "短视频投流", "其他"))
        val liveOrderData =  orderTempResult.filter(col("order_collaboration_type").isin("直播", "直播投流"))
          .withColumnRenamed("st_tm", "order_st_tm")

        orderTempResult.unpersist()
        (videoOrderData, liveOrderData)
    }

  /**
   * 计算直播一口价订单数
   *
   * @param orderDF
   * @return
   */
  def getYkjOrderResult(orderDF: DataFrame): DataFrame = {

    val liveOrderData = orderDF
      .groupBy("ST_TM", "PID")
      .agg(
        count("SYS_ORDER_ID").as("FILL_CNT"),
        sum("IS_EFFECTIVE").as("EFFECTIVE_CNT"),
        sum("IS_ORDER_SUCCESS").as("ORDER_CNT"),
        sum("IS_ACTIVE").as("ACTIVE_CNT"),
        sum("IS_PUSH_MEDIA").as("PUSH_MEDIA_CNT")
      )
      .select("ST_TM", "PID", "FILL_CNT", "EFFECTIVE_CNT", "ORDER_CNT", "ACTIVE_CNT", "PUSH_MEDIA_CNT")

    liveOrderData
  }

  /**
   * 合并短视频结果数据
   *
   * @param ksStarOrderWideTable
   * @param videoOrderData
   * @param videoIncomeData
   * @param rebate
   * @return
   */
  def mergeNormalVideoResult(ksStarOrderWideTable: DataFrame, videoOrderData: DataFrame, videoIncomeData: DataFrame,
                             rebate: DataFrame, consume: DataFrame): DataFrame = {

    val win = Window.partitionBy("ST_TM", "ORDER_ID").orderBy("ORDER_BY_KEY").rowsBetween(-10000, 10000)
    val win2 = Window.partitionBy("ST_TM", "STAR_RELEASE_TIME_TMP", "PID").orderBy("ORDER_BY_KEY").rowsBetween(-10000, 10000)
    val win3 = Window.partitionBy("ST_TM", "STAR_RELEASE_TIME_TMP", "PID").orderBy(asc("STAR_RELEASE_TIME"))
    val win4 = Window.partitionBy("ST_TM", "ORDER_ID").orderBy("ORDER_BY_KEY")

      val win5 = Window.partitionBy("ST_TM", "order_pid").orderBy(asc("ST_TM"))


    ksStarOrderWideTable
      .filter(col("COLLABORATION_TYPE").contains("短视频"))
      .withColumn("STAR_RELEASE_TIME_TMP", date_format(col("STAR_RELEASE_TIME"), "yyyy-MM-dd").cast(DateType))
      .withColumn("CONVERSION_NUM", when(col("CONVERSION_NUM").equalTo(0), col("FORM_SUBMISSION_NUM")).otherwise(col("CONVERSION_NUM")))

      // 新增临时转化数，取转化数、助推订单的表单提交数差值、订单的表单提交数，至少取其一进行拆分
      .withColumn("TMP_CONVERT_CNT", col("CONVERSION_NUM") + col("SUBMISSIONS_NUMBER_DIFF") + col("FORM_SUBMISSION_NUM")) //转化数+助推提交数+表单提交数
      .withColumn("ORDER_BY_KEY", col("ORDER_ID") + col("SUPPLEMENT_ORDER_ID"))
      .withColumn("ORDER_ID_TOTAL_CONVERT_CNT", sum("TMP_CONVERT_CNT").over(win)) //order_id维度转化总数
      .withColumn("PID_TOTAL_CONVERT_CNT", sum("TMP_CONVERT_CNT").over(win2)) // pid维度转化总数
      .withColumn("PID_RN", row_number().over(win3))
      .withColumn("ORDER_ID_RN", row_number().over(win4))
      .withColumn("ORDER_ID_CONVERT_RATE", col("TMP_CONVERT_CNT") / col("ORDER_ID_TOTAL_CONVERT_CNT")) //order_id维度转化数占比
      .withColumn("PID_CONVERT_RATE", col("TMP_CONVERT_CNT") / col("PID_TOTAL_CONVERT_CNT")) //pid维度转化数占比
      .as("ks")
      .join(
          videoOrderData
            .withColumnRenamed("order_id", "old_order_id")
            .withColumnRenamed("st_tm", "old_st_tm")
            .as("o"),
          expr("ks.ST_TM = o.old_st_tm and ks.ORDER_ID = o.old_order_id"), "full")
      // orderID为空的去订单表中的信息
      .withColumn("is_order", when(col("st_tm").isNull, lit(1)).otherwise(0))
      .withColumn("account_id", when(col("is_order").equalTo(1), col("order_account_id")).otherwise(col("account_id")))
      .withColumn("account", when(col("is_order").equalTo(1), col("order_account")).otherwise(col("account")))
      .withColumn("collaboration_type", when(col("is_order").equalTo(1), col("order_collaboration_type")).otherwise(col("collaboration_type")))
      .withColumn("PID", when(col("is_order").equalTo(1), col("order_pid")).otherwise(col("PID")))
      .withColumn("product_name", when(col("is_order").equalTo(1), col("order_product_name")).otherwise(col("product_name")))
      .withColumn("business_name", when(col("is_order").equalTo(1), col("order_product_type_str")).otherwise(col("business_name")))
      .withColumn("data_affiliation_name", when(col("is_order").equalTo(1), col("order_data_affiliation_name")).otherwise(col("data_affiliation_name")))
      .withColumn("order_id", when(col("is_order").equalTo(1), col("old_order_id")).otherwise(col("order_id")))
      .withColumn("st_tm", when(col("is_order").equalTo(1), col("old_st_tm")).otherwise(col("st_tm")))
      .withColumn("pt_day", when(col("is_order").equalTo(1), date_format(col("old_st_tm"), "yyyyMMdd")).otherwise(col("pt_day")))

      .join(videoIncomeData, Seq("ST_TM", "PID"), "left")
      .join(rebate, Seq("ST_TM", "ACCOUNT_ID"), "left")
      .join(consume, Seq("ST_TM", "PID"), "left")
      .withColumn("MEDIA_CONSUME",
          when(datediff(col("ST_TM"), col("STAR_RELEASE_TIME_TMP")).equalTo(0), col("MEDIA_CONSUME"))
            .when(col("is_order").equalTo(1), col("MEDIA_CONSUME")) // 订单为空的直接挂媒体消耗
            .otherwise(0))
      .na.fill("").na.fill(0)
      .withColumn("order_pid_rn", row_number().over(win5))

      .withColumn("FILL_CNT_SPLIT", (col("FILL_CNT") * col("ORDER_ID_CONVERT_RATE")).cast("decimal(18,6)"))
      .withColumn("EFFECTIVE_CNT_SPLIT", (col("EFFECTIVE_CNT") * col("ORDER_ID_CONVERT_RATE")).cast("decimal(18,6)"))
      .withColumn("ORDER_CNT_SPLIT", (col("ORDER_CNT") * col("ORDER_ID_CONVERT_RATE")).cast("decimal(18,6)"))
      .withColumn("ACTIVE_CNT_SPLIT", (col("ACTIVE_CNT") * col("ORDER_ID_CONVERT_RATE")).cast("decimal(18,6)"))
      .withColumn("PUSH_MEDIA_CNT_SPLIT", (col("PUSH_MEDIA_CNT") * col("ORDER_ID_CONVERT_RATE")).cast("decimal(18,6)"))
      .withColumn("MEDIA_CONSUME_SPLIT", (col("MEDIA_CONSUME") * col("PID_CONVERT_RATE")).cast("decimal(18,6)"))

      // 针对  转化总数 = 0时，【中小渠道消耗】和【订单数据】取回未拆分的值
      .withColumn("MEDIA_CONSUME",
          when(col("PID_TOTAL_CONVERT_CNT").equalTo(0) and col("PID_RN").equalTo(1), col("MEDIA_CONSUME"))
            .when(col("is_order").equalTo(1) and col("order_pid_rn").equalTo(1), col("MEDIA_CONSUME")) // 订单为空的直接挂媒体消耗
            .otherwise(col("MEDIA_CONSUME_SPLIT")).cast("decimal(18,6)"))
      .withColumn("FILL_CNT",
          when(col("ORDER_ID_TOTAL_CONVERT_CNT").equalTo(0) and col("ORDER_ID_RN").equalTo(1), col("FILL_CNT"))
            .when(col("is_order").equalTo(1), col("FILL_CNT"))
            .otherwise(col("FILL_CNT_SPLIT")).cast("decimal(18,6)"))
      .withColumn("EFFECTIVE_CNT",
          when(col("ORDER_ID_TOTAL_CONVERT_CNT").equalTo(0) and col("ORDER_ID_RN").equalTo(1), col("EFFECTIVE_CNT"))
            .when(col("is_order").equalTo(1), col("EFFECTIVE_CNT"))
            .otherwise(col("EFFECTIVE_CNT_SPLIT")).cast("decimal(18,6)"))
      .withColumn("ORDER_CNT",
          when(col("ORDER_ID_TOTAL_CONVERT_CNT").equalTo(0) and col("ORDER_ID_RN").equalTo(1), col("ORDER_CNT"))
            .when(col("is_order").equalTo(1), col("ORDER_CNT"))
            .otherwise(col("ORDER_CNT_SPLIT")).cast("decimal(18,6)"))
      .withColumn("ACTIVE_CNT",
          when(col("ORDER_ID_TOTAL_CONVERT_CNT").equalTo(0) and col("ORDER_ID_RN").equalTo(1), col("ACTIVE_CNT"))
            .when(col("is_order").equalTo(1), col("ACTIVE_CNT"))
            .otherwise(col("ACTIVE_CNT_SPLIT")).cast("decimal(18,6)"))
      .withColumn("PUSH_MEDIA_CNT",
          when(col("ORDER_ID_TOTAL_CONVERT_CNT").equalTo(0) and col("ORDER_ID_RN").equalTo(1), col("PUSH_MEDIA_CNT"))
            .when(col("is_order").equalTo(1), col("PUSH_MEDIA_CNT"))
            .otherwise(col("PUSH_MEDIA_CNT_SPLIT")).cast("decimal(18,6)"))

      .withColumn("PRED_ACTIVE_CNT",
        when(col("ACTIVE_CNT").gt(0),
          (col("SINGLE_PRED_ACTIVE_CNT") * col("ACTIVE_CNT")).cast("decimal(18,6)")
        )
          .otherwise(col("SINGLE_PRED_ACTIVE_CNT").cast("decimal(18,6)"))
      )
      .withColumn("ACTIVATE_INCOME", (col("SINGLE_ACTIVATE_INCOME") * col("ACTIVE_CNT")).cast("decimal(18,6)"))
      .withColumn("PRED_ACTIVATE_INCOME",
        when(col("ACTIVE_CNT").gt(0),
          (col("SINGLE_PRED_ACTIVATE_INCOME") * col("ACTIVE_CNT")).cast("decimal(18,6)")
        )
          .otherwise(col("SINGLE_PRED_ACTIVATE_INCOME").cast("decimal(18,6)"))
      )


      .withColumn("PRODUCT_BIG_TYPE", when(col("PRODUCT_NAME").contains("集运"), lit("集运")).otherwise(lit("分省")))
      .na.fill("")
      .na.fill(0)

      .select("ST_TM", "ACCOUNT_ID", "ACCOUNT", "STAR_RELEASE_TIME", "DURATION", "TASK_NAME", "TASK_ID", "TASK_STATUS_DESC", "TASK_CREATE_TIME", "ORDER_ID", "STAR_NAME",
        "USER_ID", "COLLABORATION_TYPE", "TAG_NAME", "COMMERCIAL_NAME", "PID", "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "ORDER_VIEW", "ORDER_PLAY", "ORDER_ACTION", "CONVERSION_NUM",
        "COST", "SUPPLEMENT_ORDER_ID", "PROMOTION_BEGIN_TIME", "PROMOTION_CLOSING_TIME", "TARGET_TYPE", "AMOUNT", "UNIT_PRICE", "PROMOTION_STATUS", "PLAY_DIFF",
        "ACTION_DIFF", "COMMENT_DIFF", "SUBMISSIONS_NUMBER_DIFF", "CONSUME_AMOUNT_DIFF", "ADMIRE_DIFF", "PLAY_3S_CNT", "CONVERSION_DIFF", "PRODUCT_NAME", "FILL_CNT", "EFFECTIVE_CNT",
        "ORDER_CNT", "ACTIVE_CNT", "PRED_ACTIVE_CNT", "ACTIVATE_INCOME", "PRED_ACTIVATE_INCOME", "CALCULATE_COST", "CALCULATE_CONSUME_AMOUNT", "REBATE", "BOOST_REBATE", "MEDIA_CONSUME",
        "PRODUCT_BIG_TYPE", "PUSH_MEDIA_CNT", "FORM_SUBMISSION_NUM", "REAL_AMOUNT",
        "APP_INVOKED_CNT_DIFF", "PAY_CNT_DIFF", "ACTIVATE_TIME_RETAIN_CNT_DIFF", "PASS_BACK_TIME_RETAIN_CNT_DIFF", "APP_INVOKED_COST", "PAY_COST", "ACTIVATE_TIME_RETAIN_COST",
        "PASS_BACK_TIME_RETAIN_COST", "ORDER_ACTIVATION_NUM", "ORDER_PAY_NUM", "CPA", "is_order",
        "pt_day")
  }

  /**
   * 合并直播结果数据
   *
   * @param ksStarOrderWideTable
   * @param ksStarOrderWideTable
   * @param liveIncomeData
   * @return
   */
  def mergeNormalLiveResult(ksStarOrderWideTable: DataFrame, liveOrderData: DataFrame, liveIncomeData: DataFrame, consume: DataFrame): DataFrame = {

      val win = Window.partitionBy("ST_TM", "account_id", "PID").orderBy(asc("STAR_RELEASE_TIME"))

      ksStarOrderWideTable
        .filter(col("COLLABORATION_TYPE").contains("直播"))
        .as("ks")
        .join(
            liveOrderData.withColumnRenamed("st_tm", "order_st_tm")
            , Seq("ORDER_ID"), "full")

        // 处理订单为空的部分，订单为空则取订单域中的维度信息
        .withColumn("is_order", when(col("st_tm").isNull, lit(1)).otherwise(0))
        .withColumn("account_id", when(col("is_order").equalTo(1), col("order_account_id")).otherwise(col("account_id")))
        .withColumn("account", when(col("is_order").equalTo(1), col("order_account")).otherwise(col("account")))
        .withColumn("collaboration_type", when(col("is_order").equalTo(1), col("order_collaboration_type")).otherwise(col("collaboration_type")))
        .withColumn("PID", when(col("is_order").equalTo(1), col("order_pid")).otherwise(col("PID")))
        .withColumn("product_name", when(col("is_order").equalTo(1), col("order_product_name")).otherwise(col("product_name")))
        .withColumn("business_name", when(col("is_order").equalTo(1), col("order_product_type_str")).otherwise(col("business_name")))
        .withColumn("data_affiliation_name", when(col("is_order").equalTo(1), col("order_data_affiliation_name")).otherwise(col("data_affiliation_name")))
        .withColumn("pt_day", when(col("is_order").equalTo(1), date_format(col("order_st_tm"), "yyyyMMdd")).otherwise(col("pt_day")))
        .withColumn("st_tm", when(col("is_order").equalTo(1), col("order_st_tm")).otherwise(col("st_tm")))
        .withColumn("rn", row_number().over(win))
        .as("o")
        // 消耗
        .join(consume.as("c"), expr("o.ST_TM = c.ST_TM and o.PID = c.PID and o.rn = 1"), "left")
        .select("o.*", "c.MEDIA_CONSUME")

        .join(liveIncomeData, Seq("PID"), "left")
        .na.fill(0)
        .withColumn("PRED_ACTIVE_CNT", col("SINGLE_PRED_ACTIVE_CNT") * col("ACTIVE_CNT"))
        .withColumn("ACTIVATE_INCOME", col("SINGLE_ACTIVATE_INCOME") * col("ACTIVE_CNT"))
        .withColumn("PRED_ACTIVATE_INCOME", col("SINGLE_PRED_ACTIVATE_INCOME") * col("ACTIVE_CNT"))
        .withColumn("PUSH_MEDIA_CNT", col("PUSH_MEDIA_CNT").cast("decimal(18,6)"))
        .withColumn("FILL_CNT", col("FILL_CNT").cast("decimal(18,6)"))
        .withColumn("EFFECTIVE_CNT", col("EFFECTIVE_CNT").cast("decimal(18,6)"))
        .withColumn("ORDER_CNT", col("ORDER_CNT").cast("decimal(18,6)"))
        .withColumn("ACTIVE_CNT", col("ACTIVE_CNT").cast("decimal(18,6)"))
        .withColumn("MEDIA_CONSUME", col("MEDIA_CONSUME").cast("decimal(18,6)"))

  }

  /**
   * 合并直播一口价结果数据
   *
   * @param ksStarOrderWideTable
   * @param liveOrderData
   * @param liveIncomeData
   * @return
   */
  def mergeYkjLiveResult(ksStarOrderWideTable: DataFrame, liveOrderData: DataFrame, liveIncomeData: DataFrame, consume: DataFrame)
  : DataFrame = {

    // 将订单数据与收入数据合并
    val orderIncomeDF = liveOrderData.join(liveIncomeData, Seq("ST_TM", "PID"), "full")

    // 获取快手聚星数据维度，用于后续关联匹配最近数据
    val dimensionDF = ksStarOrderWideTable.select("ST_TM", "PID")
      .distinct()

    val win = Window.partitionBy("b.ST_TM", "b.PID").orderBy(col("time_diff"))
    val orderIncomeResult = dimensionDF.alias("a")
      .join(
        orderIncomeDF.alias("b"),
        col("a.PID").equalTo(col("b.PID"))
          and col("b.ST_TM").between(col("a.ST_TM"), date_add(col("a.ST_TM"), this.OLD_DATA_MAX_DAY)),
        "right_outer"
      )
      // 剔除关联不到的数据,以及维度数据晚于营收数据
      .filter(col("a.ST_TM").isNotNull and col("a.ST_TM").leq(col("b.ST_TM")))
      // 计算间隔时间
      .withColumn("time_diff", abs(datediff(col("b.ST_TM"), col("a.ST_TM"))))
      // 取间隔时间最小的数据
      .withColumn("rn", row_number().over(win))
      .filter(col("rn").equalTo(1))
      // 以快手聚星数据维度汇总
      .groupBy("a.ST_TM", "a.PID")
      .agg(
        sum("FILL_CNT").as("FILL_CNT"),
        sum("EFFECTIVE_CNT").as("EFFECTIVE_CNT"),
        sum("ORDER_CNT").as("ORDER_CNT"),
        sum("ACTIVE_CNT").as("ACTIVE_CNT"),
        sum("PUSH_MEDIA_CNT").as("PUSH_MEDIA_CNT"),
        sum("INCOME_ACTIVE_CNT").as("INCOME_ACTIVE_CNT"),
        sum("INCOME_PRED_ACTIVE_CNT").as("INCOME_PRED_ACTIVE_CNT"),
        sum("INCOME_ACTIVATE_INCOME").as("INCOME_ACTIVATE_INCOME"),
        sum("INCOME_PRED_ACTIVATE_INCOME").as("INCOME_PRED_ACTIVATE_INCOME"),
      )
      // 计算收入表的均摊单价
      .withColumn("SINGLE_PRED_ACTIVE_CNT", col("INCOME_PRED_ACTIVE_CNT") / col("INCOME_ACTIVE_CNT"))
      .withColumn("SINGLE_ACTIVATE_INCOME", col("INCOME_ACTIVATE_INCOME") / col("INCOME_ACTIVE_CNT"))
      .withColumn("SINGLE_PRED_ACTIVATE_INCOME", col("INCOME_PRED_ACTIVATE_INCOME") / col("INCOME_ACTIVE_CNT"))
      // 根据订单表中激活数据乘以收入表的均摊单价，得到溯源的值
      .withColumn("PRED_ACTIVE_CNT", col("SINGLE_PRED_ACTIVE_CNT") * col("ACTIVE_CNT"))
      .withColumn("ACTIVATE_INCOME", col("SINGLE_ACTIVATE_INCOME") * col("ACTIVE_CNT"))
      .withColumn("PRED_ACTIVATE_INCOME", col("SINGLE_PRED_ACTIVATE_INCOME") * col("ACTIVE_CNT"))
      .na.fill(0)

    // 以快手订单宽表补充订单与收入数据
    val result = ksStarOrderWideTable.join(orderIncomeResult, Seq("ST_TM", "PID"), "left")
      .join(consume, Seq("ST_TM", "PID"), "left")
      .na.fill(0)

    result
  }
}


// ================== ScopeKuaiShouStarDi.scala ==================
package com.junbo.dw.scope.mcn.kuaishoustar.tm

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.mcn.xingtu_star_task.di.ScopeMcnXingTuQuickTaskVideoLinkDi.insertTiDB
import com.junbo.dw.service.media.kuaishou.star.tm.{TmKuaishouStartBiService, TmKuaishouStartDiService}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.{DateType, StringType}
import org.apache.spark.sql.{DataFrame, SparkSession}

/**
 * 日期：2023-09-14
 * 作者：邝灼均
 */
object ScopeKuaiShouStarDi extends AppBase{
  override val appName: String = "快手聚星日表"

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val hour: String = DateTimeUtil.getDateStr("HH")
    val mainTime = List("05", "09", "12", "15", "18", "21","23")
    if( mainTime.contains(hour)) {
      println("跑数时间："+hour)
      val kuaishouStartBiDF = new TmKuaishouStartBiService().getDF().filter(filterPtDay)

      val result = statDi(kuaishouStartBiDF)

      val kuaishouStartDiService = new TmKuaishouStartDiService()
      insertDF(result, kuaishouStartDiService)
      insertTiDB(result, kuaishouStartDiService)
      kuaishouStartDiService.syncFineData()
    }

    // 测试表跑数
//    val kuaishouStartBiDF = spark.read.table("TM_KUAISHOU_START_BI_TEST").filter(filterPtDay)
//
//    val result = statDi(kuaishouStartBiDF)
//
//    insertHiveWithTableName(result,"TM_KUAISHOU_START_DI_TEST")
  }


  /**
   * 快手聚星日表统计
   * @param kuaishouStartBiDF
   * @return
   */
  def statDi(kuaishouStartBiDF:DataFrame):DataFrame={

    kuaishouStartBiDF

      .groupBy("ST_TM", "BUSINESS_NAME", "DATA_AFFILIATION_NAME", "ACCOUNT_ID", "ACCOUNT", "MEDIA_NAME","PROJECT_CODE","OPTIMIZER","ACCOUNT_NAME","ACCOUNT_OPERATE_TYPE",
      "ORDER_ID", "STAR_NAME", "USER_ID", "STAR_INFO", "COMMERCIAL_NAME","PAGE_URL", "PAGE_ID", "PID", "PRODUCT_NAME","AGENT","MAKE_COLLECTIONS"
        ,"TASK_ID", "TASK_NAME", "TASK_STATUS_DESC","CLEAN_TASK_NAME", "STAR_RELEASE_TIME", "SUPPLEMENT_ORDER_ID", "PROMOTION_BEGIN_TIME", "CLOSING_TIME",
      "TARGET_TYPE", "AMOUNT", "UNIT_PRICE", "CREATION_TIME","STATUS")
      .agg(
        sum("REAL_AMOUNT").as("REAL_AMOUNT"),
        sum("PLAY_DIFF").as("PLAY_DIFF"),
        sum("ACTION_DIFF").as("ACTION_DIFF"),
        sum("COMMENT_DIFF").as("COMMENT_DIFF"),
        sum("SUBMISSIONS_NUMBER_DIFF").as("SUBMISSIONS_NUMBER_DIFF"),
        sum("CONSUME_AMOUNT_DIFF").as("CONSUME_AMOUNT_DIFF"),
        sum("ADMIRE_DIFF").as("ADMIRE_DIFF"),
        sum("PLAYED3S_CNT_DIFF").as("PLAYED3S_CNT_DIFF"),
        sum("CONVERSION_DIFF").as("CONVERSION_DIFF"),
        sum("ORDER_PLAY_DIFF").as("ORDER_PLAY_DIFF"),
        sum("ORDER_ACTION_DIFF").as("ORDER_ACTION_DIFF"),
        sum("ORDER_VIEW_DIFF").as("ORDER_VIEW_DIFF"),

        sum("APP_INVOKED_CNT_DIFF").as("APP_INVOKED_CNT_DIFF"),
        sum("PAY_CNT_DIFF").as("PAY_CNT_DIFF"),
        sum("ACTIVATE_TIME_RETAIN_CNT_DIFF").as("ACTIVATE_TIME_RETAIN_CNT_DIFF"),
        sum("PASS_BACK_TIME_RETAIN_CNT_DIFF").as("PASS_BACK_TIME_RETAIN_CNT_DIFF"),
        max("APP_INVOKED_COST").as("APP_INVOKED_COST"),
        max("PAY_COST").as("PAY_COST"),
        max("ACTIVATE_TIME_RETAIN_COST").as("ACTIVATE_TIME_RETAIN_COST"),
        max("PASS_BACK_TIME_RETAIN_COST").as("PASS_BACK_TIME_RETAIN_COST"),
        max("CPA").as("CPA")
      )
      .withColumn("ST_TM", date_format(col("ST_TM"), "yyyy-MM-dd").cast(DateType))
      .withColumn("pt_day", date_format(col("ST_TM"), "yyyyMMdd").cast(StringType))
      // 处理垃圾数据
      .withColumn("ACTIVATE_TIME_RETAIN_CNT_DIFF",when(col("SUPPLEMENT_ORDER_ID").isin("1062674950058313") and !col("pt_day").between("20250403","20250404"),lit(0)).otherwise(col("ACTIVATE_TIME_RETAIN_CNT_DIFF")))
      .withColumn("PASS_BACK_TIME_RETAIN_CNT_DIFF",when(col("SUPPLEMENT_ORDER_ID").isin("1062674950058313") and !col("pt_day").between("20250403","20250404"),lit(0)).otherwise(col("PASS_BACK_TIME_RETAIN_CNT_DIFF")))
  }
}


// ================== ScopeMcnXingTuQuickTaskLiveTaskETL.scala ==================
package com.junbo.dw.scope.mcn.xingtu_star_task.etl

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.analyse.mcn.{TdKsQuickTaskLiveTaskService, ToKsQuickTaskLiveTaskService}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions.{col, desc, row_number}
import org.apache.spark.sql.{Column, DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object ScopeMcnXingTuQuickTaskLiveTaskETL extends AppBase {

  override val appName: String = "星图星任务-直播任务数据清洗"

  /**
   * 日志对象
   */
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    logger.info(s"开始执行 ${appName} ...")

    etlTaskData(paramStartTimeString, paramEndTimeString)

    logger.info(s"结束执行 ${appName} ...")
  }

  /**
   * 清洗任务数据
   *
   * @param startTime
   * @param endTime
   * @param spark
   */
  def etlTaskData(startTime: String, endTime: String)(implicit spark: SparkSession) = {

    logger.info(s"1:加载快手聚星-星任务(直播)任务原始数据...")
    val taskData = loadTaskData(startTime, endTime)

    logger.info(s"2:获取最新快手聚星-星任务(直播)任务数据...")
    val lastTaskData = getLastTaskData(taskData)

    logger.info(s"3:加载快手聚星-星任务(直播)任务历史数据...")
    val historyTaskData = loadHistoryTaskData(startTime, endTime)

    logger.info(s"4:获取快手聚星-星任务(直播)任务缺失数据...")
    val defectTaskData = getDefectTaskData(lastTaskData, historyTaskData)

    logger.info(s"5:合并快手聚星-星任务(直播)任务数据...")
    val mergeTaskData = mergeTask(lastTaskData, defectTaskData)

    logger.info(s"6:写入快手聚星-星任务(直播)任务数据...")
    val taskService = new TdKsQuickTaskLiveTaskService()
    insertDF(mergeTaskData, taskService)
  }

  /**
   * 合并数据
   *
   * @param dataDF1
   * @param dataDF2
   * @return
   */
  def mergeTask(dataDF1: DataFrame, dataDF2: DataFrame): DataFrame = {

    dataDF1.unionByName(dataDF2)
  }

  /**
   * 获取缺失任务数据
   *
   * @param lastTaskData
   * @param backTaskData
   * @return
   */
  def getDefectTaskData(lastTaskData: DataFrame, backTaskData: DataFrame): DataFrame = {

    backTaskData.join(lastTaskData, Seq("TASK_ID"), "left_anti")
  }

  /**
   * 加载任务历史数据
   *
   * @param startTime
   * @param endTime
   * @param spark
   * @return
   */
  def loadHistoryTaskData(startTime: String, endTime: String)(implicit spark: SparkSession): DataFrame = {

    val timeFilter = getTimeFilter(startTime, endTime)
    new TdKsQuickTaskLiveTaskService().getDF()
      .filter(timeFilter)
  }

  /**
   * 获取最新任务数据
   *
   * @param dataDF
   * @return
   */
  def getLastTaskData(dataDF: DataFrame): DataFrame = {

    val win = Window.partitionBy("TASK_ID").orderBy(desc("SPIDER_TIME"))

    dataDF.withColumn("rn", row_number().over(win))
      .filter(col("rn").equalTo(1)).drop("rn")
  }

  /**
   * 加载快手聚星-星任务(直播)任务原始数据
   *
   * @param startTime
   * @param endTime
   * @param spark
   * @return
   */
  def loadTaskData(startTime: String, endTime: String)(implicit spark: SparkSession): DataFrame = {

    val timeFilter = getTimeFilter(startTime, endTime)

    new ToKsQuickTaskLiveTaskService().getDF()
      .filter(timeFilter)
      .withColumnRenamed("create_time", "CREATE_TIME")
      .withColumnRenamed("advertiser_id", "ADVERTISER_ID")
      .withColumnRenamed("account", "ACCOUNT")
      .withColumnRenamed("task_id", "TASK_ID")
      .withColumnRenamed("task_name", "TASK_NAME")
      .withColumnRenamed("task_status", "TASK_STATUS")
      .withColumnRenamed("task_status_desc", "TASK_STATUS_DESC")
      .withColumnRenamed("activity_title_jump_url", "ACTIVITY_TITLE_JUMP_URL")
      .withColumnRenamed("spider_time", "SPIDER_TIME")
      .withColumnRenamed("channel", "CHANNEL")
      .withColumnRenamed("batch_no", "BATCH_NO")
      .withColumnRenamed("pt_day", "pt_day")
  }


  /**
   * 获取时间筛选条件
   *
   * @param startTime
   * @param endTime
   * @return
   */
  def getTimeFilter(startTime: String, endTime: String): Column = {

    val startDay = startTime.replace("-", "")
    val endDay = endTime.replace("-", "")

    val filter = col("pt_day").between(startDay, endDay)

    filter
  }
}


// ================== AdsBiMcnAnchorCommercialStatsDi.scala ==================
package com.junbo.dw.scope.mcn.xingtu.tm

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.analytics.util.DateTimeUtil.getDayList
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.analyse.mcn.TmAnalystsMcnDiService
import com.junbo.dw.service.media.xingtu.tm.AdsBiMcnAnchorCommercialStatsDiService
import com.junbo.dw.service.salecard.di.SalecardOrderTopicService
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.DecimalType
import org.apache.spark.sql.{DataFrame, SaveMode, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

object AdsBiMcnAnchorCommercialStatsDi extends AppBase {

  override val appName: String = "xingtu_anchor_churn_notification"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)
  private var minPt: String = _
  private var maxPt: String = _
  private var anchorMinPt: String = _
  private var anchorMaxPt: String = _

  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val dayList = getDayList(paramStartTimeString,paramEndTimeString)
    val service = new AdsBiMcnAnchorCommercialStatsDiService
    for (day <- dayList) {
      this.minPt = DateTimeUtil.getDateString(day, -75).replace("-", "")
      this.maxPt = DateTimeUtil.getDateString(day).replace("-", "")
      this.anchorMinPt = DateTimeUtil.getDateString(day, -6).replace("-", "")
      this.anchorMaxPt = DateTimeUtil.getDateString(day).replace("-", "")
      logger.info("正在处理:" + day)

      val mcnDF = new TmAnalystsMcnDiService().getDF().filter(col("pt_day").between(minPt, maxPt)).cache()
      logger.info("获取近76天达人数据")
      val anchorsDF = getMcnDF(mcnDF)

      logger.info("获取近7天直播过的达人uid")
      val anchorsLast7DF = get7DaysMcnDF(mcnDF).cache()

      logger.info("获取近76天订单数据")
      val saleCardOrderDF = new SalecardOrderTopicService().getDF()
      val orderDF = getOrderDF(saleCardOrderDF, mcnDF)

      logger.info("构造全日期达人信息")
      val fullDF = getAllDateDF(anchorsDF)

      logger.info("关联订单数据，达人粒度度计算每日订单数")
      val anchorOrderDF = joinDF(fullDF,orderDF)

      logger.info("计算短期流失")
      val withLagsDF = getWithLagsDF(anchorOrderDF)

      logger.info("计算自然周期流失")
      val allResult = getPeriodDF(withLagsDF)


      logger.info("过滤近七天直播达人数据")
      val result = getFilterResultDF(allResult, anchorsLast7DF)
      result.cache()

      logger.info("结果写入Hive")
      insertDF(result,service)
    }

    logger.info("结果写入TiDB")
    val result4TiDB = service.getDF().filter(filterPtDay)
    insertTiDB(result4TiDB, service)

    logger.info("刷新北极星报表数据")
    service.syncFineData()

  }

  /**
   * 筛选近七天直播达人
   * @param allResult
   * @param anchorsLast7DF
   * @return
   */
  private def getFilterResultDF(allResult: DataFrame, anchorsLast7DF:DataFrame): DataFrame = {
    allResult.join(anchorsLast7DF,Seq("anchor_uid"),"inner").na.fill("").na.fill(0)
  }

  /**
   * 获取近7日直播达人uid
   * @param dataDF
   * @return
   */
  def get7DaysMcnDF(dataDF: DataFrame): DataFrame = {
    val AnchorsLast7DF = dataDF
      .filter(col("pt_day").between(anchorMinPt, anchorMaxPt))
      .filter(col("cop_type").startsWith("直播"))
      .select("anchor_uid").distinct()

    AnchorsLast7DF
  }

    /**
     * 获取mcn数据
     *
     * @param dataDF
     * @return
     */
    def getMcnDF(dataDF: DataFrame): DataFrame = {
      val filteredDF = dataDF
        .select("anchor_uid", "anchor_name", "live_room_id", "commercial_name", "pt_day", "cop_type")
        .filter(col("pt_day").between(minPt, maxPt))
        .filter(col("cop_type").startsWith("直播"))

      // 取每个 anchor_uid 最新的非空 commercial_name
      val windowSpec = Window.partitionBy("anchor_uid").orderBy(col("pt_day").desc)

      val latestCommercialDF = filteredDF
        .withColumn(
          "latest_commercial_name",
          first(
            when(col("commercial_name").isNotNull && col("commercial_name") =!= "", col("commercial_name"))
              .otherwise(col("commercial_name")),
            ignoreNulls = true
          ).over(windowSpec)
        )
        .select("anchor_uid", "latest_commercial_name")
        .dropDuplicates("anchor_uid")

      // 把最新 commercial_name 关联回达人信息
      val anchorsDF = filteredDF
        .select("anchor_uid", "anchor_name", "live_room_id")
        .dropDuplicates("anchor_uid", "anchor_name", "live_room_id")
        .join(latestCommercialDF, Seq("anchor_uid"), "left")
        .withColumnRenamed("latest_commercial_name", "commercial_name")
      anchorsDF
    }


  /**
     * 获取订单数据
     *
     * @param orderDF
     * @return
     */
    def getOrderDF(orderDF: DataFrame ,mcnDF:DataFrame): DataFrame = {
      // 由于直播可能会跨天，将订单日期归为直播当天
      // 获取开播日期
      val startPtDayDF = mcnDF
        .filter(col("cop_type").startsWith("直播"))
        .select("live_room_id", "pt_day")
        .withColumnRenamed("pt_day", "start_pt_day")
        .dropDuplicates("live_room_id")

      val filterOrderDF = orderDF
        .filter(col("pt_day").between(minPt,maxPt)
          && col("old_media_name") === "星图"
          && col("product_type_str") === "号卡"
          && col("hiject_status_str") === "无"
          && col("two_market_str") =!= "回捞新订单")
        .select("pt_day","url","sys_order_id","is_order_success")
        .withColumn("live_room_id", regexp_extract(col("url"), "live_room_id=(.+?)(&|#|h|$)", 1))
        .withColumn("item_id", regexp_extract(col("url"), "item_id=(.+?)(&|#|h|$)", 1))
        .withColumn("room_id", regexp_extract(col("url"), "&room_id=(.+?)(&|#|h|$)", 1))
        .withColumn("live_room_id",coalesce(col("live_room_id"),col("item_id"),col("room_id")))
        .drop("item_id","room_id")

      // 将订单日期归为开播日期
      filterOrderDF
        .join(startPtDayDF, Seq("live_room_id"), "left")
        .withColumn("pt_day", coalesce(col("start_pt_day"), col("pt_day")))

    }

  /**
   * 构造全日期达人数据
   * @param anchorsDF
   * @param spark
   * @return
   */
    def getAllDateDF(anchorsDF: DataFrame)(implicit spark: SparkSession): DataFrame = {
      val anchorsWithDate = anchorsDF
        // 生成日期数组
        .withColumn(
          "date_array",
          sequence(
            to_date(lit(minPt), "yyyyMMdd"),
            to_date(lit(maxPt), "yyyyMMdd")
          )
        )
        .withColumn("date", explode(col("date_array")))
        .withColumn("pt_day", date_format(col("date"), "yyyyMMdd"))
        .drop("date_array")
      anchorsWithDate
    }

  /**
   * 关联订单数据计算达人每日订单数
   * @param fullDF
   * @param orderDF
   * @param spark
   * @return
   */
  def joinDF(fullDF: DataFrame, orderDF:DataFrame)(implicit spark: SparkSession): DataFrame = {
    val orderAggDF = orderDF.groupBy("pt_day","live_room_id")
      .agg(sum("is_order_success").alias("order_cnt"))

    val latestAnchorNameDF = fullDF
      .withColumn("rn", row_number().over(Window.partitionBy("anchor_uid").orderBy(col("pt_day").desc)))
      .filter(col("rn") === 1)
      .select("anchor_uid", "anchor_name")
      .withColumnRenamed("anchor_name", "latest_anchor_name")

    fullDF.join(orderAggDF, Seq("pt_day", "live_room_id"), "left")
      .join(latestAnchorNameDF, Seq("anchor_uid"), "left")
      .groupBy("anchor_uid", "latest_anchor_name", "commercial_name", "pt_day")
      .agg(sum("order_cnt").alias("order_cnt"))
      .withColumnRenamed("latest_anchor_name", "anchor_name")
  }


  /**
   * 计算短期流失
   * @param fullDF
   * @param orderAggDF
   * @return
   */
    def getWithLagsDF(anchorOrderDF: DataFrame): DataFrame = {
      val daily_df = anchorOrderDF
        .withColumn("order_cnt", coalesce(col("order_cnt"), lit(0)))
        .withColumn("date", to_date(col("pt_day"), "yyyyMMdd"))
        .drop("pt_day")

      val window7 = Window.partitionBy("anchor_uid").orderBy(col("date"))
        .rowsBetween(-7, -1)

      daily_df.withColumn("last7days", collect_list("order_cnt").over(window7))

        .withColumn("lag1", element_at(col("last7days"), -1))
        .withColumn("lag2", element_at(col("last7days"), -2))
        .withColumn("lag3", element_at(col("last7days"), -3))
        .withColumn("lag4", element_at(col("last7days"), -4))
        .withColumn("lag5", element_at(col("last7days"), -5))
        .withColumn("lag6", element_at(col("last7days"), -6))
        .withColumn("lag7", element_at(col("last7days"), -7))
        .withColumn("is_next_day_churn", when(col("order_cnt") === 0 && col("lag1") > 0, lit(1)).otherwise(lit(0)))
        .withColumn("is_3day_churn", when(col("order_cnt") === 0 && col("lag1") === 0 && col("lag2") === 0 && col("lag3") > 0, lit(1)).otherwise(lit(0)))
        .withColumn("is_7day_churn", when(col("order_cnt") === 0 && col("lag1") === 0 && col("lag2") === 0 && col("lag3") === 0 &&
          col("lag4") === 0 && col("lag5") === 0 && col("lag6") === 0 && col("lag7") > 0, lit(1)).otherwise(lit(0)))

        .withColumn("order_cnt_prev1", col("lag1"))
        .withColumn("order_cnt_prev3", col("lag3"))
        .withColumn("order_cnt_prev7", col("lag7"))
        .withColumn("order_cnt_today", col("order_cnt"))
        .withColumn(
          "order_cnt_day_over_day_change_pct",
          when(
            col("lag1") > 0,
            round(
              (col("order_cnt") - col("lag1")) / col("lag1") * 100, 2 // 涨幅/降幅计算
            )
          ).otherwise(
            when(col("order_cnt") > 0, lit(99999)) // 前一天0，当天>0，默认99999
              .otherwise(lit(0.0)) // 两天都为0，变化0%
          )
        )
    }

  /**
   * 计算自然周期流失
   * @param withLagsDF
   * @return
   */
    def getPeriodDF(withLagsDF: DataFrame): DataFrame = {
      val df_with_periods = withLagsDF
        .withColumn("year", year(col("date")))
        .withColumn("week", weekofyear(col("date")))
        .withColumn("month", month(col("date"))).cache()

      val week_agg = df_with_periods.groupBy("anchor_uid","year", "week")
        .agg(sum("order_cnt").alias("week_order_cnt"))

      val month_agg = df_with_periods.groupBy("anchor_uid", "year", "month")
        .agg(sum("order_cnt").alias("month_order_cnt"))

      val df_with_aggs = df_with_periods
        .join(week_agg, Seq("anchor_uid","year", "week"), "left")
        .join(month_agg, Seq("anchor_uid", "year", "month"), "left")

      val week_avg_df = df_with_periods.groupBy("anchor_uid", "year", "week")
        .agg(sum("order_cnt").alias("sum_orders"))
        .withColumn("week_daily_avg", col("sum_orders") / lit(7))

      val month_avg_df = df_with_periods.groupBy("anchor_uid", "year", "month")
        .agg(sum("order_cnt").alias("sum_orders"), max(dayofmonth(col("date"))).alias("days_in_month"))
        .withColumn("month_daily_avg", col("sum_orders") / col("days_in_month"))

      val df_with_prev = df_with_aggs
        .withColumn("prev_week_date", date_sub(col("date"), 7))
        .withColumn("prev_week", weekofyear(col("prev_week_date")))
        .withColumn("prev_week_year", year(col("prev_week_date")))
        .withColumn("prev_month_date", add_months(col("date"), -1))
        .withColumn("prev_month", month(col("prev_month_date")))
        .withColumn("prev_month_year", year(col("prev_month_date")))

      val prev_week_agg = week_agg
        .withColumnRenamed("week_order_cnt", "prev_week_order_cnt")
        .withColumnRenamed("year", "prev_week_year")
        .withColumnRenamed("week", "prev_week")

      val prev_month_agg = month_agg
        .withColumnRenamed("month_order_cnt", "prev_month_order_cnt")
        .withColumnRenamed("year", "prev_month_year")
        .withColumnRenamed("month", "prev_month")

      val final_df = df_with_prev
        .join(prev_week_agg, Seq("anchor_uid",  "prev_week_year", "prev_week"), "left")
        .join(prev_month_agg, Seq("anchor_uid",  "prev_month_year", "prev_month"), "left")
        .withColumn("is_week_churn", when(col("week_order_cnt") === 0 && col("prev_week_order_cnt") > 0, lit(1)).otherwise(lit(0)))
        .withColumn("is_month_churn", when(col("month_order_cnt") === 0 && col("prev_month_order_cnt") > 0, lit(1)).otherwise(lit(0)))
        .join(
          week_avg_df
            .withColumnRenamed("week_daily_avg", "prev_week_daily_avg")
            .select("anchor_uid",  "year", "week", "prev_week_daily_avg")
            .withColumnRenamed("year", "prev_week_year")
            .withColumnRenamed("week", "prev_week"),
          Seq("anchor_uid",  "prev_week_year", "prev_week"),
          "left"
        )
        .join(
          month_avg_df
            .withColumnRenamed("month_daily_avg", "prev_month_daily_avg")
            .select("anchor_uid",  "year", "month", "prev_month_daily_avg")
            .withColumnRenamed("year", "prev_month_year")
            .withColumnRenamed("month", "prev_month"),
          Seq("anchor_uid",  "prev_month_year", "prev_month"),
          "left"
        )

      // 过滤到 t-1 天
      val result = final_df.filter(date_format(col("date"), "yyyyMMdd") === anchorMaxPt)
        .select(
          to_date(col("date"), "yyyy-MM-dd").alias("st_tm"),
          col("anchor_name"),
          col("anchor_uid"),
          col("commercial_name"),
          col("is_next_day_churn"),
          col("is_3day_churn"),
          col("is_7day_churn"),
          col("is_week_churn"),
          col("is_month_churn"),
          col("order_cnt_prev1"),
          col("order_cnt_prev3"),
          col("order_cnt_prev7"),
          col("prev_week_daily_avg"),
          col("prev_month_daily_avg"),
          col("order_cnt_today"),
          col("order_cnt_day_over_day_change_pct")
        )
        .withColumn("deliver_channel", lit("星图"))
        .withColumn("pt_day",date_format(col("st_tm"), "yyyyMMdd"))
        .withColumn("prev_week_daily_avg",col("prev_week_daily_avg").cast(DecimalType(16, 8)))
        .withColumn("prev_month_daily_avg",col("prev_month_daily_avg").cast(DecimalType(16, 8)))
      result.na.fill(0).na.fill("")
    }
}

// ================== ScopeAnalystsMcnMediaDataAgg.scala ==================
package com.junbo.dw.scope.mcn.xingtu.td

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.media.xingtu.td.{TdTouTiaoStarDemandListService, TdTouTiaoStarDemandOrderListService, TdTouTiaoStarOrderAnalysisReportService}
import com.junbo.dw.service.media.xingtu.tm.TmAnalystsMcnMediaDataService
import com.junbo.dw.service.media.xingtu.to.{ToTouTiaoStarDemandListService, ToTouTiaoStarDemandOrderListService, ToTouTiaoStarOrderAnalysisReportService}
import org.apache.spark.sql.expressions.{Window, WindowSpec}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.{DataFrame, Dataset, Row, SparkSession}

/**
 * 星图MCN媒体数据清洗和汇总，废弃
 */
object ScopeAnalystsMcnMediaDataAgg extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "星图MCN媒体数据清洗和汇总"

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    touTiaoStarETL()

    val tdTouTiaoStarDemandListDF: DataFrame = new TdTouTiaoStarDemandListService().getDF().cache()
    val tdTouTiaoStarDemandOrderListDF: DataFrame = new TdTouTiaoStarDemandOrderListService().getDF().cache()
    val tdTouTiaoStarOrderAnalysisReportDF: DataFrame = new TdTouTiaoStarOrderAnalysisReportService().getDF().cache()
    val result: DataFrame = mergeData(tdTouTiaoStarDemandListDF, tdTouTiaoStarDemandOrderListDF, tdTouTiaoStarOrderAnalysisReportDF)

    val tmAnalystsMcnMediaDataService = new TmAnalystsMcnMediaDataService
    insertDF(result, tmAnalystsMcnMediaDataService)

    tdTouTiaoStarDemandListDF.unpersist()
    tdTouTiaoStarDemandOrderListDF.unpersist()
    tdTouTiaoStarOrderAnalysisReportDF.unpersist()
  }

  /**
   * MCN星图数据清洗
   *
   * @param spark
   */
  def touTiaoStarETL()(implicit spark: SparkSession): Unit = {
    // 星图客户任务列表
    dwdFilterWindowEtl(toService = new ToTouTiaoStarDemandListService,
      tdService = new TdTouTiaoStarDemandListService,
      stTimeField = "demand_create_time",
      filterWindowFields = Seq("ST_TM", "account", "advertiser_id", "demand_create_time", "demand_id")
    )

    //  星图客户任务订单列表
    dwdFilterWindowEtl(toService = new ToTouTiaoStarDemandOrderListService,
      tdService = new TdTouTiaoStarDemandOrderListService,
      stTimeField = "order_create_time",
      filterWindowFields = Seq("ST_TM", "account", "advertiser_id", "order_id", "order_create_time")
    )

    //  星图订单投后分析报表
    dwdFilterWindowEtl(toService = new ToTouTiaoStarOrderAnalysisReportService,
      tdService = new TdTouTiaoStarOrderAnalysisReportService,
      stTimeField = "update_date",
      filterWindowFields = Seq("ST_TM", "account", "advertiser_id", "order_id", "update_date")
    )
  }

  /**
   * MCN星图数据汇总
   *
   * @param spark
   * @return
   */
  def mergeData(tdTouTiaoStarDemandListDF: DataFrame, tdTouTiaoStarDemandOrderListDF: DataFrame, tdTouTiaoStarOrderAnalysisReportDF: DataFrame)(implicit spark: SparkSession): DataFrame = {
    val orderListDF: Dataset[Row] = tdTouTiaoStarDemandOrderListDF
      .filter(filterPtDay)
      .withColumn("CLEAN_ANCHOR_NAME", concat(regexp_extract(col("AUTHOR_NAME"), "([\u4e00-\u9fa5]+)", 0), regexp_extract(col("AUTHOR_NAME"), "([a-zA-Z]+)", 0), regexp_extract(col("AUTHOR_NAME"), "[0-9]+", 0)))

    val demandListDF: DataFrame = tdTouTiaoStarDemandListDF.select("DEMAND_ID", "DEMAND_NAME", "UNIVERSAL_SETTLEMENT_TYPE")
      .withColumn("PID", regexp_extract(col("DEMAND_NAME"), "[0-9]{5}", 0))
      .withColumn("CHANNEL", when(col("PID").equalTo(""), "未知").otherwise(col("PID")))


    val windowSpec: WindowSpec = Window.partitionBy("ADVERTISER_ID", "ORDER_ID").orderBy(col("ST_TM").desc)
    val analysisDataDF: DataFrame = tdTouTiaoStarOrderAnalysisReportDF
      .withColumn("rn", row_number().over(windowSpec))
      .filter(col("rn").equalTo(1))
      .select("ORDER_ID", "PLAY", "CLICK", "COMMENT", "SHARE", "PRICE")

    orderListDF.join(demandListDF, Seq("DEMAND_ID"), "left")
      .join(analysisDataDF, Seq("ORDER_ID"), "left")
      .withColumn("ANDROID_DOWNLOADS", lit(0))
      .withColumn("IOS_DOWNLOADS", lit(0))
      .withColumn("CONVERT_UNIT_AMOUNT", lit(0))
      .withColumn("DURATION_NEW", lit(0))
      .withColumn("JI_SUAN_COST", lit(0))
      .withColumn("pt_day", date_format(col("ORDER_CREATE_TIME"), "yyyyMMdd"))
      .withColumnRenamed("ORDER_CREATE_TIME", "START_TIME")
      .withColumnRenamed("AUTHOR_NAME", "ANCHOR_NAME")
      .withColumnRenamed("AUTHOR_ID", "ANCHOR_UID")
      .withColumnRenamed("DEMAND_ID", "TASK_ID")
      .withColumnRenamed("ITEM_ID", "LIVE_ROOM_ID")
      .withColumnRenamed("PLAY", "TOTAL_VIEW_PEOPLE")
      .withColumnRenamed("CLICK", "COMPONENT_ACTIONS")
      .withColumnRenamed("COMMENT", "COMMENTS_AMOUNT")
      .withColumnRenamed("SHARE", "SHARE_AMOUNT")
      .withColumnRenamed("UNIVERSAL_SETTLEMENT_TYPE", "COP_TYPE")
      .na.fill(0)
  }
}



// ================== AdsJunBoDouYinLittleYellowCarIncomeDi.scala ==================
package com.junbo.dw.scope.mcn.douyin.ads

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.mcn.douyin.service.AdsJunboDouyinLitteYellowCarIncomeDiService
import com.junbo.dw.scope.mcn.kuaishoustar.tm.ScopeMcnFullLinkConversionDi.logger
import com.junbo.dw.scope.mcn.xingtu.dim.ScopeStarInfoWideTable.getImportStarInfo
import com.junbo.dw.scope.mcn.xingtu.tm.ScopeMcnMaterialTable.increaseConsume
import com.junbo.dw.service.fullbusiness.FullBusinessIncomeService
import com.junbo.dw.service.media.kuaishou.star.td.DimMcnStarInfoImportTableDfService
import com.junbo.dw.service.media.kuaishou.star.tm.{TmKuaishouFullLinkDiService, TmKuaishouStartDiService}
import com.junbo.dw.service.salecard.di.{SalecardOrderTopicService, ToChannelInfoService}
import com.junbo.dw.service.salecard.to.{TabChannelInfoService, ToChannelConsumeDetailService}
import com.junbo.dw.service.salecard.{AccountService, RebateService}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.sql.types.DateType
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.slf4j.{Logger, LoggerFactory}

/**
 * 需求文档：https://gz-junbo.feishu.cn/docx/H1yHdI3aioU5Y6xxjdBcObWDnmc
 *
 */
object AdsJunBoDouYinLittleYellowCarIncomeDi extends AppBase {
    override val appName: String = "抖音小黄车-营收报表"

    private val logger: Logger = LoggerFactory.getLogger(this.getClass)


    override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

        logger.info(s"加载订单域1.0日表...")
        val orderDataSource = getOrderData()

        logger.info(s"获取渠道消耗表...")
        val channelConsume: DataFrame = new ToChannelConsumeDetailService().getDF()
        logger.info(s"清洗渠道消耗表...")
        val consume = increaseConsume(channelConsume, paramStartTimeString, paramEndTimeString)
          .withColumnRenamed("consume_time", "ST_TM")
          .select("ST_TM", "PID", "MEDIA_CONSUME")

        logger.info(s"获取返点表...")
        val rebate: DataFrame = new RebateService().getDF().filter(filterPtDay)
          .select("ST_TM", "ACCOUNT_ID", "REBATE", "BOOST_REBATE")

        logger.info(s"获取全业务营收数据...")
        val fullBusinessDF = getFullBusinessData()

        logger.info(s"合并数据...")
        val result = mergeData(orderDataSource, consume, rebate, fullBusinessDF)
        logger.info(s"输出数据...")
        val service = new AdsJunboDouyinLitteYellowCarIncomeDiService()
        insertDF(result, service)
        insertTiDB(result, service)
        service.syncFineData()

    }


    /**
     * 订单数据关联融合收入、返点和退款金额信息
     * @param orderDataSource
     * @param consume
     * @param rebate
     * @param fullBusinessDF
     * @return
     */
    def mergeData(orderDataSource: DataFrame, consume: DataFrame, rebate: DataFrame, fullBusinessDF: DataFrame): DataFrame = {
        orderDataSource
          .join(fullBusinessDF, Seq("ST_TM", "PID"), "left")
          .join(rebate, Seq("ST_TM", "ACCOUNT_ID"), "left")
          .join(consume, Seq("ST_TM", "PID"), "left")
          .withColumn("st_tm", to_date(col("st_tm")))
          .select("st_tm", "account_id", "account", "collaboration_type", "pid", "business_name",
              "data_affiliation_name", "product_name", "fill_cnt", "effective_cnt", "order_cnt", "active_cnt",
              "push_media_cnt", "tag_name", "commercial_name", "star_name", "user_id", "pred_active_cnt", "activate_income",
              "pred_activate_income", "rebate", "boost_rebate", "media_consume", "pt_day")
          .na.fill("").na.fill(0)
    }


    /**
     * 获取订单数据
     * 基于 ds1152_channel_info 表得到投放场景
     *
     * @param spark
     * @return
     */
    def getOrderData()(implicit spark: SparkSession): DataFrame = {
        // 1、读取订单域数据
        val orderDF = new SalecardOrderTopicService().getDF()
          .filter(filterPtDay and col("old_media_name").equalTo("抖音小黄车"))
          .withColumn("PID",
              when(col("OG_PID").isNotNull and col("OG_PID").notEqual(""),
                  col("OG_PID")).otherwise(col("channel")))

        // 2、读取pid对应业务类型
        val channelJoinDF = new ToChannelInfoService().getDF()
          .withColumn("pid", regexp_extract(col("url"), "[&|#|$|\\?]pid=([0-9]+)", 1))
          .select("pid", "delivery_type")
        // udf：合作类型名称的映射关系
        val deliveryTypeMapName = udf((delivery_type: String) => {
            delivery_type match {
                case "1" => "直播"
                case "2" => "短视频"
                case "3" => "短视频投流"
                case "4" => "直播投流"
                case _ => "其他"
            }
        })

        // 3、tab页信息 - 用于关联主pid
        val tabChannelDF = new TabChannelInfoService().getDF()
          .withColumnRenamed("pid", "main_pid")
          .select("main_pid", "tab_pid")

        // 4、处理 标签和商务信息数据
        val (importTagDF, importCommercialDF) = getImportStarInfo()
        val commercialJoinDF = importCommercialDF
          .select("effect_time", "pid", "clean_cop_type", "commercial_name_import")
          .withColumnRenamed("commercial_name_import", "commercial_name")
        val tagJoinDF = importTagDF
          .select("pid", "clean_cop_type", "tag_name_import")
          .withColumnRenamed("tag_name_import", "tag_name")
        // 5、获取 达人名称
        val starNameWin = Window.partitionBy("pid", "clean_cop_type", "business_name")
          .orderBy(col("apply_time").desc, col("effect_time").desc)
        val startNameInfo = new DimMcnStarInfoImportTableDfService().getDF()
          .withColumn("effect_time", date_format(col("apply_time"), "yyyy-MM"))
          .withColumn("clean_cop_type", when(col("cop_type").contains("直播"), lit("直播"))
            when(col("cop_type").contains("短视频"), lit("短视频"))
          )
          .withColumn("rn", row_number().over(starNameWin))
          .filter(col("rn").equalTo(1))
          .select("pid", "clean_cop_type", "star_name")

        // 6、获取达人ID
        val startIDDF = spark.read.table("DS1152_SALE_CARD_JIM_EXT")
          .filter(filterPtDay).select("pt_day", "sys_order_id", "aweme_id")

        // 7、关联补充订单信息，并且计算订单相关的指标信息
        orderDF.as("o")
          .join(channelJoinDF.as("c"), expr("o.pid = c.pid"), "left")
          .selectExpr("o.*", "c.delivery_type")
          .withColumn("collaboration_type", deliveryTypeMapName(col("delivery_type"))) // 补充业务类型
          .as("o")
          .join(tabChannelDF.as("tab"), expr("o.pid = tab.tab_pid"), "left")
          .select("o.*", "tab.main_pid")
          .withColumn("pid",
              when(col("main_pid").isNotNull and col("main_pid").notEqual(""),
                  col("main_pid")).otherwise(col("pid"))) // 获取主pid，没有主pid则取原pid
          // 关联标签、商务信息和达人名称
          .withColumn("EFFECT_TIME", date_format(col("st_tm"), "yyyy-MM"))
          .withColumn("CLEAN_COP_TYPE", when(col("collaboration_type").contains("直播"), lit("直播"))
            .when(col("collaboration_type").contains("短视频"), lit("短视频"))
            .otherwise(lit("其他")))
          .join(commercialJoinDF, Seq("effect_time", "pid", "clean_cop_type"), "left")
          .join(broadcast(tagJoinDF), Seq("pid", "clean_cop_type"), "left")
          .join(broadcast(startNameInfo), Seq("pid", "clean_cop_type"), "left")
          .join(startIDDF, Seq("pt_day", "sys_order_id"), "left")
          .groupBy("st_tm", "old_account_id", "old_account", "collaboration_type", "pid", "product_type_str",
              "old_data_affiliation_name", "product_name_channel", "pt_day", "tag_name", "commercial_name", "star_name", "aweme_id")
          .agg(
              count("sys_order_id").as("fill_cnt"),
              sum("is_effective").as("effective_cnt"),
              sum("is_order_success").as("order_cnt"),
              sum("is_active").as("active_cnt"),
              sum("is_push_media").as("push_media_cnt")
          )
          .select("st_tm", "old_account_id", "old_account", "collaboration_type", "pid", "product_type_str",
              "old_data_affiliation_name", "product_name_channel", "fill_cnt", "effective_cnt", "order_cnt",
              "active_cnt", "push_media_cnt", "tag_name", "commercial_name", "star_name", "aweme_id", "pt_day")
          // 调整字段名称
          .withColumnRenamed("old_account_id", "account_id")
          .withColumnRenamed("old_account", "account")
          .withColumnRenamed("aweme_id", "user_id")
          .withColumnRenamed("product_type_str", "business_name")
          .withColumnRenamed("old_data_affiliation_name", "data_affiliation_name")
          .withColumnRenamed("product_name_channel", "product_name")
    }

    /**
     * 获取全业务营收数据
     * 数据范围：溯源媒体：抖音小黄车
     * @param spark
     * @return
     */
    def getFullBusinessData()(implicit spark: SparkSession): DataFrame = {
        val fullBusinessDF = new FullBusinessIncomeService().getDF().filter(filterPtDay)
          .filter(col("OLD_MEDIA_NAME").equalTo("抖音小黄车"))
          .withColumn("PID",
              when(col("OG_PID").isNotNull and col("OG_PID").notEqual(""),
                  col("OG_PID")).otherwise(col("PID")))
          .groupBy("ST_TM", "PID")
          .agg(
              sum("PRED_ACTIVE_CNT").as("PRED_ACTIVE_CNT"),
              sum("ACTIVATE_INCOME").as("ACTIVATE_INCOME"),
              sum("PRED_ACTIVATE_INCOME").as("PRED_ACTIVATE_INCOME")
          )
          .select("st_tm", "pid", "pred_active_cnt", "activate_income", "pred_activate_income")

        fullBusinessDF
    }

}



