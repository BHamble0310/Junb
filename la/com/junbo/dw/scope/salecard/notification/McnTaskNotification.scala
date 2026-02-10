package com.junbo.dw.scope.salecard.notification


import com.fasterxml.jackson.annotation.JsonProperty
import com.junbo.dw.analytics.util.{DateTimeUtil, HttpUtil, JsonMapperUtil}
import com.junbo.dw.framework.app.AppBase
import com.junbo.dw.framework.typedefine.Types.OptionMap
import org.apache.spark.sql.SparkSession
import org.slf4j.{Logger, LoggerFactory}

/**
 * @projectName dw-business-analytics
 * @description: 告警分析见：http://doc.junbo.top/pages/viewpage.action?pageId=5172982
 * @author fuge
 * @date 2022/4/27 17:01
 */
object McnTaskNotification extends AppBase {

  /**
   * 应用名称
   */
  override val appName: String = "代播任务告警"
  private val logger: Logger = LoggerFactory.getLogger(this.getClass)

  /**
   * 主函数
   *
   * @param spark spark上下文
   * @param args  传参 <br> 默认情况下参数含有startTime 和 endTime。<br>格式一般为：yyyy-MM-dd
   *              若不传该参数时，startTime 选择当前时间
   */
  override def main(args: OptionMap)(implicit spark: SparkSession): Unit = {

    val today = DateTimeUtil.getDateStr("yyyy-MM-dd", -2)
    logger.info("时间为：" + today)
    val res = spark.sql(
      s"""
         |select cost, anchor_name as talentName, anchor_uid as talentId, task_id  as adId, rw_name as adName
         |from (
         |      select t.c_5 task_id, t.c_3 anchor_uid, sum(tm.ji_suan_cost) cost, first(t.c_1) rw_name,first(t.c_2) anchor_name, first(t.c_0) create_time
         |      from t112479_9906e95e34b9680b t
         |      join TM_ANALYSTS_MCN_MEDIA_DATA tm on  t.c_3 = tm.anchor_uid  and t.c_5 = tm.task_id
         |      where substr(t.c_0,1,10) <= '$today' and tm.ST_TM<=substr(date_add(t.c_0,2),1,10)
         |      group by t.c_5, t.c_3
         |) tt
         |where cost =0
			              """.stripMargin)

    val url = customInterfaceMap.getOrElse("url", "http://test-cms-admin.jetmobo.com/api/lifeCycle/playMonitor").toString
    val monitorId: Long = customInterfaceMap.getOrElse("monitorId", 202204251520001L).toString.toLong
    val level: Int = customInterfaceMap.getOrElse("level", 1).toString.toInt

    res.foreach(r => {
      val request = new MonitorRequest
      request.level = level
      val array = Array(monitorId)
      request.monitorId = array
      request.param = new MonitorParam
      request.param.cost = r.getDecimal(0)
      request.param.talentName = r.getString(1)
      request.param.talentId = r.getString(2)
      request.param.adId = r.getString(3)
      request.param.adName = r.getString(4)

      val msg = JsonMapperUtil.toJson(request)
      val response = HttpUtil.postByJson(url, request)
      logger.info("监控服务：" + msg + "，响应：" + response)
    })
  }

  class MonitorParam extends Serializable {

    /**
     * 当前消耗
     */
    @JsonProperty("cost")
    var cost: BigDecimal = _

    @JsonProperty("talentId")
    var talentId: String = _
    /**
     * talentName
     */
    @JsonProperty("talentName")
    var talentName: String = _
    /**
     * 计划id
     */
    @JsonProperty("adId")
    var adId: String = _
    /**
     * 广告计划名称
     */
    @JsonProperty("adName")
    var adName: String = _

    override def toString = s"MonitorParam(talentName=$talentName, adId=$adId, cost=$cost, talentId=$talentId, adName=$adName, adId=$adId)"
  }

  class MonitorRequest extends Serializable {
    /**
     * 监控ID
     */
    @JsonProperty("monitorId")
    var monitorId: Array[Long] = _
    /**
     * 告警ID
     */
    @JsonProperty("level")
    var level: Int = _

    /**
     * 参数
     */
    @JsonProperty("param")
    var param: MonitorParam = _

    override def toString = s"MonitorRequest(monitorId=$monitorId, level=$level, param=$param)"
  }
}
