package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.SparkSession

object DeviationProvince extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-优化师群数据通报-人群定向省份偏差"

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
			  |DATE_FORMAT(st_tm,'yyyy-MM-dd') as ST_TM,old_channel as PID,OPTIMIZER,POST_PROVINCE,OPERATOR_NAME,CONCAT_WS('',round(combo_sales_price,2),'元') as SALES_PRICE,cnt as ORDER_CNT,pcnt as PROVINCE_CNT,CONCAT_WS('',round(ratio*100,2),'%') as RATE
			  |from
			  |(
			  |	select st_tm,old_channel,operator_name,combo_sales_price,optimizer,post_province,sum(pro_valid_cnt)/total_valid_cnt as ratio, sum(pro_valid_cnt) as pcnt,total_valid_cnt as cnt
			  |	from tm_province_valid_rate
			  |	where pt_day=$yesterday  and  post_province regexp '(辽宁省|吉林省|山东省|黑龙江省|安徽省|河北省|山西省|湖北省|四川省|海南省)'  and operator_name  regexp '湖南电信'
			  |	group by st_tm,old_channel,operator_name,optimizer,post_province,combo_sales_price,total_valid_cnt
			  |	having pcnt>50  and ratio<0.3
			  |	union
			  |	select st_tm,old_channel,operator_name,combo_sales_price,optimizer,post_province,sum(pro_valid_cnt)/total_valid_cnt as ratio,sum(pro_valid_cnt) as pcnt,total_valid_cnt as cnt
			  |	from tm_province_valid_rate where pt_day=$yesterday   and   post_province regexp '(青海省|天津|上海|内蒙古自治区|甘肃省|浙江省|广西壮族自治区|山东省|湖北省|江苏省|陕西省|海南省)' and operator_name regexp '江西电信'
			  |	group by st_tm,old_channel,operator_name,optimizer,post_province,combo_sales_price,total_valid_cnt
			  |	having pcnt>50 and ratio<0.25
			  |)
			  |order by cnt desc, ratio desc limit 1000
			""".stripMargin)
      .coalesce(1).write.option("header", true).mode("overwrite").csv("/user/qinhz/monitor/audience_targeting/province")
  }
}
