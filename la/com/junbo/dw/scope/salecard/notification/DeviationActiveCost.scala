package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.SparkSession


object DeviationActiveCost extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-优化师群数据通报-激活成本偏差"

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {
    val yesterday = paramEndTimeString.replaceAll("-", "")

    spark.sql(
      s"""
			  |select
			  |ST_TM,old_channel as PID,OPTIMIZER,OPERATOR_NAME,CONCAT_WS('',round(combo_sales_price,2),'元') as SALES_PRICE,CONCAT_WS('',round(active_cost,2)) as PRED_ACTIVE_COST,CONCAT_WS('',round(active_ratio,2),'%') as RATE,CNT,LEVEL
			  |from
			  |(
			  |	select st_tm,old_channel,optimizer,operator_name,combo_sales_price,sum(effective_cnt) as cnt,sum(new_account_cost)/sum(pred_active_cnt) as active_cost,(sum(new_account_cost)/sum(pred_active_cnt)-108)/108*100 as active_ratio,'1级' as level
			  | from to_salecard_revenue_report_di_20200205
			  | where pt_day=$yesterday
			  | group by st_tm,old_channel,optimizer,operator_name,combo_sales_price
			  | having active_ratio>=20 and sum(new_account_cost)>1000
			  |	union
			  |	select st_tm,old_channel,optimizer,operator_name,combo_sales_price,sum(effective_cnt) as cnt,sum(new_account_cost)/sum(pred_active_cnt) as active_cost,(sum(new_account_cost)/sum(pred_active_cnt)-108)/108*100 as active_ratio ,'2级' as level
			  | from  to_salecard_revenue_report_di_20200205
			  | where pt_day=$yesterday
			  | group by st_tm,old_channel,optimizer,operator_name,combo_sales_price
			  | having active_ratio>=10 and active_ratio<20 and sum(new_account_cost)>1000
			  |)
			  |order by level,active_cost desc,active_ratio desc limit 1000
			""".stripMargin)
      .coalesce(1).write.option("header", true).mode("overwrite").csv("/user/qinhz/monitor/audience_targeting/cost")


  }
}
