package com.junbo.dw.scope.salecard.di.salecard.salecard_offline.ads

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.scope.salecard.service.AdsBiBroadbandPrivateMessageChannelClueDiService
import com.junbo.dw.service.media.CostCreativeService
import com.junbo.dw.service.media.kuaishou.star.tm.AdsMcnFullLinkConversionDiService
import com.junbo.dw.service.salecard.di.ChannelConsumeService
import com.junbo.dw.service.salecard.dws.DwsPrivateMessageChannelDiService
import com.junbo.dw.service.salecard.td.TdCpaSingleCostService
import org.apache.spark.sql._
import org.apache.spark.sql.functions._


object AdsBiBroadbandPrivateMessageChannelClueDi extends AppBase {

    override val appName: String = "私域线索营收表"

    override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
      // 启用AQE和其他优化
      spark.conf.set("spark.sql.adaptive.enabled", "true")
      spark.conf.set("spark.sql.adaptive.coalescePartitions.enabled", "true")

      val result = getResult().na.fill("").na.fill(0)
      //    测试
//      result
//        .repartition(20).select(spark.read.table("ads_bi_broadband_private_message_channel_clue_di_beta").schema.fieldNames.map(col): _*)
//        .write.mode(SaveMode.Overwrite).insertInto("ads_bi_broadband_private_message_channel_clue_di_beta")

      val service = new AdsBiBroadbandPrivateMessageChannelClueDiService()
      // 正式
      result.cache()
      insertDF(result, service)
      insertTiDB(result, service)

      service.syncFineData()
    }

    /**
     * 获取线索订单宽表
     *
     * @param spark
     * @return
     */
    def getPmcAggDF()(implicit spark: SparkSession): DataFrame = {
      // 测试
//      spark.read.table("dws_private_message_channel_di_beta")
      new DwsPrivateMessageChannelDiService().getDF()
        .filter(filterPtDay)
        .select("id", "create_time", "business_type", "clue_channel_source",
          "follow_user_chinese_name", "ad_advertiser_id",
          "operator_name", "pt_day", "pid", "is_add_v_req", "add_v_status", "open_talk_status",
          "is_add_v_pass", "is_open_talk", "is_order", "sys_order_id",
          "is_book", "is_finish", "commission", "return_money_install",
          "return_money_charge",
          "og_product_name", "og_product_code",
          "clue_source","is_following",
          "province","city","unordered_reason","vendor_user_name"
        )
        .withColumn("st_tm_from_pmc", date_format(col("create_time"), "yyyy-MM-dd"))
        .withColumn("operate_user_name", col("follow_user_chinese_name"))
        .withColumnRenamed("province","clue_province")
        .withColumnRenamed("city","clue_city")
        .groupBy("st_tm_from_pmc", "business_type", "clue_channel_source", "operate_user_name",
          "ad_advertiser_id", "operator_name",
          "og_product_name", "og_product_code",
          "clue_source","clue_province","clue_city","unordered_reason","vendor_user_name"
          "pt_day", "pid")
        .agg(
          // 修改口径
          countDistinct("id").as("clue_cnt"),// 线索数
          countDistinct(when(col("is_add_v_pass") === 1, col("id"))).as("add_v_cnt"), // 加微数
          countDistinct(when(col("is_open_talk") === 1, col("id"))).as("open_talk_cnt"), // 开口数
          sum(col("is_order")).as("order_cnt"), // 下单数
          sum(col("is_finish")).as("completed_cnt"), //  竣工数
          sum(col("is_following")).as("following_cnt"), // 跟进中数
          sum(when(col("is_finish") === 1, col("return_money_install"))).as("install_subsidy_total"), // 下单产品安装补贴
          sum(when(col("is_finish") === 1, col("return_money_charge"))).as("charge_subsidy_total"), // 下单产品话费补贴
          sum(when(col("is_finish") === 1, col("commission"))).as("income"), // 收入
          sum(when(col("is_following") === 1, col("commission"))).as("following_income"), // 跟进中收入
          sum(when(col("is_following") === 1, col("return_money_install"))).as("following_install_subsidy_total"), // 跟进中安装补贴
          sum(when(col("is_following") === 1, col("return_money_charge"))).as("following_charge_subsidy_total"), // 跟进中话费补贴
        )
    }

    /**
     * 获取媒体表过滤后统计数据
     *
     * @param spark
     * @return
     */
    private def getCostReportDF(totalCluesByChannel: DataFrame)(implicit spark: SparkSession) = {

      totalCluesByChannel.cache()

      val creativeCostDF = new CostCreativeService().getDF
        .filter(filterPtDay)
        .filter(col("business_name") === "宽带业务")
        .withColumn("st_tm_from_cost", date_format(col("st_tm"), "yyyy-MM-dd"))
        .withColumn("pid", col("final_channel"))
        .withColumn("ad_advertiser_id", col("account_id"))
        .na.fill(0)
        .groupBy("st_tm_from_cost", "ad_advertiser_id", "pid", "pt_day")
        .agg(
          sum(col("stat_cost")).as("consumption"), // 消耗
          sum(col("real_cost")).as("actual_consumption"), // 实际消耗
          sum(col("indemnity")).as("indemnity"), // 赔付金额
          sum(col("exposure_cnt")).as("exposure_cnt"), // 媒体曝光
          sum(col("click_cnt")).as("click_cnt"), // 媒体点击
          sum(col("convert_cnt")).as("convert_cnt"), // 媒体转化

        )
        .select("st_tm_from_cost", "ad_advertiser_id", "pid", "pt_day",
          "consumption", "actual_consumption","indemnity","exposure_cnt","click_cnt","convert_cnt")

      val mcnCostDF = new AdsMcnFullLinkConversionDiService().getDF()
        .filter(filterPtDay)
        .filter(col("business_name") === "宽带业务")
        .withColumn("st_tm_from_cost", date_format(col("st_tm"), "yyyy-MM-dd"))
        .withColumn("ad_advertiser_id", col("account_id"))
        .withColumn("single_status_cost", col("real_amount") + col("calculate_cost") + col("consume_amount_diff"))
        .withColumn("single_real_cost",
          (col("real_amount") / (lit(1) + col("rebate"))) + (col("consume_amount_diff") / (lit(1) + col("boost_rebate") - (col("real_amount") * 0.8))))
        .groupBy("st_tm_from_cost", "ad_advertiser_id", "pid", "pt_day")
        .agg(
          sum(col("single_status_cost")).as("consumption"), // 消耗
          sum(col("single_real_cost")).as("actual_consumption"), // 实际消耗
        )
        .withColumn("indemnity", lit(0))
        .withColumn("exposure_cnt", lit(0))
        .withColumn("click_cnt", lit(0))
        .withColumn("convert_cnt", lit(0))
        .select("st_tm_from_cost", "ad_advertiser_id", "pid", "pt_day",
          "consumption", "actual_consumption","indemnity","exposure_cnt","click_cnt","convert_cnt")

      val channelCostDF = new ChannelConsumeService().getDF
        .filter(filterPtDay)
        .filter(col("business_name") === "宽带业务")
        .withColumn("st_tm_from_cost", date_format(col("st_tm"), "yyyy-MM-dd"))
        .withColumn("pid", col("channel"))
        .withColumn("ad_advertiser_id", col("account_id"))
        .withColumn("product_name", lit(""))
        .groupBy("st_tm_from_cost", "ad_advertiser_id", "pid", "pt_day")
        .agg(
          sum(col("stat_cost")).as("consumption"), // 消耗
          sum(col("stat_cost")).as("actual_consumption"), // 实际消耗
        )
        .withColumn("indemnity", lit(0))
        .withColumn("exposure_cnt", lit(0))
        .withColumn("click_cnt", lit(0))
        .withColumn("convert_cnt", lit(0))
        .select("st_tm_from_cost", "ad_advertiser_id", "pid", "pt_day",
          "consumption", "actual_consumption","indemnity","exposure_cnt","click_cnt","convert_cnt")

      // 先是汇总全部数据
      val costUnionDF = creativeCostDF
        .unionByName(mcnCostDF)
        .unionByName(channelCostDF)
        .withColumn("pid_from_cost", col("pid"))

      // 关联的上的部分
      val JoinedCost = costUnionDF
        .join(totalCluesByChannel, Seq("ad_advertiser_id", "pt_day"), "inner")
        .groupBy("ad_advertiser_id", "pt_day")
        .agg(
          sum(col("consumption")).as("consumption"), // 消耗
          sum(col("actual_consumption")).as("actual_consumption"), // 实际消耗
          sum(col("indemnity")).as("indemnity"), // 赔付金额
          sum(col("exposure_cnt")).as("exposure_cnt"), // 媒体曝光
          sum(col("click_cnt")).as("click_cnt"), // 媒体点击
          sum(col("convert_cnt")).as("convert_cnt"), // 媒体转化
        )

      // 关联不上的部分
      val unJoinCost = costUnionDF
        .join(totalCluesByChannel.drop("total_clues"), Seq("ad_advertiser_id", "pt_day"), "left_anti")
        .select("st_tm_from_cost", "ad_advertiser_id", "pid_from_cost", "pt_day",
          "consumption", "actual_consumption","indemnity","exposure_cnt","click_cnt","convert_cnt")

      val costResult = unJoinCost
        .unionByName(JoinedCost, true)
        .na.fill("").na.fill(0)

      totalCluesByChannel.unpersist()

      costResult
    }



    /**
     * 关联所有表 获取结果数据
     * @param spark
     * @return
     */
    def getResult()(implicit spark: SparkSession) = {
      // 线索信息
      val pmcAggDF = getPmcAggDF()
      pmcAggDF.cache()
      // 计算每个广告渠道的总线索数（用于分摊消耗）
      val totalCluesByChannel = pmcAggDF
        .groupBy("pt_day", "ad_advertiser_id")
        .agg(sum("clue_cnt").as("total_clues"))
        .select("pt_day", "ad_advertiser_id", "total_clues")
      // 消耗信息 全关联
      val costReportDF = getCostReportDF(totalCluesByChannel)

      // cpa结算是用于左关联
      val cpaCostDF = new TdCpaSingleCostService().getDF
        .filter(col("product_type_str") === "宽带业务")
        .withColumn("pt_day", date_format(col("st_tm"), "yyyyMMdd"))
        .filter(filterPtDay)
        .select("pt_day", "account_id", "single_cost")
        .groupBy("pt_day", "account_id")
        .agg(
          sum(col("single_cost")).as("single_cost") // 单消耗
        )
      // 线索信息挂上总线索数 以及 cpa 单消耗数
      val messageDF = pmcAggDF.as("p")
        .join(totalCluesByChannel.as("t"), Seq("pt_day", "ad_advertiser_id"), "left")
        .select("p.*", "t.total_clues")
        .as("p")
        .join(cpaCostDF.as("c"),
          expr("p.pt_day = c.pt_day and p.ad_advertiser_id = c.account_id"), "left")
        .select("p.*", "c.single_cost")
        .withColumn("cost_from_cpa", col("single_cost") * col("completed_cnt")) // cpa计算的消耗

      // 正常结果
      val normalResult = messageDF
        //          .filter(col("og_media_name").notEqual("小黄车自播"))
        .join(costReportDF, Seq("pt_day", "ad_advertiser_id"), "full")
        .withColumn("st_tm", coalesce(col("st_tm_from_pmc"), col("st_tm_from_cost")))
        .withColumn("pid", coalesce(col("pid"), col("pid_from_cost")))
        .withColumn("consumption",
          when(col("cost_from_cpa").isNotNull, col("cost_from_cpa"))
            .when(col("total_clues").gt(0), col("consumption") / col("total_clues"))
            .otherwise(col("consumption")))
        .withColumn("actual_consumption",
          when(col("cost_from_cpa").isNotNull, col("cost_from_cpa"))
            .when(col("total_clues").gt(0), col("actual_consumption") / col("total_clues"))
            .otherwise(col("actual_consumption")))
        .withColumn("indemnity_amt",col("indemnity") / col("total_clues"))
        .withColumn("media_exposure_cnt",col("exposure_cnt") / col("total_clues"))
        .withColumn("media_click_cnt",col("click_cnt") / col("total_clues"))
        .withColumn("media_convert_cnt",col("convert_cnt") / col("total_clues"))


      normalResult
        .withColumnRenamed("clue_channel_source","media_name")
        .withColumnRenamed("ad_advertiser_id","account_id")
        .withColumnRenamed("consumption","stat_cost")
        .withColumnRenamed("actual_consumption","real_cost")
    }
    


}
