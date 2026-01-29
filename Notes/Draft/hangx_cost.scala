/**
     * 融合媒体消耗等数据
     * @param creativeCostDF
     * @param mcnCostDF
     * @param channelCostDF
     * @param cpaCostDF
     * @return
     */
    def unionCostDF(creativeCostDF: DataFrame, mcnCostDF: DataFrame,
                    channelCostDF: DataFrame, cpaCostDF: DataFrame): DataFrame = {
        // 三大媒体
        val creativeDF = creativeCostDF
          .filter(col("business_name").equalTo("酬金业务"))
          .select("pt_day", "business_name", "account_id", "stat_cost",
              "real_cost", "indemnity", "exposure_cnt", "click_cnt", "convert_cnt")
          .groupBy("pt_day", "business_name", "account_id")
          .agg(
              sum("stat_cost").as("stat_cost"), // 账面总消耗
              sum("real_cost").as("real_cost"), // 实际总消耗
              sum("indemnity").as("indemnity"), // 总赔付
              sum("exposure_cnt").as("exposure_cnt"), // 总曝光
              sum("click_cnt").as("click_cnt"), // 总点击
              sum("convert_cnt").as("convert_cnt") // 总转化
          )

        // 快手聚星
        val mcnDF = mcnCostDF
          .filter(col("business_name").isin("酬金业务"))
          .select("pt_day", "business_name", "account_id", "real_amount",
              "calculate_cost", "consume_amount_diff", "rebate", "boost_rebate")
          .groupBy("pt_day", "business_name", "account_id")
          .agg(
              sum(col("real_amount") + col("calculate_cost")
                + col("consume_amount_diff")).as("stat_cost"), // 账面总消耗
              sum(col("real_amount") / (lit(1) + col("rebate"))
                + col("consume_amount_diff") / (lit(1) + col("boost_rebate"))
                - col("real_amount") * lit(0.8)).as("real_cost") // 实际总消耗
          )

        // 中小渠道
        val channelDF = channelCostDF
          .filter(col("business_name").isin("酬金业务"))
          .select("pt_day", "business_name", "account_id", "stat_cost")
          .groupBy("pt_day", "business_name", "account_id")
          .agg(
              sum(col("stat_cost")).as("stat_cost"), // 账面总消耗
              sum(col("stat_cost")).as("real_cost") // 实际总消耗
          )

        // cpa
        val costDF = cpaCostDF
//          .filter(col("product_type_str").isin("号卡"))
          .select("pt_day", "account_id", "single_cost")
          .groupBy("pt_day", "account_id")
          .agg(
              sum(col("single_cost")).as("single_cost") // 单消耗
          )

        // union所有的消耗信息
        creativeDF.unionByName(mcnDF, true)
          .unionByName(channelDF, true)
          .unionByName(costDF, true)
          .na.fill("").na.fill(0)

    }

    /**
 * 订单信息关联消耗获取营收结果
 * @param orderDF
 * @param mediaCostDF
 * @return
 */
def joinMediaCostData(orderDF: DataFrame, mediaCostDF: DataFrame): DataFrame = {
    /*
    拆分逻辑：
    1、基于account_id汇总总消耗
    2、基于account_id汇总总订单（拆分订单）
    3、关联消耗和订单数据后，总消耗/总订单 = 单条订单的消耗
    */
    mediaCostDF.cache()
    orderDF.cache()
    // 用于计算消耗、曝光等指标
    val mediaCostJoinDF = mediaCostDF
      .select("pt_day", "account_id", "stat_cost", "real_cost", "single_cost",
          "indemnity", "exposure_cnt", "click_cnt", "convert_cnt")

    // 小黄车 - 单独做处理
    // 小黄车的消耗等指标计算
    val specialCost = mediaCostDF
      .filter(col("account_id").isin("1809980406631499", "1806177167890521"))
      .groupBy("pt_day")
      .agg(
          sum("stat_cost").as("stat_cost"), // 账面总消耗
          sum("real_cost").as("real_cost"), // 实际总消耗
          sum("indemnity").as("indemnity"), // 总赔付
          sum("exposure_cnt").as("exposure_cnt"), // 总曝光
          sum("click_cnt").as("click_cnt"), // 总点击
          sum("convert_cnt").as("convert_cnt") // 总转化
      )
    val specialDF = orderDF
      .filter(col("og_media_name").equalTo("小黄车自播")).as("o")
      .join(specialCost.as("sc"), Seq("pt_day"), "left")
      .select("o.*", "sc.stat_cost", "sc.real_cost", "sc.indemnity",
          "sc.exposure_cnt", "sc.click_cnt", "sc.convert_cnt")
      .withColumn("single_cost", lit(0))

    val result = orderDF
      .filter(col("og_media_name").notEqual("小黄车自播"))
      .as("o")
      .join(mediaCostJoinDF.as("m"),
          expr("o.og_account_id = m.account_id and o.pt_day = m.pt_day"),
      "left")
      .select("o.*", "m.stat_cost", "m.real_cost", "m.single_cost", "m.indemnity",
          "m.exposure_cnt", "m.click_cnt", "m.convert_cnt")
      .unionByName(specialDF)
      // 拆分到所有非回捞订单数/cpa另算
      .withColumn("stat_cost",
          when(col("single_cost").equalTo(0), col("stat_cost") / col("order_cnt_no_two_market"))
            .otherwise(col("single_cost") * col("activated_order_cnt")).cast("decimal(16,8)")) // 账面消耗
      .withColumn("real_cost",
          when(col("single_cost").equalTo(0), col("real_cost") / col("order_cnt_no_two_market"))
            .otherwise(col("single_cost") * col("activated_order_cnt")).cast("decimal(16,8)")) // 实际消耗
      .withColumn("indemnity",
          when(col("indemnity").equalTo(0), lit(0))
              .otherwise(col("indemnity") / col("order_cnt_no_two_market"))) // 赔付金额
      .withColumn("exposure_cnt",
          when(col("exposure_cnt").equalTo(0), lit(0))
            .otherwise(col("exposure_cnt") / col("order_cnt_no_two_market"))) // 媒体曝光数
      .withColumn("click_cnt",
          when(col("click_cnt").equalTo(0), lit(0))
            .otherwise(col("click_cnt") / col("order_cnt_no_two_market"))) // 媒体点击数
      .withColumn("convert_cnt",
          when(col("convert_cnt").equalTo(0), lit(0))
            .otherwise(col("convert_cnt") / col("order_cnt_no_two_market"))) // 媒体转化数
      // 收入：预估单价 * 激活订单数
      .withColumn("income",
          when(col("activated_order_cnt").equalTo(0), lit(0))
            .otherwise(col("estimate_price") * col("activated_order_cnt"))) // 收入
      .na.fill("").na.fill(0)

    mediaCostDF.unpersist()
    orderDF.unpersist()
    result
}






日期
业务类型
媒体名称
下单运营商
溯源产品名称
产品名称
溯源产品编码
产品编码
账号ID
PID
运营人员
交付团队
快递人员
收货省份
收货城市
收货区县
线索数
加微数
开口数
下单数
竣工数
安装补贴
话费补贴
收入
账面消耗
实际消耗