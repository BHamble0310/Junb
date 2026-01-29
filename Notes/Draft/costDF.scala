private def getCostReportDF()(implicit spark: SparkSession) = {
    val creativeCostDF = spark.table("TD_MEDIA_CREATIVE_COST_REPORT_DI")
      .filter(filterPtDay)
      .filter(not(col("account_id").isin("1809980406631499","1806177167890521")))
      .filter(col("business_name") === "宽带业务")
      .withColumn("st_tm_from_cost", date_format(col("st_tm"), "yyyy-MM-dd"))
      .withColumn("pid", col("final_channel"))
      .withColumn("ad_advertiser_id", col("account_id"))
      .withColumn("media_name_from_cost",col("media_name"))
      .groupBy("st_tm_from_cost", "ad_advertiser_id", "pid", "media_name_from_cost", "pt_day","product_name")
      .agg(
        sum(col("stat_cost")).as("consumption"), // 消耗
        sum(col("real_cost")).as("actual_consumption"), // 实际消耗
      )
      .select("st_tm_from_cost", "ad_advertiser_id", "pid", "media_name_from_cost", "pt_day","product_name",
        "consumption", "actual_consumption")

    val mcnCostDF = spark.table("ads_mcn_full_link_conversion_di")
      .filter(filterPtDay)
      .filter(col("business_name") === "宽带业务")
      .withColumn("st_tm_from_cost", date_format(col("st_tm"), "yyyy-MM-dd"))
      .withColumn("ad_advertiser_id", col("account_id"))
      .withColumn("media_name_from_cost",lit("快手聚星"))
      .withColumn("single_status_cost", col("real_amount") + col("calculate_cost") + col("consume_amount_diff"))
      .withColumn("single_real_cost", col("real_amount")/(1 + col("rebate")) + col("consume_amount_diff")/(1 + col("boost_rebate")-col("real_amount")*0.8))
      .groupBy("st_tm_from_cost", "ad_advertiser_id", "pid", "media_name_from_cost", "pt_day","product_name")
      .agg(
        sum(col("single_status_cost")).as("consumption"), // 消耗
        sum(col("single_real_cost")).as("actual_consumption"), // 实际消耗
      )
      .select("st_tm_from_cost", "ad_advertiser_id", "pid", "media_name_from_cost", "pt_day","product_name",
        "consumption", "actual_consumption")
    
    val channelCostDF = spark.table("td_channel_consume_details_di")
      .filter(filterPtDay)
      .filter(col("business_name") === "宽带业务")
      .withColumn("st_tm_from_cost", date_format(col("st_tm"), "yyyy-MM-dd"))
      .withColumn("pid", col("channel"))
      .withColumn("ad_advertiser_id", col("account_id"))
      .withColumn("media_name_from_cost",col("media_name"))
      .withColumn("product_name",lit(""))
      .groupBy("st_tm_from_cost", "ad_advertiser_id", "pid", "media_name_from_cost", "pt_day","product_name")
      .agg(
        sum(col("stat_cost")).as("consumption"), // 消耗
        sum(col("stat_cost")).as("actual_consumption"), // 实际消耗
      )
      .select("st_tm_from_cost", "ad_advertiser_id", "pid", "media_name_from_cost", "pt_day","product_name",
        "consumption", "actual_consumption")

    // cpa结算
    val cpaCostDF = spark.table("dwd_cpa_single_cost_di")
      .filter(filterPtDay)
      .filter(col("product_type_str") === "宽带业务")
      .withColumn("st_tm_from_cost", date_format(col("st_tm"), "yyyy-MM-dd"))
      .withColumn("ad_advertiser_id", col("account_id"))
      .withColumn("media_name_from_cost",col("media_name"))
      .withColumn("pid", lit(""))
      .withColumn("product_name",lit(""))
      .groupBy("st_tm_from_cost", "ad_advertiser_id", "pid", "media_name_from_cost", "pt_day","product_name")
      .agg(
        sum(col("single_cost")).as("consumption"), // 消耗
        sum(col("single_cost")).as("actual_consumption"), // 实际消耗
      )
      .select("st_tm_from_cost", "ad_advertiser_id", "pid", "media_name_from_cost", "pt_day","product_name",
        "consumption", "actual_consumption")
    
    val combinedDF = creativeCostDF
    .unionByName(mcnCostDF)
    .unionByName(channelCostDF)  // 原始的 channelCostDF
    .unionByName(cpaChannelCostDF)
    

    // 小黄车
    val specialCostDF = spark.table("TD_MEDIA_CREATIVE_COST_REPORT_DI")
        .filter(filterPtDay)
        .filter(col("account_id").isin("1809980406631499","1806177167890521"))
        .filter(col("business_name") === "宽带业务")
        .withColumn("st_tm_from_cost", date_format(col("st_tm"), "yyyy-MM-dd"))
        .withColumn("pid", col("final_channel"))
        .withColumn("ad_advertiser_id", col("account_id"))
        .withColumn("media_name_from_cost",col("media_name"))
        .groupBy("st_tm_from_cost", "ad_advertiser_id", "pid", "media_name_from_cost", "pt_day","product_name")
        .agg(
            sum(col("stat_cost")).as("consumption"), // 消耗
            sum(col("real_cost")).as("actual_consumption"), // 实际消耗
        )
        .select("st_tm_from_cost", "pid", "media_name_from_cost", "pt_day","product_name",
            "consumption", "actual_consumption")
    

    
  }