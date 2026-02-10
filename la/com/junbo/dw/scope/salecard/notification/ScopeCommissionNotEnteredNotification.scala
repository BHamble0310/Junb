package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.SparkSession
import org.slf4j.{Logger, LoggerFactory}

object ScopeCommissionNotEnteredNotification extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-号卡佣金未录入告警"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val result = spark.sql(
      """
        |SELECT
        |    BUSINESS_NAME,
        |    MONTH,
        |    PRODUCT_CODE,
        |    PRODUCT_NAME,
        |    '未录入对应的佣金' as MSG
        |FROM(select
        |    DISTINCT(PRODUCT_CODE),
        |    '酬金业务' AS BUSINESS_NAME,
        |    substr(ST_TM,1,7) AS MONTH,
        |    PRODUCT_NAME
        |from TO_SALECARD_REVENUE_REPORT_DI_20200205 where pt_day >= date_format(date_add(now(),-90),"yyyyMMdd") and PRED_ACTIVATE_INCOME= 0 AND PRED_ACTIVE_CNT > 0
        |
        |union
        |
        |SELECT
        |    a.PRO_CODE AS PRODUCT_CODE,
        |    '靓号业务' AS BUSINESS_NAME,
        |    MONTH,
        |    b.pro_name as PRODUCT_NAME
        |FROM
        |(select DISTINCT(PRO_CODE),substr(create_time,1,7) AS MONTH FROM ds116003_good_number_order WHERE pt_day >= date_format(date_add(now(),-90),"yyyyMMdd"))a
        |left join ds116003_operation_product_data b
        |on a.pro_code = b.pro_code
        |left anti join(select DISTINCT(PRODUCT_CODE) as PRO_CODE,substr(ST_TM,1,7) AS MONTH from TD_SALECARD_DAILY_INCOME_PARA WHERE ST_TM >= date_format(date_add(now(),-90),"yyyy-MM-dd"))c
        |on a.PRO_CODE =c.PRO_CODE
        |and a.MONTH = c.MONTH
        |
        |/*union
        |select
        |    DISTINCT(PRODUCT_CODE),
        |    '卡券流量包' AS BUSINESS_NAME,
        |    substr(ST_TM,1,7) AS MONTH,
        |    PRODUCT_NAME
        |from TD_FLOW_COUPON_ANALYSIS_DI where pt_day >= date_format(date_add(now(),-90),"yyyyMMdd") and INCOME= 0 AND ORDER_CNT > 0
        |*/
        |
        |union
        |
        |select
        |    DISTINCT(PRODUCT_CODE),
        |    '流量包' AS BUSINESS_NAME,
        |    substr(ST_TM,1,7) AS MONTH,
        |    PRODUCT_NAME
        |from TD_FLOW_ANALYSIS_DI where pt_day >= date_format(date_add(now(),-90),"yyyyMMdd") and INCOME= 0 AND ORDER_CNT > 0 )
        |where PRODUCT_CODE != 'null'
        |and PRODUCT_NAME not like '%中国联通%'
        |and PRODUCT_NAME not like '%测试%'
        |order by business_name,month
        |""".stripMargin)

    //投放平台告警接口(不用改)
    val url = "https://cms-admin.jetmobo.com/api/monitor/senMonitorData"
    //hdfs告警文件所在目录
    val hdfs = "/user/shuyw/commissionNotEnteredTb/"
    //本地临时文件目录
    val localTmpPath = s"/tmp/syw-test/csv"
    val headers = Map(
      "accessToken" -> "806456edc96408832d5930b26c721263"
    )
    result.repartition(1).write.mode("overwrite").option("header", "true").csv("/user/shuyw/commissionNotEnteredTb/")
    //其他文本参数
    val textBodyMap = Map("monitorId" -> "202210091528002")
    //执行告警
    cmsNotification(url, hdfs, localTmpPath, textBodyMap)
  }
}
