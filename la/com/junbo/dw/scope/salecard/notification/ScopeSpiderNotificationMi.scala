package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.analytics.util.DateTimeUtil
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.fourelments.UserAssetsApi
import com.junbo.dw.framework.typedefine.Types.OptionMap
import com.junbo.dw.service.goodnumber.GoodNumberOrderService
import com.junbo.dw.service.salecard.di.PhonePrefixService
import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._
import org.apache.spark.storage.StorageLevel
import org.slf4j.{Logger, LoggerFactory}

object ScopeSpiderNotificationMi extends AppBase {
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
    val timeStart = DateTimeUtil.getDateString(day, -40).replace("-", "")
    val timeEnd = DateTimeUtil.getDateString(day, -3).replace("-", "")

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

    val filterPtDay = col("pt_day").between(timeStart,timeEnd)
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
      .filter(col("pt_day").between(timeStart, timeEnd))
      .filter(col("BUSINESS_NAME").isin("酬金业务", "靓号业务", "流量包", "卡券业务")
        and col("STAT_COST").gt(0.5)
        and (col("ACCOUNT_OPERATE_TYPE").contains("自运营") or col("ACCOUNT_OPERATE_TYPE").contains("代运营"))
        and col("CONVERT_CNT").gt(0.5)
      )
      .filter(col("SHORT_ID").isNull or col("SHORT_ID").equalTo(""))
      .filter(col("url").isNull or col("url").equalTo("") or col("url").equalTo("pid="))

      .filter(
        (col("MEDIA_NAME").isin("今日头条", "广点通") and col("DATA_AFFILIATION_NAME").notEqual("直播代播"))
          or (col("MEDIA_NAME").equalTo("星图投流") and col("DATA_AFFILIATION_NAME").equalTo("直播代播")))
      .withColumn("ST_TM", date_format(col("ST_TM"), "yyyy-MM-dd"))
      //排除0628至0701期间云天创建的计划数，由于取不到落地页信息
      .filter(!col("AD_CREATE_TIME").between("2024-06-28 00:00:00", "2024-07-01 00:00:00"))
      .groupBy("ST_TM", "ACCOUNT", "ACCOUNT_ID", "AD_ID", "URL", "MEDIA_NAME", "BUSINESS_NAME", "OPTIMIZER")
      .agg(
        sum("STAT_COST").as("STAT_COST")
      )

    val resultAd = resultAdTmp
      .groupBy("ST_TM")
      .agg(count("ACCOUNT_ID").as("AD_CNT"))

    resultAd.persist(StorageLevel.MEMORY_AND_DISK)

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

    val resultAccCnt = spark.sql(
      """
        |select pt_day,media_name,COUNT(distinct(account)) as account_cnt,COUNT(distinct(account_id)) as account_id_cnt
        |from TD_MEDIA_CREATIVE_COST_REPORT_DI
        |where pt_day between date_format(date_add(now(),-7),"yyyyMMdd") and date_format(date_add(now(),-1),"yyyyMMdd")
        |and STAT_COST > 0
        |and media_name in ("广点通","今日头条")
        |group by media_name,pt_day
        |order by media_name,pt_day desc"""
        .stripMargin)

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
        |select pt_day,adv_id as account_id,sales_cost as media_cost,row_number() over(partition by adv_id,pt_day order by spider_time desc) as rn from beacon_web_toutiao_fz_adv_report where pt_day >= date_format(date_add(now(),-40),"yyyyMMdd")
        |union
        |select pt_day,uid as account_id,total_cost as media_cost,row_number() over(partition by uid,pt_day order by spider_time desc) as rn from beacon_web_guangdiantong_account_report where pt_day >= date_format(date_add(now(),-40),"yyyyMMdd")
        |union
        |select pt_day,account_id,total_charge as media_cost,row_number() over(partition by account_id,pt_day order by spider_time desc) as rn from beacon_web_kuaishou_agent_account_report where pt_day >= date_format(date_add(now(),-40),"yyyyMMdd")
        |) where rn =1 and media_cost>5
        |)t1
        |left join
        |(
        |select * from(
        |select pt_day,advertiser_id as account_id,advertiser_cost as pcac_cost,creative_cost as pcad_cost,row_number() over(partition by advertiser_id,pt_day order by spider_time desc) as rn from beacon_api_toutiao_cost_contrast
        |where pt_day >= date_format(date_add(now(),-40),"yyyyMMdd")
        |union
        |select pt_day,advertiser_id as account_id,advertiser_cost as pcac_cost,creative_cost as pcad_cost,row_number() over(partition by advertiser_id,pt_day order by spider_time desc) as rn from beacon_web_kuaishou_cost_contrast
        |where pt_day >= date_format(date_add(now(),-40),"yyyyMMdd")
        |union
        |select pt_day,account_id,advertiser_cost/100 as pcac_cost,ad_cost/100 as pcad_cost,row_number() over(partition by account_id,pt_day order by spider_time desc) as rn from beacon_api_guangdiantong_cost_contrast
        |where pt_day >= date_format(date_add(now(),-40),"yyyyMMdd")
        |union
        |select pt_day,advertiser_id as account_id,advertiser_cost as pcac_cost,creative_cost as pcad_cost,row_number() over(partition by advertiser_id,pt_day order by spider_time desc) as rn from beacon_api_kuaishou_cost_contrast
        |where pt_day >= date_format(date_add(now(),-40),"yyyyMMdd")
        |)where rn=1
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

    val costAlarm = spark.sql(
      """
        |--各营收报表消耗数据差异告警
        |select SUBSTR(t1.pt_day, 1, 4) || '-' || SUBSTR(t1.pt_day, 5, 2) || '-' || SUBSTR(t1.pt_day, 7, 2) as ST_TM,t1.ACCOUNT_ID,t1.MEDIA_NAME,t1.BUSINESS_NAME, t1.cost as MEDIA_COST,case when t5.BUSINESS_NAME in('酬金','酬金业务') then t2.cost else '/' end as CONSUME_COST,
        |case when t5.BUSINESS_NAME in('酬金','酬金业务') then t3.cost else '/' end as UNIVERSAL_COST,COALESCE(t4.cost,0) as REVENUE_COST,
        |t1.cost-COALESCE(t4.cost,0) as DIFF_COST from
        |(
        |select pt_day,account_id,MEDIA_NAME,BUSINESS_NAME,SUM(STAT_COST) as cost from TD_MEDIA_CREATIVE_COST_REPORT_DI where pt_day=date_format(date_add(now(),-40),"yyyyMMdd")
        |group by pt_day,account_id,MEDIA_NAME,BUSINESS_NAME
        |)t1
        |left join
        |(
        |select pt_day,account_id,sum(stat_cost) as cost from TM_SALECARD_CONSUME_DI where pt_day=date_format(date_add(now(),-40),"yyyyMMdd") and product_type_str !='互联通讯' group by pt_day,account_id
        |)t2
        |on t1.pt_day=t2.pt_day and t1.account_id=t2.account_id
        |left join
        |(
        |select pt_day,account_id,sum(REAL_CONSUME) as cost from TM_SALECARD_UNIVERSAL_DI_20200205 where pt_day=date_format(date_add(now(),-40),"yyyyMMdd") group by pt_day,account_id
        |)t3
        |on t1.pt_day=t3.pt_day and t1.account_id=t3.account_id
        |left join
        |(
        |select pt_day,ACCOUNT_ID,sum(cost) as cost from (
        |select pt_day,ACCOUNT_ID,sum(NEW_ACCOUNT_COST) as cost from TO_SALECARD_REVENUE_REPORT_DI_20200205 where pt_day=date_format(date_add(now(),-40),"yyyyMMdd") group by pt_day,ACCOUNT_ID
        |union
        |select pt_day,OLD_ACCOUNT_ID as ACCOUNT_ID,sum(STAT_COST) as cost from TD_FLOW_ANALYSIS_DI where pt_day=date_format(date_add(now(),-40),"yyyyMMdd") group by pt_day,OLD_ACCOUNT_ID
        |union
        |select pt_day,ACCOUNT_ID,sum(STAT_COST) as cost from TD_GOOD_NUMBER_REVENUE_REPORT_NEW_DI where pt_day=date_format(date_add(now(),-40),"yyyyMMdd") group by pt_day,ACCOUNT_ID
        |union
        |select pt_day,ACCOUNT_ID,sum(STAT_COST) as cost from ads_bi_broadband_private_message_channel_order_di where pt_day=date_format(date_add(now(),-40),"yyyyMMdd") group by pt_day,ACCOUNT_ID)
        |group by pt_day,ACCOUNT_ID
        |)t4
        |on t1.pt_day=t4.pt_day and t1.account_id=t4.account_id
        |left join TM_PUB_MEDIA_ACCOUNT_NF t5
        |on t1.account_id=t5.account_id
        |where t5.ACCOUNT_OPERATE_TYPE not like '%代运营%'
        |and t5.BUSINESS_NAME not in('媒介二代','拉新业务','拉活业务','保险业务','物联网卡')
        |and t1.cost>0
        |and t1.MEDIA_NAME not in ('头条小程序自播','巨量千川')
        |and abs(t1.cost-COALESCE(t4.cost,0))>50
        |"""
        .stripMargin)

    //hdfs告警文件所在目录
    val costhdfs = "/user/shuyw/cost/"
    costAlarm.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/cost/")
    //其他文本参数
    val costTextBodyMap = Map("monitorId" -> "202306061608001")
    val costTextBodyMap1 = Map("monitorId" -> "202309251945001")
    //执行告警
    cmsNotification(url, costhdfs, localTmpPath, costTextBodyMap)
    cmsNotification(url, costhdfs, localTmpPath, costTextBodyMap1)

    val startTime = DateTimeUtil.getDateString(day, -40).replace("-", "")
    val endTime = DateTimeUtil.getDateString(day, -3).replace("-", "")
    val lianghao = new GoodNumberOrderService().getDF().withColumn("USER_ID", col("NUMBER_USER_ID"))
      .where(col("pt_day").between(startTime, endTime)
        and col("order_status").isin(1, 6, 13))

    val phonePrefixDf = new PhonePrefixService().getDF()(spark)
    val returnDf = UserAssetsApi.executeGetApiDimension(lianghao, phonePrefixDf)
    returnDf.createTempView("lianghao")

    val orderAlarm = spark.sql(
      """
        |select
        |  SUBSTR(t1.pt_day, 1, 4) || '-' || SUBSTR(t1.pt_day, 5, 2) || '-' || SUBSTR(t1.pt_day, 7, 2) as ST_TM,
        |  t1.BUSINESS_NAME as BUSINESS_NAME,
        |  t1.pid as PID,
        |  t1.ORDER_CNT as ORI_ORDER,
        |  t2.ORDER_CNT as DO_ORDER,
        |  case
        |    when t1.BUSINESS_NAME in('靓号', '组合包','卡券') then '/'
        |    else t3.ORDER_CNT
        |  end as UN_ORDER,
        |  t4.ORDER_CNT as RE_ORDER,
        |  t4.ORDER_CNT - t1.ORDER_CNT as DIFF
        |from
        |  (
        |    select
        |  pt_day,
        |  channel as pid,
        |  sum(case when sys_order_status in(4, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 25, 26) then 1 else 0 end) as ORDER_CNT,
        |  "号卡" as BUSINESS_NAME
        |from
        |  ds1152_sale_card_jim
        |where
        |  pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |group by
        |  pt_day,
        |  channel
        |union
        |select
        |  pt_day,
        |  pid,
        |  count(distinct order_code),
        |  "靓号" as BUSINESS_NAME
        |from
        |  (
        |    select
        |      *,
        |      row_number() over(
        |        partition by pt_day,
        |        media_name,
        |        -- AAA11
        |        PHONE
        |        order by
        |        pt_day desc
        |      ) as rn
        |    from lianghao
        |      -- ds116003_good_number_order
        |    -- where
        |      -- pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |      -- and order_status in(1, 6, 13)
        |  )
        |  where rn = 1
        |group by
        |  pt_day,
        |  pid
        |union
        |select
        |  a.pt_day as pt_day,
        |  a.pid as pid,
        |  sum(if(a.SYS_ORDER_STATUS in (7, 20, 21), 1, 0))
        |  + sum(if(((a.SYS_ORDER_STATUS= 14 or a.complaint_status = 20 and a.SYS_ORDER_STATUS not in (22)) and ! if(a.order_code = ''or a.order_code is null,'',a.order_code) like 'CC%'),1,0))
        |  + sum(if((a.SYS_ORDER_STATUS = 22 and ! if(a.order_code = ''or a.order_code is null,'',a.order_code) like 'CC%'),1,0)),
        |  if(t5.product_type=9 or t5.product_type is null,'卡券',t5.product_type) as BUSINESS_NAME
        |from
        |  ds1152_flow_order_info a
        |  left join(
        |    select
        |      *
        |    from
        |      ds1152_product
        |    where
        |      product_type = 9
        |  ) t5 on a.product_name = t5.product_name and a.product_code = t5.product_code
        |where
        |  a.pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |  and t5.product_type=9
        |group by
        |  a.pt_day,
        |  a.pid,
        |  t5.product_type
        |union
        |select
        |  b.pt_day as pt_day,
        |  b.pid as pid,
        |  count(distinct b.SYS_ORDER_ID),
        |  if(t6.product_type=2 or t6.product_type is null,'组合包',t6.product_type)  as BUSINESS_NAME
        |from
        |  ds1152_flow_order_info b
        |  left join(
        |    select
        |      *
        |    from
        |      ds1152_product
        |    where
        |      product_type = 2
        |  ) t6 on b.product_name = t6.product_name and b.product_code = t6.product_code
        |  and b.product_code = t6.product_code
        |where
        |  b.pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |  and (
        |    (b.SYS_ORDER_STATUS = 7)
        |    or ((b.complaint_status = 20)and ! if(b.order_code = ''or b.order_code is null,'',b.order_code) like 'CC%')
        |    )
        |  and t6.product_type=2
        |  and b.pid not in(94397)
        |group by
        |  b.pt_day,
        |  b.pid,
        |  t6.product_type
        |order by
        |  pt_day desc
        |  ) t1
        |    left join (
        |   select
        |      pt_day,
        |      channel as pid,
        |      count(distinct sys_order_id) as ORDER_CNT,
        |      PRODUCT_TYPE_STR as BUSINESS_NAME
        |    from
        |      TD_SALECARD_ORDER_TOPIC
        |    where
        |      pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |      and sys_order_status not in(1, 2, 3, 5, 20, 21, 22, 23,24)
        |      and PRODUCT_TYPE_STR = "号卡"
        |    group by
        |      pt_day,
        |      channel,
        |      PRODUCT_TYPE_STR
        |    union
        |    select
        |      pt_day,
        |      channel as pid,
        |      count(distinct order_code),
        |      PRODUCT_TYPE_STR as BUSINESS_NAME
        |    from
        |      (
        |        select
        |          *,
        |          row_number() over(
        |            partition by pt_day,
        |            media_name,
        |            AAA11
        |            order by
        |              pt_day desc
        |          ) as rn
        |        from
        |          TD_SALECARD_ORDER_TOPIC
        |        where
        |          pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |          and SYS_ORDER_STATUS in(1, 6, 13)
        |          and SYS_ORDER_ID like 'gn%'
        |          and PRODUCT_TYPE_STR = "靓号"
        |      )
        |      where rn = 1
        |    group by
        |      pt_day,
        |      channel,
        |      PRODUCT_TYPE_STR
        |    union
        |    select
        |      pt_day,
        |      channel as pid,
        |      sum(if(SYS_ORDER_STATUS in (7,20,21),1,0))+sum(if(((SYS_ORDER_STATUS=14 or complaint_status='退订' and SYS_ORDER_STATUS not in (22)) and !if(order_code ='' or order_code is null,'',order_code) like 'CC%'),1,0))+sum(if((SYS_ORDER_STATUS =22 and !if(order_code ='' or order_code is null,'',order_code) like 'CC%'),1,0)),
        |      PRODUCT_TYPE_STR as BUSINESS_NAME
        |    from
        |      TD_SALECARD_ORDER_TOPIC
        |    where
        |      pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |      and PRODUCT_TYPE_STR = "卡券"
        |    group by
        |      pt_day,
        |      channel,
        |      PRODUCT_TYPE_STR
        |    union
        |    select
        |      pt_day,
        |      channel as pid,
        |      count(distinct SYS_ORDER_ID),
        |      PRODUCT_TYPE_STR as BUSINESS_NAME
        |    from
        |      TD_SALECARD_ORDER_TOPIC
        |    where
        |      pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |      and PRODUCT_TYPE_STR = "组合包"
        |      and (
        |          (SYS_ORDER_STATUS =7)
        |          or ((complaint_status=20) and !if(order_code ='' or order_code is null,'',order_code) like 'CC%')
        |      )
        |      and channel not in(94397)
        |    group by
        |      pt_day,
        |      channel,
        |      PRODUCT_TYPE_STR
        |  ) t2 on t1.pt_day = t2.pt_day
        |  and t1.BUSINESS_NAME = t2.BUSINESS_NAME
        |  and t1.pid = t2.pid
        |  left join (
        |    select
        |      pt_day,
        |      OLD_CHANNEL as pid,
        |      sum(ORDER_CNT) as ORDER_CNT
        |    from
        |      TM_SALECARD_UNIVERSAL_DI_20200205
        |    where
        |      pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |    group by
        |      pt_day,
        |      OLD_CHANNEL
        |  ) t3 on t1.pt_day = t3.pt_day
        |  and t1.pid = t3.pid
        |  left join (
        |    select
        |      pt_day,
        |      OLD_CHANNEL as pid,
        |      sum(ORDER_CNT) as ORDER_CNT,
        |      "号卡" as BUSINESS_NAME
        |    from
        |      TO_SALECARD_REVENUE_REPORT_DI_20200205
        |    where
        |      pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |    group by
        |      pt_day,
        |      OLD_CHANNEL
        |    union
        |    select
        |      pt_day,
        |      CHANNEL as pid,
        |      sum(ORDER_CNT) as ORDER_CNT,
        |      product_type as BUSINESS_NAME
        |    from
        |      TD_FLOW_ANALYSIS_DI
        |    where
        |      pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |      and channel not in(94397)
        |      and product_type=2
        |    group by
        |      pt_day,
        |      product_type,
        |      CHANNEL
        |    union
        |    select
        |      pt_day,
        |      CHANNEL as pid,
        |      sum(ORDER_CNT) as ORDER_CNT,
        |      product_type as BUSINESS_NAME
        |    from
        |      TD_FLOW_ANALYSIS_DI
        |    where
        |      pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |      and channel not in(94397)
        |      and product_type=9
        |    group by
        |      pt_day,
        |      product_type,
        |      CHANNEL
        |    union
        |    select
        |      pt_day,
        |      pid,
        |      sum(ORDER_CNT) as ORDER_CNT,
        |      "靓号" as BUSINESS_NAME
        |    from
        |      TD_GOOD_NUMBER_REVENUE_REPORT_NEW_DI
        |    where
        |      pt_day between date_format(date_add(now(),-40),"yyyyMMdd") and date_format(date_add(now(), -3), "yyyyMMdd")
        |    group by
        |      pt_day,
        |      pid
        |  ) t4 on t1.pt_day = t4.pt_day
        |  and t1.BUSINESS_NAME = t4.BUSINESS_NAME
        |  and t1.pid = t4.pid
        |where
        | abs(t4.ORDER_CNT - t1.ORDER_CNT) > t1.ORDER_CNT * 0.3
        | and abs(t4.ORDER_CNT - t1.ORDER_CNT) > 5
        |"""
        .stripMargin)

    //hdfs告警文件所在目录
    val orderhdfs = "/user/shuyw/order/"
    orderAlarm.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/order/")
    //其他文本参数
    val orderTextBodyMap = Map("monitorId" -> "202306061608002")
    //执行告警
    cmsNotification(url, orderhdfs, localTmpPath, orderTextBodyMap)

    //订单域数据归属为空
    val affiliationAlarm = spark.sql("select distinct(ACCOUNT_ID),DATA_AFFILIATION_NAME from TD_SALECARD_ORDER_TOPIC where pt_day >= date_format(date_add(now(), -100), 'yyyyMMdd') and DATA_AFFILIATION_NAME =''")
    //hdfs告警文件所在目录
    val affiliationhdfs = "/user/shuyw/affiliation/"
    affiliationAlarm.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/affiliation/")
    //其他文本参数
    val affiliationTextBodyMap = Map("monitorId" -> "202310260926001")
    //执行告警
    cmsNotification(url, affiliationhdfs, localTmpPath, affiliationTextBodyMap)
  }
}
