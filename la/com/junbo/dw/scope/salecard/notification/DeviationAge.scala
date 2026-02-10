package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.SparkSession

object DeviationAge extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-优化师群数据通报-人群定向年龄偏差"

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
			  |DATE_FORMAT(st_tm,'yyyy-MM-dd') as ST_TM,old_channel as PID,OPTIMIZER,AGE_BRACKET,ORDER_CNT,AGE_CNT,CONCAT_WS('',round(ratio*100,2),'%') as RATE,LEVEL  from
			  |(
			  |	select '1级' level,st_tm,'16岁以下' as age_bracket,old_channel,optimizer,sum(pro_valid_cnt)/total_valid_cnt as ratio, sum(pro_valid_cnt) as AGE_CNT,total_valid_cnt as ORDER_CNT
			  |	from tm_province_valid_rate
			  |	where pt_day=$yesterday and  age<16 group by st_tm,old_channel,optimizer,total_valid_cnt
			  |	union
			  |	select '1级' level,st_tm,'16-19岁' as age_bracket,old_channel,optimizer,sum(pro_valid_cnt)/total_valid_cnt as ratio, sum(pro_valid_cnt) as AGE_CNT,total_valid_cnt as ORDER_CNT
			  |	from tm_province_valid_rate
			  |	where pt_day=$yesterday and  age BETWEEN 16 and 19 group by st_tm,old_channel,optimizer,total_valid_cnt having AGE_CNT>30 and ratio>0.35
			  |	union  select '2级' level,st_tm,'16-19岁' as age_bracket,old_channel,optimizer,sum(pro_valid_cnt)/total_valid_cnt as ratio, sum(pro_valid_cnt) as AGE_CNT,total_valid_cnt as ORDER_CNT
			  |	from tm_province_valid_rate
			  |	where pt_day=$yesterday and  age BETWEEN 16 and 19 group by st_tm,old_channel,optimizer,total_valid_cnt having AGE_CNT>30 and ratio BETWEEN 0.3 and 0.35
			  |	union
			  |	select '1级' level,st_tm,'35岁以上' as age_bracket,old_channel,optimizer,sum(pro_valid_cnt)/total_valid_cnt as ratio,sum(pro_valid_cnt) as AGE_CNT,total_valid_cnt as ORDER_CNT
			  |	from tm_province_valid_rate
			  |	where pt_day=$yesterday and age>35 group by st_tm,old_channel,optimizer,total_valid_cnt having AGE_CNT>30  and ratio>0.35
			  |	union
			  |	select '2级' level,st_tm,'35岁以上' as age_bracket,old_channel,optimizer,sum(pro_valid_cnt)/total_valid_cnt as ratio,sum(pro_valid_cnt) as AGE_CNT,total_valid_cnt as ORDER_CNT
			  |	from tm_province_valid_rate
			  |	where pt_day=$yesterday and age>35 group by st_tm,old_channel,optimizer,total_valid_cnt having AGE_CNT>30  and ratio BETWEEN 0.3 and 0.35
			  |)
			  |order by level,AGE_BRACKET,AGE_CNT desc, ratio desc limit 1000
			""".stripMargin)
      .coalesce(1).write.option("header", true).mode("overwrite").csv("/user/qinhz/monitor/audience_targeting/age")

  }
}
