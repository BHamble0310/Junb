package com.junbo.dw.scope.salecard.notification

import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.SparkSession

object DeviationGender extends AppBase {
  /**
   * 应用名称
   */
  override val appName: String = "酬金-优化师群数据通报-人群定向性别偏差"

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
			  |select ST_TM,OLD_CHANNEL AS PID,OPTIMIZER,ORDER_CNT,WOMEN,women_ratio as RATE,LEVEL from
			  |(
			  |	select DATE_FORMAT(st_tm,'yyyy-MM-dd') as ST_TM,old_channel,optimizer,total_valid_cnt as ORDER_CNT,sum(valid_cnt_women)as women,CONCAT_WS('',round(sum(valid_cnt_women)/total_valid_cnt*100,2),'%') as women_ratio , '1级' as level
			  |	from TM_GENDER_VALID_RATE
			  |	where pt_day=$yesterday
			  |	group by st_tm,old_channel,optimizer,total_valid_cnt
			  |	having ORDER_CNT>30 and sum(valid_cnt_women)/total_valid_cnt>0.4
			  |	UNION
			  |	select DATE_FORMAT(st_tm,'yyyy-MM-dd')as ST_TM,old_channel,optimizer,total_valid_cnt as ORDER_CNT,sum(valid_cnt_women)as women,CONCAT_WS('',round(sum(valid_cnt_women)/total_valid_cnt*100,2),'%') as women_ratio , '2级' as level
			  |	from TM_GENDER_VALID_RATE
			  |	where pt_day=$yesterday
			  |	group by st_tm,old_channel,optimizer,total_valid_cnt
			  |	having ORDER_CNT>30 and sum(valid_cnt_women)/total_valid_cnt>=0.3 and sum(valid_cnt_women)/total_valid_cnt<0.4
			  |)
			  |order by LEVEL, ORDER_CNT desc,RATE desc limit 1000
			""".stripMargin)
      .coalesce(1).write.option("header", true).mode("overwrite").csv("/user/qinhz/monitor/audience_targeting/gender")
  }
}
