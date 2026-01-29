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

    println("=======================  清洗达人商务关系表（拉链表方案）=======================")
    val mcnData: DataFrame = spark.read.table("to_ecology_uf_mcndrswgx")

    val mcnResult: DataFrame = handleMcnData(mcnData)
    // 拉链表数据量小（约1万条），可以安全缓存
    mcnResult.cache()

    val mcnDrswgxEffectTimeService = new TdMcnDrswgxEffectTimeService()
//    insertDF(mcnResult, mcnDrswgxEffectTimeService)
    val tableName1 = "DIM_MCN_ANCHOR_COMMERCIAL_ZIP"
    mcnResult.select(spark.read.table(tableName1).schema.fieldNames.map(col): _*)
      .write.mode(SaveMode.Overwrite).insertInto(tableName1)

    println("=======================  处理订单汇总 =======================")
    // 旧达人关系 - 拉链表（无需窗口函数去重，数据量已经很小）
    val mcnCommercial: DataFrame = mcnResult
      .select("EFFECT_START_TIME", "EFFECT_END_TIME", "MAIN_CHANNEL",
              "COP_TYPE", "ANCHOR_NAME", "COMMERCIAL_NAME", "ANCHOR_UID")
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
//    insertDF(result,mcnOrderService)
//    insertTiDB(result,mcnOrderService)
//    mcnOrderService.syncFineData()

    //测试
    val tableName = "tm_mcn_order_test_use_zip"
    result.select(spark.read.table(tableName).schema.fieldNames.map(col): _*)
    .write.mode(SaveMode.Overwrite).insertInto(tableName)


    // 清除缓存资源
    mcnResult.unpersist()
//    mcnOrderService.getDF().filter(col("pt_day").geq("20250301"))
//      .groupBy("pt_day")
//      .agg(count("pt_day").as("cnt"))
//      .orderBy(desc("pt_day"))
//      .show(100)

  }

  // 处理MCN数据 - 拉链表方案（不展开日期）
  def handleMcnData(mcnData:DataFrame):DataFrame={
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

      // ============ 拉链表处理（不展开日期，保留日期区间）============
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

      // ============ 拉链表关联（使用日期范围匹配）============
      // 只使用主PID关联商务信息（旧表 - 拉链表）
      .join(mcnCommercial.withColumnRenamed("MAIN_CHANNEL", "MAIN_CHANNEL_FROM_DIM"),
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
