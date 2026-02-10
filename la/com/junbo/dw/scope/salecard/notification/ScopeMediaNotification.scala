package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._
import org.apache.spark.storage.StorageLevel
import org.slf4j.{Logger, LoggerFactory}
import org.apache.spark.sql.expressions.Window

object ScopeMediaNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-爬虫统计数据对比告警"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    val day: String = getDateNow()

    val time = DateTimeUtil.getDateString(day, -10).replace("-", "")
    val startTime = DateTimeUtil.getDateString(day, -7).replace("-", "")
    val endTime = DateTimeUtil.getDateString(day, -1).replace("-", "")
    val SaleStarTime = DateTimeUtil.getDateString(day, -3).replace("-", "")

//    val result = spark.sql(
//      """
//        |--媒体后台、爬虫数据、媒体域宽表三方数据核对全业务
//        |select * from(
//        |select SUBSTR(t2.pt_day, 1, 4) || '-' || SUBSTR(t2.pt_day, 5, 2) || '-' || SUBSTR(t2.pt_day, 7, 2) as ST_TM,
//        |BUSINESS_NAME,
//        |t4.MEDIA_NAME,
//        |t2.ACCOUNT_ID,
//        |t2.Apcac_cost as MEDIA_COST,
//        |round(ifnull(zt_cost,0),2) as REPORT_COST,
//        |round(t2.Apcac_cost-COALESCE(t3.zt_cost,0)) as REPORT_COST_DIFF,
//        |round(t2.Apcac_cost - ifnull(Apcad_cost,0),2) AS AD_COST_DIFF,
//        |Apcad_cost as AD_COST,
//        |t2.Apcac_cost as ADVERTISER_COST
//        |from
//        |(
//        |select pt_day,account_id,sum(pcac_cost) as Apcac_cost,sum(pcad_cost) as Apcad_cost from(
//        |select pt_day,advertiser_id as account_id,advertiser_cost as pcac_cost,creative_cost as pcad_cost,row_number() over(partition by advertiser_id,pt_day order by spider_time desc) as rn from beacon_api_toutiao_cost_contrast
//        |where pt_day = date_format(date_add(now(),-1),"yyyyMMdd"))
//        |where rn=1
//        |group by pt_day,account_id
//        |union
//        |select pt_day,account_id,sum(pcac_cost) as Apcac_cost,sum(pcad_cost) as Apcad_cost from(
//        |select pt_day,account_id,advertiser_cost/100 as pcac_cost,ad_cost/100 as pcad_cost,row_number() over(partition by account_id,pt_day order by spider_time desc) as rn from beacon_api_guangdiantong_cost_contrast
//        |where pt_day = date_format(date_add(now(),-1),"yyyyMMdd"))
//        |where rn=1
//        |group by pt_day,account_id
//        |union
//        |select pt_day,account_id,sum(pcac_cost) as Apcac_cost,sum(pcad_cost) as Apcad_cost from(
//        |select pt_day,advertiser_id as account_id,advertiser_cost as pcac_cost,creative_cost as pcad_cost,row_number() over(partition by advertiser_id,pt_day order by spider_time desc) as rn
//        |from beacon_api_kuaishou_cost_contrast
//        |where pt_day = date_format(date_add(now(),-1),"yyyyMMdd"))
//        |where rn=1
//        |group by pt_day,account_id
//        |union
//        |select pt_day,account_id,sum(pcac_cost) as Apcac_cost,sum(pcad_cost) as Apcad_cost from(
//        |select pt_day,advertiser_id as account_id,advertiser_cost/1000 as pcac_cost,creative_cost/1000 as pcad_cost,row_number() over(partition by advertiser_id,pt_day order by spider_time desc) as rn
//        |from beacon_web_kuaishou_cost_contrast
//        |where pt_day = date_format(date_add(now(),-1),"yyyyMMdd")
//        |)
//        |where rn = 1
//        |group by pt_day,account_id
//        |)t2
//        |left join
//        |(select pt_day,account_id,sum(STAT_COST) as zt_cost from TD_MEDIA_CREATIVE_COST_REPORT_DI where pt_day = date_format(date_add(now(),-1),"yyyyMMdd") group by pt_day,account_id)t3
//        |on t2.pt_day=t3.pt_day and t2.account_id=t3.account_id
//        |left join (select *,case when MEDIA_NAME='快手' and account_name not in('北京骏辉网络科技有限公司',
//        |'广州骏伯网络科技有限公司') then 0 else 1 end as logo from TM_PUB_MEDIA_ACCOUNT_NF) t4
//        |on t2.account_id=t4.account_id
//        |where t4.ACCOUNT_OPERATE_TYPE not like '%代运营%' and t4.BUSINESS_NAME <>'媒介二代' and t4.logo = 1
//        |)
//        |where ADVERTISER_COST > 0 and REPORT_COST_DIFF > 0 and abs(REPORT_COST_DIFF)>5
//        |order by MEDIA_NAME,ST_TM desc
//    """.stripMargin)

    spark.sql("refresh table TD_MEDIA_CREATIVE_COST_REPORT_DI")
    spark.sql("refresh table beacon_web_toutiao_fz_adv_report")
    spark.sql("refresh table beacon_web_guangdiantong_account_report")
    spark.sql("refresh table beacon_web_kuaishou_agent_account_report")
    spark.sql("refresh table beacon_api_toutiao_cost_contrast")
    spark.sql("refresh table beacon_api_guangdiantong_cost_contrast")
    spark.sql("refresh table beacon_api_kuaishou_cost_contrast")
    spark.sql("refresh table beacon_web_kuaishou_cost_contrast")
    spark.sql("refresh table TM_PUB_MEDIA_ACCOUNT_NF")
     // 媒体后台、爬虫数据、媒体域宽表三方数据核对全业务
    //改用帐号维度进行核对告警消耗数据
    val filterPtDay = col("pt_day").between(SaleStarTime,endTime)
    val winGdtAccount = Window.partitionBy("pt_day", "account_id").orderBy(desc("spider_time"))
    val winTtAccount = Window.partitionBy("pt_day", "advertiser_id").orderBy(desc("spider_time"))
    val winKsApiAccount = Window.partitionBy("pt_day", "advertiser_id").orderBy(desc("spider_time"))
    val winKsWebAccount = Window.partitionBy("pt_day", "advertiser_id").orderBy(desc("spider_time"))

    //广点通媒体对比报表
    val gdtAccount = spark.read.table("beacon_api_guangdiantong_cost_contrast")
      .filter(filterPtDay)
      .withColumn("rn", row_number().over(winGdtAccount))
      .filter(col("rn").equalTo(1))
      .withColumn("account_cost",col("advertiser_cost")/100)
      .withColumn("creative_cost",col("ad_cost")/100)
      .groupBy("pt_day","account_id")
      .agg(sum("account_cost").as("account_cost"),sum("creative_cost").as("creative_cost"))

    //头条媒体对比报表
    val TtAccount = spark.read.table("beacon_api_toutiao_cost_contrast")
      .filter(filterPtDay)
      .withColumn("rn", row_number().over(winTtAccount))
      .filter(col("rn").equalTo(1))
      .withColumnRenamed("advertiser_id","account_id")
      .groupBy("pt_day","account_id")
      .agg(sum("advertiser_cost").as("account_cost"),sum("creative_cost").as("creative_cost"))


    //快手api媒体对比报表
    val KsApiAccount = spark.read.table("beacon_api_kuaishou_cost_contrast")
      .filter(filterPtDay)
      .withColumn("rn", row_number().over(winKsApiAccount))
      .filter(col("rn").equalTo(1))
      .withColumnRenamed("advertiser_id","account_id")
      .groupBy("pt_day","account_id")
      .agg(sum("advertiser_cost").as("account_cost"),sum("creative_cost").as("creative_cost"))


    //快手Web媒体对比报表
    val KsWebAccount = spark.read.table("beacon_web_kuaishou_cost_contrast")
      .filter(filterPtDay)
      .withColumn("rn", row_number().over(winKsWebAccount))
      .filter(col("rn").equalTo(1))
      .withColumnRenamed("advertiser_id","account_id")
      .withColumn("account_cost",col("advertiser_cost")/1000)
      .withColumn("creative_cost",col("creative_cost")/1000)
      .groupBy("pt_day","account_id")
      .agg(sum("account_cost").as("account_cost"),sum("creative_cost").as("creative_cost"))

    //媒体域宽表
    val MediaCost = spark.read.table("TD_MEDIA_CREATIVE_COST_REPORT_DI")
      .filter(filterPtDay)
      .groupBy("pt_day","account_id")
      .agg(sum("stat_cost").as("me_cost"))

    //媒体帐号报表
    val MediaAccount = spark.read.table("TM_PUB_MEDIA_ACCOUNT_NF")
      .withColumn("logo",when(col("MEDIA_NAME").equalTo("快手")
        and !col("account_name").isin("北京骏辉网络科技有限公司","广州骏伯网络科技有限公司"),0).otherwise(1))
      .filter(col("logo").equalTo(1))

    //全关联各媒体对比报表
    val allAccountCost =gdtAccount.unionByName(TtAccount).unionByName(KsApiAccount).unionByName(KsWebAccount)
    //以媒体报表为主表进行左关联媒体域宽表及帐号表
    val result = allAccountCost.join(MediaCost,Seq("pt_day","account_id"),"left")
        .join(MediaAccount,Seq("account_id"),"left")
        .filter(filterPtDay)
//        .filter(!col("ACCOUNT_OPERATE_TYPE").contains("代运营") and !col("BUSINESS_NAME").equalTo("媒介二代"))
        .withColumn("ST_TM",concat(substring(col("pt_day"),1,4),lit("-"),substring(col("pt_day"),5,2),lit("-"),substring(col("pt_day"),7,2)))
        .withColumn("MEDIA_COST",col("account_cost"))//媒体帐号消耗
        .withColumn("REPORT_COST", round(coalesce(col("me_cost"), lit(0)), 2))//媒体域宽表消耗
        .withColumn("AD_COST", round(coalesce(col("creative_cost"), lit(0)), 2))//创意消耗
        .withColumn("REPORT_COST_DIFF",(col("MEDIA_COST")-col("REPORT_COST")).cast("decimal(10,2)"))//帐号消耗与媒体域宽表消耗差异
        .withColumn("AD_COST_DIFF",(col("MEDIA_COST")-col("AD_COST")).cast("decimal(10,2)"))//帐号消耗与创意消耗差异
        .withColumnRenamed("account_cost","ADVERTISER_COST")
        .filter(col("ADVERTISER_COST").gt(0) and col("REPORT_COST_DIFF").gt(0) and col("MEDIA_NAME").notEqual("视频号"))
        .filter((abs(col("REPORT_COST_DIFF")).gt(50) and col("MEDIA_NAME").equalTo("今日头条"))
                 or ((abs(col("REPORT_COST_DIFF")).gt(10)) and col("MEDIA_NAME").equalTo("广点通"))
                 or ((abs(col("REPORT_COST_DIFF")).gt(10)) and col("MEDIA_NAME").equalTo("快手"))
        )
      .filter(!col("BUSINESS_NAME").equalTo("拉新业务"))
        .select("ST_TM","BUSINESS_NAME","MEDIA_NAME","ACCOUNT_ID","MEDIA_COST","REPORT_COST","REPORT_COST_DIFF","AD_COST_DIFF","ADVERTISER_COST","AD_COST")
        .orderBy(col("MEDIA_NAME").desc,col("ST_TM").desc)

    //投放平台告警接口(不用改)
    val url = "https://cms-admin.jetmobo.com/api/monitor/senMonitorData"
    //val url = "http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData"
    //hdfs告警文件所在目录
    val hdfs = "/user/shuyw/spiderAlarm/"
    //本地临时文件目录
    val localTmpPath = s"/tmp/syw-test/csv"
    result.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/spiderAlarm/")
    //其他文本参数
    val textBodyMap = Map("monitorId" -> "202211242000001")
    //执行告警
    cmsNotification(url, hdfs, localTmpPath, textBodyMap)

    val resultAdTmp = spark.read.table("TD_MEDIA_CREATIVE_COST_REPORT_DI")
      .filter(col("pt_day").between(time, endTime))
      .filter(col("BUSINESS_NAME").isin("酬金业务", "靓号业务", "流量包", "卡券业务")
        and col("STAT_COST").gt(0.5)
        and (col("ACCOUNT_OPERATE_TYPE").contains("自运营") or col("ACCOUNT_OPERATE_TYPE").contains("代运营"))
        and col("CONVERT_CNT").gt(0)
      )
      .filter(col("SHORT_ID").isNull or col("SHORT_ID").equalTo(""))
      .filter(col("url").isNull or col("url").equalTo("") or col("url").equalTo("pid="))

      .filter(
        (col("MEDIA_NAME").isin("今日头条", "广点通") and col("DATA_AFFILIATION_NAME").notEqual("直播代播"))
          or (col("MEDIA_NAME").equalTo("星图投流") and col("DATA_AFFILIATION_NAME").equalTo("直播代播")))
      .withColumn("ST_TM", date_format(col("ST_TM"), "yyyy-MM-dd"))
      .filter(!col("AD_CREATE_TIME").between("2024-06-28 00:00:00","2024-07-01 00:00:00")
              and col("OPTIMIZER").notEqual("何益冬")) //排除优化师-何益冬，由于未进行排期爬数，排除0628至0701期间云天创建的计划数，由于取不到落地页信息
      .groupBy("ST_TM", "ACCOUNT", "ACCOUNT_ID", "AD_ID", "URL", "MEDIA_NAME", "BUSINESS_NAME", "OPTIMIZER")
      .agg(
        sum("STAT_COST").as("STAT_COST")
      )

    val resultAd = resultAdTmp
      .groupBy("ST_TM")
      .agg(count("ACCOUNT_ID").as("AD_CNT"))
      // 筛选广告计划数大于2的记录 (原逻辑错误: 实际需要大于2的记录)
      .filter(col("AD_CNT") > 2)

    resultAd.persist(StorageLevel.MEMORY_AND_DISK)  // 先持久化避免重复计算
    //.show(10,false)

    if (resultAd.count() > 0) {

      //hdfs告警文件所在目录
      val Adhdfs = "/user/shuyw/spiderAdAlarm/"
      resultAd
        .orderBy(col("ST_TM").desc)
        .repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/spiderAdAlarm/")
      //其他文本参数
      val AdtextBodyMap = Map("monitorId" -> "202301071015001")
      //执行告警
      cmsNotification(url, Adhdfs, localTmpPath, AdtextBodyMap)
    }
    resultAd.unpersist()

//    val resultAccCnt = spark.sql(
//      """
//        |select pt_day,media_name,COUNT(distinct(account)) as account_cnt,COUNT(distinct(account_id)) as account_id_cnt
//        |from TD_MEDIA_CREATIVE_COST_REPORT_DI
//        |where pt_day between date_format(date_add(now(),-7),"yyyyMMdd") and date_format(date_add(now(),-1),"yyyyMMdd")
//        |and STAT_COST > 0
//        |and media_name in ("广点通","今日头条")
//        |group by media_name,pt_day
//        |order by media_name,pt_day desc"""
//        .stripMargin)

    val resultAccCnt = spark.read.table("TD_MEDIA_CREATIVE_COST_REPORT_DI")
      .filter(col("pt_day").between(startTime, endTime))
      .withColumn("media_name_new",when(col("media_name").contains("快手"),lit("快手"))
        when(col("media_name").contains("头条") or col("media_name").contains("星图"),lit("今日头条"))
        when(col("media_name").contains("广点通"),lit("广点通"))
      )
      .drop("media_name")
      .withColumnRenamed("media_name_new","media_name")
      .filter(
        col("media_name").isin("快手","今日头条","广点通")
        and col("STAT_COST").gt(0)
      )
      .groupBy("pt_day","media_name")
      .agg(countDistinct("account").as("account_cnt"),
        countDistinct("account_id").as("account_id_cnt"))
      .orderBy(col("media_name").desc,col("pt_day").desc)

    //hdfs告警文件所在目录
    val AccCnthdfs = "/user/shuyw/spiderAccCnt/"
    resultAccCnt.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/spiderAccCnt/")
    //其他文本参数
    val AccCnttextBodyMap = Map("monitorId" -> "202301101505001")
    //执行告警
    cmsNotification(url, AccCnthdfs, localTmpPath, AccCnttextBodyMap)

    val UnauthorizedAlarm = spark.sql(
      """
        |select SUBSTR(t1.pt_day, 1, 4) || '-' || SUBSTR(t1.pt_day, 5, 2) || '-' || SUBSTR(t1.pt_day, 7, 2) as ST_TM,case when t3.crawl_state=1 then '已授权' when t3.crawl_state=-1 then '未初始化' else '未授权' end  as CRAWL_STATE,operate_type as OPERATE_TYPE,business_type as BUSINESS_NAME,t3.MEDIA_NAME,t1.ACCOUNT_ID,MEDIA_COST
        |from
        |(
        |select * from(
        |select pt_day,adv_id as account_id,sales_cost as media_cost,row_number() over(partition by adv_id,pt_day order by spider_time desc) as rn from beacon_web_toutiao_fz_adv_report where pt_day >= date_format(date_add(now(),-3),"yyyyMMdd")
        |union
        |select pt_day,uid as account_id,total_cost as media_cost,row_number() over(partition by uid,pt_day order by spider_time desc) as rn from beacon_web_guangdiantong_account_report where pt_day >= date_format(date_add(now(),-3),"yyyyMMdd")
        |union
        |select pt_day,account_id,total_charge as media_cost,row_number() over(partition by account_id,pt_day order by spider_time desc) as rn from beacon_web_kuaishou_agent_account_report where pt_day >= date_format(date_add(now(),-3),"yyyyMMdd")
        |) where rn =1 and media_cost>5
        |)t1
        |left join
        |(
        |select * from(
        |select pt_day,advertiser_id as account_id,advertiser_cost as pcac_cost,creative_cost as pcad_cost,row_number() over(partition by advertiser_id,pt_day order by spider_time desc) as rn from beacon_api_toutiao_cost_contrast
        |where pt_day >= date_format(date_add(now(),-3),"yyyyMMdd")
        |union
        |select pt_day,advertiser_id as account_id,advertiser_cost as pcac_cost,creative_cost as pcad_cost,row_number() over(partition by advertiser_id,pt_day order by spider_time desc) as rn from beacon_web_kuaishou_cost_contrast
        |where pt_day >= date_format(date_add(now(),-3),"yyyyMMdd")
        |union
        |select pt_day,account_id,advertiser_cost/100 as pcac_cost,ad_cost/100 as pcad_cost,row_number() over(partition by account_id,pt_day order by spider_time desc) as rn from beacon_api_guangdiantong_cost_contrast
        |where pt_day >= date_format(date_add(now(),-3),"yyyyMMdd")
        |union
        |select pt_day,advertiser_id as account_id,advertiser_cost as pcac_cost,creative_cost as pcad_cost,row_number() over(partition by advertiser_id,pt_day order by spider_time desc) as rn from beacon_api_kuaishou_cost_contrast
        |where pt_day >= date_format(date_add(now(),-3),"yyyyMMdd")
        |) where rn=1
        |)t2
        |on t1.pt_day=t2.pt_day and t1.account_id=t2.account_id
        |left join (select *,case when MEDIA_NAME='快手' and account_name not in('北京骏辉网络科技有限公司',
        |'广州骏伯网络科技有限公司') then 0 else 1 end as logo from ds116059_media_account)t3
        |on t1.account_id = t3.media_account_id
        |where logo=1 and t3.account_state not in(1,3,4) and t3.medium_affiliation not like '%历史%' and t2.account_id is null and t1.account_id not in(select account_id from no_authorization_required)
        |order by CRAWL_STATE,MEDIA_NAME,ST_TM desc
        |"""
        .stripMargin)

    //hdfs告警文件所在目录
    val unauthorizedhdfs = "/user/shuyw/unauthorized/"
    UnauthorizedAlarm.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/unauthorized/")
    //其他文本参数
    val unauthorizedTextBodyMap = Map("monitorId" -> "202305151549001")
    //执行告警
    cmsNotification(url, unauthorizedhdfs, localTmpPath, unauthorizedTextBodyMap)
  }
}
