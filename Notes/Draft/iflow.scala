alter table dwd_iflow_level_middle_wide_table_beta
add columns (
            app_id string COMMENT '小程序ID',
            platform string COMMENT '设备平台',
            env string COMMENT '小程序环境',
            scene_id string COMMENT '小程序广告ID',
            uniPlatform string COMMENT '小程序平台' ,
            // is_show_popup_contract int COMMENT'是否展示弹窗协议',
            is_mini_program_launch int COMMENT '是否小程序冷启动',
            is_mini_program_show int COMMENT '是否小程序热启动',
            // is_mini_program_switch_back int COMMENT '是否小程序切换至后台',
            // is_mini_program_trigger_onshow int COMMENT'是否触发小程序页面展示',
            mini_program_launch_duration int COMMENT '小程序启动延迟',
            mini_program_render_duration int COMMENT '小程序渲染延迟',
            // user_jump_event string COMMENT'用户跳转信息'
    )

alter table td_page_data_source_detail_beta
add columns (
            app_id string COMMENT '小程序ID',
            platform string COMMENT '设备平台',
            env string COMMENT '小程序环境',
            scene_id string COMMENT '小程序广告ID',
            uniPlatform string COMMENT '小程序平台',
            extrastr string COMMENT '上报值'
    )


    // type = 41 时 判断exstrastr,如果为app.OnLaunch 则为热启动, app.onshow 为冷启动
    // type = 44 || 45 时 解析extrastr中的duration作为启动、渲染性能字段
     .withColumn("mini_program_launch_duration",
       when(col("type") === 44,
         get_json_object(col("extrastr"), "$.duration").cast("int")
       ).otherwise(lit(0))
     )
     .withColumn("mini_program_render_duration",
       when(col("type") === 45,
         get_json_object(col("extrastr"), "$.duration").cast("int")
       ).otherwise(lit(0))
     )
     .withColumn("user_jump_event",
       when(col("type") === 46,
         get_json_object(col("extrastr"), "$.jumpUrl").cast("string")
       ).otherwise(lit(0))
     )

/*
app_id,platform,env,pvid,uvid,scene_id,uniPlatform

beacon_page_data_source（云上表名，会有个字段名不一样idc.ODS_PAGE_DATA_SOURCE_DI，云上云下先加字段）
td_page_data_source_detail（dwd_iflow_level_middle_wide_table）  ScopeTdPageSourceDetail写了这两个表
td_dwd_iflow_level_wide_table   ScopeDwsIFlowLevelWideTable
dws_iflow_wide_table    ScopeDwsIFlowLevelWideTableDistinct
tm_iflow_full_business_report_di
*/




CREATE TABLE `dwd_iflow_level_middle_wide_table_beta` (
    `ST_TM`                                  DATE,
    `SCENE_CODE`                             STRING,
    `AD_ID`                                  STRING,
    `SCENE_CODE_STR`                         STRING,
    `JUNBO_PV_ID`                            STRING,
    `CLICK_ID`                               STRING,
    `PAGE_ID`                                STRING,
    `PID`                                    STRING,
    `FIRST_OG_PID`                           STRING,
    `LAST_OG_PID`                            STRING,
    `OG_PID_ALL`                             STRING,
    `BATCH_NUM`                              INT,
    `BATCH_NUM_NO_SHUNT`                     INT,
    `SESSION_NUM`                            INT,
    `TIME_DIFF`                              BIGINT,
    `REQUEST_TIME`                           STRING,
    `IS_SHUNT`                               INT,
    `IS_ENTER_THE_PAGE`                      INT,
    `IS_LOADING_COMPLETED`                   INT,
    `IS_FILL_PHONE`                          INT,
    `IS_ISSUE_VERIFICATION_CODE`             INT,
    `IS_FILL_VERIFICATION_CODE`              INT,
    `IS_CLICK_SUBMIT`                        INT,
    `IS_AUTO_FILL_PHONE`                     INT,
    `IS_VERIFICATION_CODE_REQUEST`           INT,
    `IS_VERIFICATION_CODE_RETURN_SUCCESS`    INT,
    `IS_CLICK_CONFIRM_AGAIN`                 INT,
    `IS_PRE_FILL_PHONE`                      INT,
    `IS_VOLCANO_AUTHORIZATION`               INT,
    `UUID`                                   STRING,
    `IP`                                     STRING,
    `LLH_ID`                                 STRING,
    `SYS_TAG`                                STRING,
    `STRATEGY_SET_ID`                        STRING,
    `IFLOW_AD_VERSION`                       STRING,
    `OG_ACTION`                              STRING,
    `OG_ACTION_STR`                          STRING,
    `UNION_SITE`                             STRING,
    `ADV_ID`                                 STRING,
    `REQUEST_TIME_STAMP`                     BIGINT,
    `ENTER_THE_PAGE_TIME_STAMP`              BIGINT,
    `LOADING_COMPLETED_TIME_STAMP`           BIGINT,
    `FILL_PHONE_TIME_STAMP`                  BIGINT,
    `ISSUE_VERIFICATION_CODE_TIME_STAMP`     BIGINT,
    `FILL_VERIFICATION_CODE_TIME_STAMP`      BIGINT,
    `CLICK_SUBMIT_TIME_STAMP`                BIGINT,
    `AUTO_FILL_PHONE_TIME_STAMP`             BIGINT,
    `VERIFICATION_CODE_REQUEST_TIME_STAMP`   BIGINT,
    `VERIFICATION_CODE_RETURN_SUCCESS_TIME_STAMP` BIGINT,
    `PRE_FILL_PHONE_TIME_STAMP`              BIGINT,
    `IS_REQUEST_SDK`                         INT,
    `IS_RESPONSE_SDK`                        INT,
    `IS_POPUP_SDK`                           INT,
    `IS_CLICK_SDK`                           INT,
    `IS_AUTO_JUMP_SDK`                       INT,
    `REQUEST_SDK_TIME_STAMP`                 BIGINT,
    `RESPONSE_SDK_TIME_STAMP`                BIGINT,
    `POPUP_SDK_TIME_STAMP`                   BIGINT,
    `CLICK_SDK_TIME_STAMP`                   BIGINT,
    `AUTO_JUMP_SDK_TIME_STAMP`               BIGINT,
    `is_request_policy_interface`            INT,
    `is_policy_interface_return_success`     INT,
    `is_user_agreement_checked_manually`     INT,
    `is_user_agreement_checked_auto`         INT,
    `is_user_agreement_checked_popup`        INT,
    `MOBILE_PRE_PHONE_TIME_STAMP`            BIGINT,
    `IS_SHOW_MOBILE_AUTH`                    INT,
    `IS_SUCCESS_PRE_PHONE_MOBILE`            INT,
    `VOLCANO_AUTHORIZATION_TIME_STAMP`       BIGINT,
    `SHOW_MOBILE_AUTH_TIME_STAMP`            BIGINT,
    `IS_REQUEST_CHINA_MOBILE_ONE_CLICK_LOGIN` INT,
    `REQUEST_CHINA_MOBILE_ONE_CLICK_LOGIN_TIME_STAMP` BIGINT,
    `IS_VOLCENGINE_ONE_CLICK_LOGIN`          INT,
    `VOLCENGINE_ONE_CLICK_LOGIN_TIME_STAMP`  BIGINT,
    `IS_CMCC_AUTO_CHECKED_AGREEMENT`         INT,
    `IS_VOLCANO_AUTO_CHECKED_AGREEMENT`      INT,
    `IS_DOUYIN_AUTO_CHECKED_AGREEMENT`       INT,
    `IS_MINI_PROGRAM_LOGIN`                  INT,
    `IS_MINI_PROGRAM_LOGIN_TIME_STAMP`       BIGINT,
    `IS_MINI_PROGRAM_PHONE_SUCCESS`          INT,
    `IS_MINI_PROGRAM_PHONE_SUCCESS_TIME_STAMP` BIGINT,
    `IS_DOUBLE_CONFIRMATION_POP_UP_WINDOW`   INT,
    `DOUBLE_CONFIRMATION_POP_UP_WINDOW_TIME_STAMP` BIGINT,
    `IS_THIRD_CONFIRMATION_POP_UP_WINDOW`    INT,
    `THIRD_CONFIRMATION_POP_UP_WINDOW_TIME_STAMP` BIGINT,
    `IS_CLICK_CONFIRM_THIRD`                 INT,
    `CLICK_CONFIRM_THIRD_TIME_STAMP`         BIGINT,
    `CLICK_CONFIRM_AGAIN_TIME_STAMP`         BIGINT,
    `app_id`                                 STRING,
    `platform`                               STRING,
    `env`                                    STRING,
    `scene_id`                               STRING,
    `uniPlatform`                            STRING,
    `is_mini_program_launch`                 INT,
    `is_mini_program_show`                   INT,
    `mini_program_launch_duration`           INT,
    `mini_program_render_duration`           INT,
    `pt_day`                                 STRING
) USING parquet 
OPTIONS (
    `serialization.format` '1'
) PARTITIONED BY (pt_day)

CREATE TABLE `td_dwd_iflow_level_wide_table_beta` (
    `ST_TM`                              DATE,
    `MEDIA_NAME`                         STRING,
    `OPTIMIZER`                          STRING,
    `ACCOUNT_ID`                         STRING,
    `DATA_AFFILIATION_NAME`              STRING,
    `OPERATOR_CODE`                      STRING,
    `PRODUCT_TYPE`                       STRING,
    `PRODUCT_TYPE_STR`                   STRING,
    `PRODUCT_CODE`                       STRING,
    `PRODUCT_NAME`                       STRING,
    `FIRST_PID_PRODUCT_NAME`             STRING,
    `FIRST_PID_PRODUCT_CODE`             STRING,
    `FIRST_PID_ACCOUNT_ID`               STRING,
    `FIRST_PID_MEDIA_NAME`               STRING,
    `FIRST_PID_PRODUCT_TYPE`             STRING,
    `FIRST_PID_PRODUCT_TYPE_STR`         STRING,
    `FIRST_PID_OPERATOR`                 STRING,
    `FIRST_PID_OPTIMIZER`                STRING,
    `FIRST_PID_DATA_AFFILIATION_NAME`    STRING,
    `UPPDER_OPERATOR_NAME`               STRING,
    `OPERATOR`                           STRING,
    `UPPER_OPERATOR_PROVINCE`            STRING,
    `ACTIVATE_STANDARD_COMMISSION`       STRING,
    `SCENE_CODE`                         STRING,
    `SCENE_CODE_STR`                     STRING,
    `JUNBO_PV_ID`                        STRING,
    `CLICK_ID`                           STRING,
    `PAGE_ID`                            STRING,
    `PID`                                STRING,
    `FIRST_OG_PID`                       STRING,
    `LAST_OG_PID`                        STRING,
    `OG_PID_ALL`                         STRING,
    `TIME_DIFF`                          BIGINT,
    `REQUEST_TIME`                       STRING,
    `IS_SHUNT`                           INT,
    `IS_ENTER_THE_PAGE`                  INT,
    `IS_LOADING_COMPLETED`               INT,
    `IS_FILL_PHONE`                      INT,
    `IS_ISSUE_VERIFICATION_CODE`         INT,
    `IS_FILL_VERIFICATION_CODE`          INT,
    `IS_CLICK_SUBMIT`                    INT,
    `IS_AUTO_FILL_PHONE`                 INT,
    `IS_VERIFICATION_CODE_REQUEST`       INT,
    `IS_VERIFICATION_CODE_RETURN_SUCCESS` INT,
    `IS_CLICK_CONFIRM_AGAIN`             INT,
    `SYS_ORDER_STATUS`                   INT,
    `IS_SUCCESS_ORDER`                   INT,
    `IS_REPORT_ORDER`                    INT,
    `SYS_ORDER_STATUS_STR`               STRING,
    `ORDER_CODE`                         STRING,
    `SYS_ORDER_ID`                       STRING,
    `AD_ID`                              STRING,
    `STAT_COST`                          DOUBLE,
    `REAL_COST`                          DOUBLE,
    `STAT_COST_NO_SHUNT`                 DOUBLE,
    `REAL_COST_NO_SHUNT`                 DOUBLE,
    `BATCH_NUM`                          INT,
    `BATCH_NUM_NO_SHUNT`                 INT,
    `SESSION_NUM`                        INT,
    `UUID_OPERATOR_NAME`                 STRING,
    `UUID_CITY_NAME`                     STRING,
    `UUID_PROVINCE_NAME`                 STRING,
    `IP_PROVINCE`                        STRING,
    `IP_CITY`                            STRING,
    `VERSION`                            STRING,
    `IS_VOLCANO_AUTHORIZATION`           INT,
    `IS_PRE_FILL_PHONE`                  INT,
    `IS_UNSUBSCRIBE`                     INT,
    `REQUEST_HOUR`                       STRING,
    `AD_SITE_ID`                         STRING,
    `SYS_TAG`                            STRING,
    `AD_SITE_NAME`                       STRING,
    `CHANNEL`                            STRING,
    `CHANNEL_TYPE`                       STRING,
    `CHANNEL_NAME`                       STRING,
    `CHANNEL_TYPE_DESC`                  STRING,
    `EXT_UNIT_PRICE`                     DECIMAL(16,8),
    `STRATEGY_SET_ID`                    STRING,
    `OG_ACTION`                          STRING,
    `OG_ACTION_STR`                      STRING,
    `IS_PRODUCT_DAU`                     INT,
    `PRODUCT_DAU_TIME`                   STRING,
    `EXPOSURE_CNT`                       DECIMAL(16,8),
    `CLICK_CNT`                          DECIMAL(16,8),
    `CONVERT_CNT`                        DECIMAL(16,8),
    `EXPOSURE_CNT_NO_SHUNT`              DECIMAL(16,8),
    `CLICK_CNT_NO_SHUNT`                 DECIMAL(16,8),
    `CONVERT_CNT_NO_SHUNT`               DECIMAL(16,8),
    `MEDIA_CODE`                         STRING,
    `FIRST_PID_MEDIA_CODE`               STRING,
    `UNION_SITE`                         STRING,
    `REQUEST_TIME_STAMP`                 BIGINT,
    `ENTER_THE_PAGE_TIME_STAMP`          BIGINT,
    `LOADING_COMPLETED_TIME_STAMP`       BIGINT,
    `FILL_PHONE_TIME_STAMP`              BIGINT,
    `ISSUE_VERIFICATION_CODE_TIME_STAMP` BIGINT,
    `FILL_VERIFICATION_CODE_TIME_STAMP`  BIGINT,
    `CLICK_SUBMIT_TIME_STAMP`            BIGINT,
    `AUTO_FILL_PHONE_TIME_STAMP`         BIGINT,
    `VERIFICATION_CODE_REQUEST_TIME_STAMP` BIGINT,
    `VERIFICATION_CODE_RETURN_SUCCESS_TIME_STAMP` BIGINT,
    `PRE_FILL_PHONE_TIME_STAMP`          BIGINT,
    `EXTERNAL_TAIL_REVENUE`              DECIMAL(16,8),
    `IS_REQUEST_SDK`                     INT,
    `IS_RESPONSE_SDK`                    INT,
    `IS_POPUP_SDK`                       INT,
    `IS_CLICK_SDK`                       INT,
    `IS_AUTO_JUMP_SDK`                   INT,
    `REQUEST_SDK_TIME_STAMP`             BIGINT,
    `RESPONSE_SDK_TIME_STAMP`            BIGINT,
    `POPUP_SDK_TIME_STAMP`               BIGINT,
    `CLICK_SDK_TIME_STAMP`               BIGINT,
    `AUTO_JUMP_SDK_TIME_STAMP`           BIGINT,
    `LAST_PID_PRODUCT_CODE`              STRING,
    `LAST_PID_PRODUCT_NAME`              STRING,
    `BUSINESS_TYPE`                      STRING,
    `BUSINESS_TYPE_STR`                  STRING,
    `FIRST_PID_BUSINESS_TYPE`            STRING,
    `FIRST_PID_BUSINESS_TYPE_STR`        STRING,
    `UUID`                               STRING,
    `EXTERNAL_TAIL_ORDER_CNT`            BIGINT,
    `IS_REQUEST_POLICY_INTERFACE`        INT,
    `IS_POLICY_INTERFACE_RETURN_SUCCESS` INT,
    `IS_USER_AGREEMENT_CHECKED_MANUALLY` INT,
    `IS_USER_AGREEMENT_CHECKED_AUTO`     INT,
    `IS_USER_AGREEMENT_CHECKED_POPUP`    INT,
    `MOBILE_PRE_PHONE_TIME_STAMP`        BIGINT,
    `IS_SHOW_MOBILE_AUTH`                INT,
    `IS_SUCCESS_PRE_PHONE_MOBILE`        INT,
    `VOLCANO_AUTHORIZATION_TIME_STAMP`   BIGINT,
    `SHOW_MOBILE_AUTH_TIME_STAMP`        BIGINT,
    `IS_REQUEST_CHINA_MOBILE_ONE_CLICK_LOGIN` INT,
    `REQUEST_CHINA_MOBILE_ONE_CLICK_LOGIN_TIME_STAMP` BIGINT,
    `IS_VOLCENGINE_ONE_CLICK_LOGIN`      INT,
    `VOLCENGINE_ONE_CLICK_LOGIN_TIME_STAMP` BIGINT,
    `IS_CMCC_AUTO_CHECKED_AGREEMENT`     INT,
    `IS_VOLCANO_AUTO_CHECKED_AGREEMENT`  INT,
    `IS_DOUYIN_AUTO_CHECKED_AGREEMENT`   INT,
    `IS_MINI_PROGRAM_LOGIN`              INT,
    `IS_MINI_PROGRAM_LOGIN_TIME_STAMP`   BIGINT,
    `IS_MINI_PROGRAM_PHONE_SUCCESS`      INT,
    `IS_MINI_PROGRAM_PHONE_SUCCESS_TIME_STAMP` BIGINT,
    `ACCOUNT_OPERATE_TYPE`               STRING,
    `FIRST_PID_ACCOUNT_OPERATE_TYPE`     STRING,
    `PRODUCT_STATUS_STR`                 STRING,
    `OWNERSHIP_TYPE_STR`                 STRING,
    `INDEMNITY`                          DECIMAL(16,8),
    `INDEMNITY_NO_SHUNT`                 DECIMAL(16,8),
    `IS_DOUBLE_CONFIRMATION_POP_UP_WINDOW` INT,
    `DOUBLE_CONFIRMATION_POP_UP_WINDOW_TIME_STAMP` BIGINT,
    `IS_THIRD_CONFIRMATION_POP_UP_WINDOW` INT,
    `THIRD_CONFIRMATION_POP_UP_WINDOW_TIME_STAMP` BIGINT,
    `IS_CLICK_CONFIRM_THIRD`             INT,
    `CLICK_CONFIRM_THIRD_TIME_STAMP`     BIGINT,
    `CLICK_CONFIRM_AGAIN_TIME_STAMP`     BIGINT,
    `assistant`                          STRING,
    `first_pid_assistant`                STRING,
    `first_pid_agent`                    STRING,
    `MONEY_TREE_REVENUE`                 DECIMAL(16,8),
    `MONEY_TREE_ORDER_CNT`               BIGINT,
    `app_id`                             STRING,
    `platform`                           STRING,
    `env`                                STRING,
    `scene_id`                           STRING,
    `uniPlatform`                        STRING,
    `is_mini_program_launch`             INT,
    `is_mini_program_show`               INT,
    `mini_program_launch_duration`       INT,
    `mini_program_render_duration`       INT,
    `is_sign_success`                    INT,
    `pt_day`                             STRING
)
USING parquet
OPTIONS (
    `serialization.format` '1'
)
PARTITIONED BY (pt_day);

alter table td_dwd_iflow_level_wide_table_beta
add columns(
    `app_id`                         STRING COMMENT "小程序id",
    `platform`                       STRING COMMENT "小程序广告id",
    `env`                            STRING COMMENT "设备平台",
    `scene_id`                       STRING COMMENT "小程序环境",
    `uniPlatform`                    STRING COMMENT "小程序平台",
    `is_mini_program_launch`         INT    COMMENT "是否冷启动小程序",
    `is_mini_program_show`           INT    COMMENT "是否热启动小程序",
    `mini_program_launch_duration`   INT    COMMENT "小程序加载时间",
    `mini_program_render_duration`   INT    COMMENT "小程序渲染时间",
    `is_sign_success`                INT    COMMENT "是否签约成功"
    )

    alter table dws_iflow_wide_table_beta
add columns(
    `app_id`                         STRING COMMENT "小程序id",
    `platform`                       STRING COMMENT "小程序广告id",
    `env`                            STRING COMMENT "设备平台",
    `scene_id`                       STRING COMMENT "小程序环境",
    `uniPlatform`                    STRING COMMENT "小程序平台",
    `is_mini_program_launch`         INT    COMMENT "是否冷启动小程序",
    `is_mini_program_show`           INT    COMMENT "是否热启动小程序",
    `mini_program_launch_duration`   INT    COMMENT "小程序加载时间",
    `mini_program_render_duration`   INT    COMMENT "小程序渲染时间",
    `is_sign_success`                INT    COMMENT "是否签约成功"
    )

alter table tm_iflow_report_di_beta
add columns(
    `app_id`                         STRING COMMENT "小程序id",
    `platform`                       STRING COMMENT "小程序广告id",
    `env`                            STRING COMMENT "设备平台",
    `scene_id`                       STRING COMMENT "小程序环境",
    `uniPlatform`                    STRING COMMENT "小程序平台",
    `is_mini_program_launch`         INT    COMMENT "是否冷启动小程序",
    `is_mini_program_show`           INT    COMMENT "是否热启动小程序",
    `mini_program_launch_duration`   INT    COMMENT "小程序加载时间",
    `mini_program_render_duration`   INT    COMMENT "小程序渲染时间",
    `is_sign_success`                INT    COMMENT "是否签约成功"
    )

/* 
1.几张宽表相关的表都需要加字段
2.order相关字段逻辑
3.报表层
*/

alter table ads_bi_health_iflow_mp_splitless_link_di
add columns(
    `app_id`                                   STRING COMMENT "小程序id",
    `platform`                                 STRING COMMENT "小程序广告id",
    `env`                                      STRING COMMENT "设备平台",
    `scene_id`                                 STRING COMMENT "小程序环境",
    `uniPlatform`                              STRING COMMENT "小程序平台",

    `mini_program_launch_cnt`                  BIGINT COMMENT "小程序冷启动数",
    `mini_program_show_cnt`                    BIGINT COMMENT "小程序热启动数",
    `pull_up_authorization_cnt`                BIGINT COMMENT "小程序拉起授权数",
    `authorization_success_cnt`                BIGINT COMMENT "小程序授权成功数",
    `cache_fill_phone_number_cnt`              BIGINT COMMENT "小程序缓存填写手机号",
    `sign_success_cnt`                         BIGINT COMMENT "小程序签约成功数",

    `mini_program_launch_duration_p25`         BIGINT COMMENT "小程序请求到完全加载时间上四分位数",
    `mini_program_launch_duration_p50`         BIGINT COMMENT "小程序请求到完全加载时间中位数",
    `mini_program_launch_duration_p75`         BIGINT COMMENT "小程序请求到完全加载时间下四分位数",
    `mini_program_render_duration_p25`         BIGINT COMMENT "小程序开始渲染到完全渲染时间上四分位数",
    `mini_program_render_duration_p50`         BIGINT COMMENT "小程序开始渲染到完全渲染时间中位数",
    `mini_program_render_duration_p75`         BIGINT COMMENT "小程序开始渲染到完全渲染时间下四分位数"
    )

     sum("is_mini_program_launch").as("mini_program_launch_cnt"), // 小程序冷启动数
        sum("is_mini_program_show").as("mini_program_show_cnt"), // 小程序冷启动数
        sum("is_mini_program_login").as("pull_up_authorization_cnt"), // 拉起授权数
        sum("is_mini_program_phone_success").as("authorization_success_cnt"), // 授权成功数
        sum("is_auto_fill_phone") - sum("is_mini_program_login").as("cache_fill_phone_number_cnt"), // 缓存填写手机号数
        sum("is_sign_success").as("sign_success_cnt"), // 签约成功数
        percentile_approx(col("mini_program_launch_duration"), lit(0.25), lit(0.05)).as("mini_program_launch_duration_p25"), // 小程序加载时间上四分位数
        percentile_approx(col("mini_program_launch_duration"), lit(0.50), lit(0.05)).as("mini_program_launch_duration_p50"), // 小程序加载时间中位数
        percentile_approx(col("mini_program_launch_duration"), lit(0.75), lit(0.05)).as("mini_program_launch_duration_p75"), // 小程序加载时间下四分位数
        percentile_approx(col("mini_program_render_duration"), lit(0.25), lit(0.05)).as("mini_program_render_duration_p25"), // 小程序渲染时间上四分位数
        percentile_approx(col("mini_program_render_duration"), lit(0.50), lit(0.05)).as("mini_program_render_duration_p50"), // 小程序渲染时间中位数
        percentile_approx(col("mini_program_render_duration"), lit(0.75), lit(0.05)).as("mini_program_render_duration_p75") // 小程序渲染时间下四分位数
      )


// sql脚本

// td_page_data_source_detail_beta
alter table td_page_data_source_detail
add columns (
            app_id string COMMENT '小程序ID',
            platform string COMMENT '设备平台',
            env string COMMENT '小程序环境',
            scene_id string COMMENT '小程序广告ID',
            uniPlatform string COMMENT '小程序平台',
            extrastr string COMMENT '上报值'
    )
  
// dwd_iflow_level_middle_wide_table_beta
alter table dwd_iflow_level_middle_wide_table
add columns (
            app_id string COMMENT '小程序ID',
            platform string COMMENT '设备平台',
            env string COMMENT '小程序环境',
            scene_id string COMMENT '小程序广告ID',
            uniPlatform string COMMENT '小程序平台' ,
            is_mini_program_launch int COMMENT '是否小程序冷启动',
            is_mini_program_show int COMMENT '是否小程序热启动',
            mini_program_launch_duration int COMMENT '小程序加载时间',
            mini_program_render_duration int COMMENT '小程序渲染时间'
    )

// td_dwd_iflow_level_wide_table_beta 
alter table td_dwd_iflow_level_wide_table
add columns(
    `app_id`                         STRING COMMENT "小程序id",
    `platform`                       STRING COMMENT "小程序广告id",
    `env`                            STRING COMMENT "设备平台",
    `scene_id`                       STRING COMMENT "小程序环境",
    `uniPlatform`                    STRING COMMENT "小程序平台",
    `is_mini_program_launch`         INT    COMMENT "是否冷启动小程序",
    `is_mini_program_show`           INT    COMMENT "是否热启动小程序",
    `mini_program_launch_duration`   INT    COMMENT "小程序加载时间",
    `mini_program_render_duration`   INT    COMMENT "小程序渲染时间",
    `is_sign_success`                INT    COMMENT "是否签约成功"
    )

// dws_iflow_wide_table_beta
alter table dws_iflow_wide_table
add columns(
    `app_id`                         STRING COMMENT "小程序id",
    `platform`                       STRING COMMENT "小程序广告id",
    `env`                            STRING COMMENT "设备平台",
    `scene_id`                       STRING COMMENT "小程序环境",
    `uniPlatform`                    STRING COMMENT "小程序平台",
    `is_mini_program_launch`         INT    COMMENT "是否冷启动小程序",
    `is_mini_program_show`           INT    COMMENT "是否热启动小程序",
    `mini_program_launch_duration`   INT    COMMENT "小程序加载时间",
    `mini_program_render_duration`   INT    COMMENT "小程序渲染时间",
    `is_sign_success`                INT    COMMENT "是否签约成功"
    )

// ads_bi_health_iflow_mp_splitless_link_di

CREATE TABLE `ads_bi_health_iflow_mp_splitless_link_di` (
    `ST_TM`                               DATE COMMENT '日期',
    `IP_PROVINCE`                         STRING COMMENT 'IP省份',
    `UUID_OPERATOR_NAME`                  STRING COMMENT '手机运营商',
    `UUID_PROVINCE_NAME`                  STRING COMMENT '手机省份',
    `UUID_PROVINCE_OPERATOR`              STRING COMMENT '手机省份运营商',
    `BATCH_NUM`                           INT COMMENT '层级',
    `AD_ID`                               STRING COMMENT '计划ID',
    `SCENE_CODE`                          STRING COMMENT '场景类型数字',
    `SCENE_CODE_STR`                      STRING COMMENT '场景类型',
    `IS_SHUNT`                            STRING COMMENT '是否分流',
    `FIRST_OG_PID`                        STRING COMMENT '溯源pid',
    `LAST_OG_PID`                         STRING COMMENT 'og_pid',
    `PID`                                 STRING COMMENT 'pid',
    `PAGE_ID`                             STRING COMMENT '页面ID',
    `MEDIA_NAME`                          STRING COMMENT '媒体名称',
    `OPTIMIZER`                           STRING COMMENT '优化师',
    `ACCOUNT_ID`                          STRING COMMENT '账号ID',
    `DATA_AFFILIATION_NAME`               STRING COMMENT '账号归属',
    `PRODUCT_TYPE`                        STRING COMMENT '业务类型数字',
    `PRODUCT_TYPE_STR`                    STRING COMMENT '业务类型',
    `PRODUCT_CODE`                        STRING COMMENT '产品ID',
    `PRODUCT_NAME`                        STRING COMMENT '产品名称',
    `FIRST_PID_PRODUCT_NAME`              STRING COMMENT '溯源产品名称',
    `FIRST_PID_PRODUCT_CODE`              STRING COMMENT '溯源产品ID',
    `FIRST_PID_ACCOUNT_ID`                STRING COMMENT '溯源账号ID',
    `FIRST_PID_MEDIA_NAME`                STRING COMMENT '溯源媒体名称',
    `FIRST_PID_PRODUCT_TYPE`              STRING COMMENT '溯源业务类型数字标识',
    `FIRST_PID_OPERATOR`                  STRING COMMENT '溯源产品运营商',
    `FIRST_PID_OPTIMIZER`                 STRING COMMENT '溯源优化师',
    `FIRST_PID_DATA_AFFILIATION_NAME`     STRING COMMENT '溯源账号归属',
    `OPERATOR`                            STRING COMMENT '产品运营商',
    `REQUEST_NUM`                         BIGINT COMMENT '请求数',
    `IS_ENTER_THE_PAGE_NUM`               BIGINT COMMENT '进入页面数',
    `IS_LOADING_COMPLETED_NUM`            BIGINT COMMENT '加载完成数',
    `IS_FILL_PHONE_NUM`                   BIGINT COMMENT '填写手机号数',
    `IS_ISSUE_VERIFICATION_CODE_NUM`      BIGINT COMMENT '点击获取验证码数',
    `IS_FILL_VERIFICATION_CODE_NUM`       BIGINT COMMENT '填写验证码数',
    `IS_CLICK_SUBMIT_NUM`                 BIGINT COMMENT '点击提交数',
    `IS_SUCCESS_ORDER_NUM`                BIGINT COMMENT '下单成功数',
    `IS_SUCCESS_ORDER_NUM_ALL`            BIGINT COMMENT '总下单成功数',
    `STAT_COST`                           DECIMAL(16,8) COMMENT '账面消耗',
    `REAL_COST`                           DECIMAL(16,8) COMMENT '实际消耗',
    `INCOME`                              DECIMAL(16,8) COMMENT '收入',
    `INCOME_ALL`                          DECIMAL(16,8) COMMENT '总收入',
    `FIRST_PID_PRODUCT_TYPE_STR`          STRING COMMENT '溯源业务类型',
    `IS_AUTO_FILL_PHONE_NUM`              BIGINT COMMENT '自动填写手机号数',
    `IS_VERIFICATION_CODE_REQUEST_NUM`    BIGINT COMMENT '请求验证码接口数',
    `IS_VERIFICATION_CODE_RETURN_SUCCESS_NUM` BIGINT COMMENT '验证码接口返回成功数',
    `IS_CLICK_CONFIRM_AGAIN_NUM`          BIGINT COMMENT '点击二次确认数',
    `VERSION`                             STRING COMMENT '推荐版本',
    `VOLCANO_AUTHORIZATION_CNT`           BIGINT COMMENT '展示火山页面数',
    `PRE_FILL_PHONE_CNT`                  BIGINT COMMENT '火山预填手机号数',
    `UNSUBSCRIBE_CNT`                     BIGINT COMMENT '退订数',
    `AD_SITE_ID`                          STRING COMMENT '广告位ID',
    `AD_SITE_NAME`                        STRING COMMENT '广告位名称',
    `CHANNEL`                             STRING COMMENT '渠道ID',
    `CHANNEL_TYPE`                        STRING COMMENT '渠道类型',
    `CHANNEL_NAME`                        STRING COMMENT '渠道名称',
    `CHANNEL_TYPE_DESC`                   STRING COMMENT '渠道类型描述',
    `CHANNEL_REVENUE`                     DECIMAL(16,8) COMMENT '渠道收入',
    `REPORT_ORDER_CNT`                    BIGINT COMMENT '回传媒体下单成功数',
    `STRATEGY_SET_ID`                     STRING COMMENT '策略ID',
    `CLICK_CNT`                           BIGINT COMMENT '点击数',
    `MEDIA_EXPOSURE_CNT`                  DECIMAL(16,8) COMMENT '媒体曝光数',
    `MEDIA_CLICK_CNT`                     DECIMAL(16,8) COMMENT '媒体点击数',
    `MEDIA_CONVERT_CNT`                   DECIMAL(16,8) COMMENT '媒体转化数',
    `EXTERNAL_TAIL_REVENUE`               DECIMAL(16,8) COMMENT '九星收入',
    `EXT_UNIT_INCOME`                     DECIMAL(16,8) COMMENT '外部单位收入',
    `REQUEST_SDK_CNT`                     BIGINT COMMENT '请求SDK数',
    `RESPONSE_SDK_CNT`                    BIGINT COMMENT 'SDK响应数',
    `POPUP_SDK_CNT`                       BIGINT COMMENT 'SDK弹窗数',
    `CLICK_SDK_CNT`                       BIGINT COMMENT '点击SDK弹窗数',
    `AUTO_JUMP_SDK_CNT`                   BIGINT COMMENT 'SDK自动跳转数',
    `BUSINESS_TYPE`                       STRING COMMENT '业务类型标识',
    `BUSINESS_TYPE_STR`                   STRING COMMENT '业务类型描述',
    `FIRST_PID_BUSINESS_TYPE`             STRING COMMENT '溯源业务类型标识',
    `FIRST_PID_BUSINESS_TYPE_STR`         STRING COMMENT '溯源业务类型描述',
    `LAST_PID_PRODUCT_CODE`               STRING COMMENT '最终pid对应的产品ID',
    `LAST_PID_PRODUCT_NAME`               STRING COMMENT '最终pid对应的产品名称',
    `EXTERNAL_TAIL_ORDER_CNT`             BIGINT COMMENT '九星订单数',
    `REQUEST_POLICY_INTERFACE_CNT`        BIGINT COMMENT '请求组件策略接口数',
    `POLICY_INTERFACE_RETURN_SUCCESS_CNT` BIGINT COMMENT '组件策略接口返回成功数',
    `USER_AGREEMENT_CHECKED_MANUALLY_CNT` BIGINT COMMENT '手动勾选协议数',
    `USER_AGREEMENT_CHECKED_AUTO_CNT`     BIGINT COMMENT '自动勾选协议数',
    `USER_AGREEMENT_CHECKED_POPUP_CNT`    BIGINT COMMENT '弹窗勾选协议数',
    `SHOW_MOBILE_AUTH_CNT`                BIGINT COMMENT '展示中移页面数',
    `SUCCESS_PRE_PHONE_MOBILE_CNT`        BIGINT COMMENT '中移预填手机号数',
    `DOUBLE_CONFIRMATION_POP_UP_WINDOW_CNT` BIGINT COMMENT '二次确认弹窗数',
    `THIRD_CONFIRMATION_POP_UP_WINDOW_CNT` BIGINT COMMENT '三次确认弹窗数',
    `CLICK_CONFIRM_THIRD_CNT`             BIGINT COMMENT '点击三次确认数',
    `app_id`                              STRING COMMENT '小程序id',
    `platform`                            STRING COMMENT '设备平台',
    `env`                                 STRING COMMENT '小程序环境',
    `scene_id`                            STRING COMMENT '小程序广告ID',
    `uniPlatform`                         STRING COMMENT '小程序平台',
    `mini_program_launch_cnt`             BIGINT COMMENT '小程序冷启动数',
    `mini_program_show_cnt`               BIGINT COMMENT '小程序热启动数',
    `pull_up_authorization_cnt`           BIGINT COMMENT '小程序拉起授权数',
    `authorization_success_cnt`           BIGINT COMMENT '小程序授权成功数',
    `cache_fill_phone_number_cnt`         BIGINT COMMENT '小程序缓存填写手机号',
    `sign_success_cnt`                    BIGINT COMMENT '小程序签约成功数',
    `mini_program_launch_duration_p25`    BIGINT COMMENT '小程序请求到完全加载时间上四分位数',
    `mini_program_launch_duration_p50`    BIGINT COMMENT '小程序请求到完全加载时间中位数',
    `mini_program_launch_duration_p75`    BIGINT COMMENT '小程序请求到完全加载时间下四分位数',
    `mini_program_render_duration_p25`    BIGINT COMMENT '小程序开始渲染到完全渲染时间上四分位数',
    `mini_program_render_duration_p50`    BIGINT COMMENT '小程序开始渲染到完全渲染时间中位数',
    `mini_program_render_duration_p75`    BIGINT COMMENT '小程序开始渲染到完全渲染时间下四分位数',
    `pt_day`                              STRING COMMENT '分区日期'
)
USING parquet
OPTIONS (
    `serialization.format` '1'
)
PARTITIONED BY (pt_day);

// 北极星

CREATE TABLE `finebi_report`.`ads_bi_health_iflow_mp_splitless_link_di` (
    `ST_TM`                               DATE COMMENT '日期',
    `IP_PROVINCE`                         VARCHAR(64) COMMENT 'IP省份',
    `UUID_OPERATOR_NAME`                  VARCHAR(64) COMMENT '手机运营商',
    `UUID_PROVINCE_NAME`                  VARCHAR(64) COMMENT '手机省份',
    `UUID_PROVINCE_OPERATOR`              VARCHAR(64) COMMENT '手机省份运营商',
    `BATCH_NUM`                           BIGINT COMMENT '层级',
    `AD_ID`                               VARCHAR(64) COMMENT '计划ID',
    `SCENE_CODE`                          VARCHAR(64) COMMENT '场景类型数字',
    `SCENE_CODE_STR`                      VARCHAR(64) COMMENT '场景类型',
    `IS_SHUNT`                            VARCHAR(64) COMMENT '是否分流',
    `FIRST_OG_PID`                        VARCHAR(64) COMMENT '溯源pid',
    `LAST_OG_PID`                         VARCHAR(64) COMMENT 'og_pid',
    `PID`                                 VARCHAR(64) COMMENT 'pid',
    `PAGE_ID`                             VARCHAR(64) COMMENT '页面ID',
    `MEDIA_NAME`                          VARCHAR(64) COMMENT '媒体名称',
    `OPTIMIZER`                           VARCHAR(64) COMMENT '优化师',
    `ACCOUNT_ID`                          VARCHAR(64) COMMENT '账号ID',
    `DATA_AFFILIATION_NAME`               VARCHAR(64) COMMENT '账号归属',
    `PRODUCT_TYPE`                        VARCHAR(64) COMMENT '业务类型数字',
    `PRODUCT_TYPE_STR`                    VARCHAR(64) COMMENT '业务类型',
    `PRODUCT_CODE`                        VARCHAR(64) COMMENT '产品ID',
    `PRODUCT_NAME`                        VARCHAR(64) COMMENT '产品名称',
    `FIRST_PID_PRODUCT_NAME`              VARCHAR(64) COMMENT '溯源产品名称',
    `FIRST_PID_PRODUCT_CODE`              VARCHAR(64) COMMENT '溯源产品ID',
    `FIRST_PID_ACCOUNT_ID`                VARCHAR(64) COMMENT '溯源账号ID',
    `FIRST_PID_MEDIA_NAME`                VARCHAR(64) COMMENT '溯源媒体名称',
    `FIRST_PID_PRODUCT_TYPE`              VARCHAR(64) COMMENT '溯源业务类型数字标识',
    `FIRST_PID_OPERATOR`                  VARCHAR(64) COMMENT '溯源产品运营商',
    `FIRST_PID_OPTIMIZER`                 VARCHAR(64) COMMENT '溯源优化师',
    `FIRST_PID_DATA_AFFILIATION_NAME`     VARCHAR(64) COMMENT '溯源账号归属',
    `OPERATOR`                            VARCHAR(64) COMMENT '产品运营商',
    `REQUEST_NUM`                         BIGINT COMMENT '请求数',
    `IS_ENTER_THE_PAGE_NUM`               BIGINT COMMENT '进入页面数',
    `IS_LOADING_COMPLETED_NUM`            BIGINT COMMENT '加载完成数',
    `IS_FILL_PHONE_NUM`                   BIGINT COMMENT '填写手机号数',
    `IS_ISSUE_VERIFICATION_CODE_NUM`      BIGINT COMMENT '点击获取验证码数',
    `IS_FILL_VERIFICATION_CODE_NUM`       BIGINT COMMENT '填写验证码数',
    `IS_CLICK_SUBMIT_NUM`                 BIGINT COMMENT '点击提交数',
    `IS_SUCCESS_ORDER_NUM`                BIGINT COMMENT '下单成功数',
    `IS_SUCCESS_ORDER_NUM_ALL`            BIGINT COMMENT '总下单成功数',
    `STAT_COST`                           DECIMAL(16,8) COMMENT '账面消耗',
    `REAL_COST`                           DECIMAL(16,8) COMMENT '实际消耗',
    `INCOME`                              DECIMAL(16,8) COMMENT '收入',
    `INCOME_ALL`                          DECIMAL(16,8) COMMENT '总收入',
    `FIRST_PID_PRODUCT_TYPE_STR`          VARCHAR(64) COMMENT '溯源业务类型',
    `IS_AUTO_FILL_PHONE_NUM`              BIGINT COMMENT '自动填写手机号数',
    `IS_VERIFICATION_CODE_REQUEST_NUM`    BIGINT COMMENT '请求验证码接口数',
    `IS_VERIFICATION_CODE_RETURN_SUCCESS_NUM` BIGINT COMMENT '验证码接口返回成功数',
    `IS_CLICK_CONFIRM_AGAIN_NUM`          BIGINT COMMENT '点击二次确认数',
    `VERSION`                             VARCHAR(64) COMMENT '推荐版本',
    `VOLCANO_AUTHORIZATION_CNT`           BIGINT COMMENT '展示火山页面数',
    `PRE_FILL_PHONE_CNT`                  BIGINT COMMENT '火山预填手机号数',
    `UNSUBSCRIBE_CNT`                     BIGINT COMMENT '退订数',
    `AD_SITE_ID`                          VARCHAR(64) COMMENT '广告位ID',
    `AD_SITE_NAME`                        VARCHAR(64) COMMENT '广告位名称',
    `CHANNEL`                             VARCHAR(64) COMMENT '渠道ID',
    `CHANNEL_TYPE`                        VARCHAR(64) COMMENT '渠道类型',
    `CHANNEL_NAME`                        VARCHAR(64) COMMENT '渠道名称',
    `CHANNEL_TYPE_DESC`                   VARCHAR(64) COMMENT '渠道类型描述',
    `CHANNEL_REVENUE`                     DECIMAL(16,8) COMMENT '渠道收入',
    `REPORT_ORDER_CNT`                    BIGINT COMMENT '回传媒体下单成功数',
    `STRATEGY_SET_ID`                     VARCHAR(64) COMMENT '策略ID',
    `CLICK_CNT`                           BIGINT COMMENT '点击数',
    `MEDIA_EXPOSURE_CNT`                  DECIMAL(16,8) COMMENT '媒体曝光数',
    `MEDIA_CLICK_CNT`                     DECIMAL(16,8) COMMENT '媒体点击数',
    `MEDIA_CONVERT_CNT`                   DECIMAL(16,8) COMMENT '媒体转化数',
    `EXTERNAL_TAIL_REVENUE`               DECIMAL(16,8) COMMENT '九星收入',
    `EXT_UNIT_INCOME`                     DECIMAL(16,8) COMMENT '外部单位收入',
    `REQUEST_SDK_CNT`                     BIGINT COMMENT '请求SDK数',
    `RESPONSE_SDK_CNT`                    BIGINT COMMENT 'SDK响应数',
    `POPUP_SDK_CNT`                       BIGINT COMMENT 'SDK弹窗数',
    `CLICK_SDK_CNT`                       BIGINT COMMENT '点击SDK弹窗数',
    `AUTO_JUMP_SDK_CNT`                   BIGINT COMMENT 'SDK自动跳转数',
    `BUSINESS_TYPE`                       VARCHAR(64) COMMENT '业务类型标识',
    `BUSINESS_TYPE_STR`                   VARCHAR(64) COMMENT '业务类型描述',
    `FIRST_PID_BUSINESS_TYPE`             VARCHAR(64) COMMENT '溯源业务类型标识',
    `FIRST_PID_BUSINESS_TYPE_STR`         VARCHAR(64) COMMENT '溯源业务类型描述',
    `LAST_PID_PRODUCT_CODE`               VARCHAR(64) COMMENT '最终pid对应的产品ID',
    `LAST_PID_PRODUCT_NAME`               VARCHAR(64) COMMENT '最终pid对应的产品名称',
    `EXTERNAL_TAIL_ORDER_CNT`             BIGINT COMMENT '九星订单数',
    `REQUEST_POLICY_INTERFACE_CNT`        BIGINT COMMENT '请求组件策略接口数',
    `POLICY_INTERFACE_RETURN_SUCCESS_CNT` BIGINT COMMENT '组件策略接口返回成功数',
    `USER_AGREEMENT_CHECKED_MANUALLY_CNT` BIGINT COMMENT '手动勾选协议数',
    `USER_AGREEMENT_CHECKED_AUTO_CNT`     BIGINT COMMENT '自动勾选协议数',
    `USER_AGREEMENT_CHECKED_POPUP_CNT`    BIGINT COMMENT '弹窗勾选协议数',
    `SHOW_MOBILE_AUTH_CNT`                BIGINT COMMENT '展示中移页面数',
    `SUCCESS_PRE_PHONE_MOBILE_CNT`        BIGINT COMMENT '中移预填手机号数',
    `DOUBLE_CONFIRMATION_POP_UP_WINDOW_CNT` BIGINT COMMENT '二次确认弹窗数',
    `THIRD_CONFIRMATION_POP_UP_WINDOW_CNT` BIGINT COMMENT '三次确认弹窗数',
    `CLICK_CONFIRM_THIRD_CNT`             BIGINT COMMENT '点击三次确认数',
    `app_id`                              VARCHAR(64) COMMENT '小程序id',
    `platform`                            VARCHAR(64) COMMENT '设备平台',
    `env`                                 VARCHAR(64) COMMENT '小程序环境',
    `scene_id`                            VARCHAR(64) COMMENT '小程序广告ID',
    `uniPlatform`                         VARCHAR(64) COMMENT '小程序平台',
    `mini_program_launch_cnt`             BIGINT COMMENT '小程序冷启动数',
    `mini_program_show_cnt`               BIGINT COMMENT '小程序热启动数',
    `pull_up_authorization_cnt`           BIGINT COMMENT '小程序拉起授权数',
    `authorization_success_cnt`           BIGINT COMMENT '小程序授权成功数',
    `cache_fill_phone_number_cnt`         BIGINT COMMENT '小程序缓存填写手机号',
    `sign_success_cnt`                    BIGINT COMMENT '小程序签约成功数',
    `mini_program_launch_duration_p25`    BIGINT COMMENT '小程序请求到完全加载时间上四分位数',
    `mini_program_launch_duration_p50`    BIGINT COMMENT '小程序请求到完全加载时间中位数',
    `mini_program_launch_duration_p75`    BIGINT COMMENT '小程序请求到完全加载时间下四分位数',
    `mini_program_render_duration_p25`    BIGINT COMMENT '小程序开始渲染到完全渲染时间上四分位数',
    `mini_program_render_duration_p50`    BIGINT COMMENT '小程序开始渲染到完全渲染时间中位数',
    `mini_program_render_duration_p75`    BIGINT COMMENT '小程序开始渲染到完全渲染时间下四分位数',
    INDEX idx_st_tm(st_tm)
)

https://gz-junbo.feishu.cn/wiki/W8XZwfl8viSkL6kr2KrcYjhEnRg?fromScene=spaceOverview#share-Yc98d6We9oUTapxJJEOctQ46nMc





                                                                                      


val df = dfWithDuration
      .groupBy("st_tm", "scene_code", "ad_id", "scene_code_str", "junbo_pv_id", "click_id", "page_id", "pid",
       "first_og_pid", "last_og_pid", "og_pid_all", "batch_num", "session_num", "time_diff", "request_time", "uuid", "ip", "llh_id", "sys_tag"
        , "strategy_set_id", "iflow_ad_version", "og_action", "og_action_str", "union_site", "adv_id" ,"app_id", "platform", "env", "scene_id", "uniPlatform")

       ( "st_tm", "scene_code", "scene_code_str", "junbo_pv_id", "click_id", "page_id", "pid", "first_og_pid", "last_og_pid", "og_pid_all", "type", "request_time", "time_diff", "ad_id", "uuid", "ip", "batch_num", "session_num", "llh_id", "sys_tag"
        , "strategy_set_id", "iflow_ad_version", "og_action", "og_action_str", "union_site", "adv_id", "page_time"
        ,"app_id", "platform", "env", "scene_id", "uniPlatform",)