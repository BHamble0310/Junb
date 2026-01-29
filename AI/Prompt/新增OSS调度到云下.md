CREATE TABLE ads.ads_bi_finance_profit_attribution_result_di (
    st_tm                                  DATE,
    media_name                             STRING,
    og_inventory                           STRING,
    optimizer                              STRING,
    nfs                                    STRING,
    age_range                              STRING,
    base_period_date                       STRING,
    report_period_date                     STRING,
    date_mode                              STRING,
    variable_name                          STRING,
    base_period_value                      DECIMAL(16,8),
    report_period_value                    DECIMAL(16,8),
    variable_self_change_rate_pct          DECIMAL(16,8),
    exact_contribution_to_gp_change        DECIMAL(16,8),
    exact_contribution_ratio_to_gp_change_pct DECIMAL(16,8),
    pt_day                                 STRING COMMENT '分区时间'
)
USING orc
PARTITIONED BY (pt_day)
TBLPROPERTIES (
    'bucketing_version'     = '2',
    'last_modified_time'    = '1767952569',
    'transient_lastDdlTime' = '1767952569'
);





  CREATE TABLE `finebi_report`.`ads_bi_broadband_private_message_channel_clue_di` (
    `st_tm`                  DATE  COMMENT '日期',
    `business_type`          VARCHAR(64)  COMMENT '业务类型',
    `media_name`    VARCHAR(64)  COMMENT '媒体名称',
    `clue_source`            VARCHAR(64)  COMMENT '来源标识',
    `operate_user_name`      VARCHAR(64)  COMMENT '导购人员',
    `account_id`       VARCHAR(64)  COMMENT '账号ID',
    `pid`                    VARCHAR(64)  COMMENT 'PID',
    `og_product_code`        VARCHAR(64)  COMMENT '投放产品编码',
    `og_product_name`        VARCHAR(64)  COMMENT '投放产品名称',
    `add_v_cnt`              bigint  COMMENT '加微数',
    `order_cnt`              bigint  COMMENT '下单数',
    `clue_cnt`               bigint  COMMENT '线索数',
    `open_talk_cnt`          bigint  COMMENT '开口数',
    `completed_cnt`          bigint  COMMENT '竣工数',
    `following_cnt`          bigint  COMMENT '跟进中数',
    `install_subsidy_total`  decimal(16,8)  COMMENT '安装补贴',
    `charge_subsidy_total`   decimal(16,8)  COMMENT '话费补贴',
    `income`                 decimal(16,8)  COMMENT '收入',
    `stat_cost`            decimal(16,8)  COMMENT '账面消耗',
    `real_cost`     decimal(16,8)  COMMENT '实际消耗',
    INDEX idx_st_tm(st_tm)
)

CREATE TABLE ads.ads_bi_finance_profit_attribution_result_di (
    `st_tm`                                  DATE COMMENT '统计时间',
    `media_name`                             STRING COMMENT '媒体名称',
    `og_inventory`                           STRING COMMENT '溯源版位',
    `optimizer`                              STRING COMMENT '优化师',
    `age_range`                              STRING COMMENT '年龄范围',
    `base_period_date`                       STRING COMMENT '基准期日期',
    `report_period_date`                     STRING COMMENT '报告期日期',
    `date_mode`                              STRING COMMENT '日期模式',
    `variable_name`                          STRING COMMENT '变量名称',
    `base_period_value`                      DECIMAL(16,8) COMMENT '基准期值',
    `report_period_value`                    DECIMAL(16,8) COMMENT '报告期值',
    `variable_self_change_rate_pct`          DECIMAL(16,8) COMMENT '变量自身变化率（百分比）',
    `exact_contribution_to_gp_change`        DECIMAL(16,8) COMMENT '对GP变化的精确贡献',
    `exact_contribution_ratio_to_gp_change_pct` DECIMAL(16,8) COMMENT '对GP变化的精确贡献比率（百分比）',
    `pt_day`                                 STRING COMMENT '分区时间'
);
CREATE TABLE `finebi_report`.`ads_bi_finance_profit_attribution_result_di` (
    `st_tm`                                  DATE COMMENT '统计时间',
    `media_name`                             VARCHAR(255) COMMENT '媒体名称',
    `og_inventory`                           VARCHAR(255) COMMENT '溯源版位',
    `optimizer`                              VARCHAR(255) COMMENT '优化师',
    `age_range`                              VARCHAR(255) COMMENT '年龄范围',
    `base_period_date`                       VARCHAR(255) COMMENT '基准期日期',
    `report_period_date`                     VARCHAR(255) COMMENT '报告期日期',
    `date_mode`                              VARCHAR(255) COMMENT '日期模式',
    `variable_name`                          VARCHAR(255) COMMENT '变量名称',
    `base_period_value`                      DECIMAL(16,8) COMMENT '基准期值',
    `report_period_value`                    DECIMAL(16,8) COMMENT '报告期值',
    `variable_self_change_rate_pct`          DECIMAL(16,8) COMMENT '变量自身变化率（百分比）',
    `exact_contribution_to_gp_change`        DECIMAL(16,8) COMMENT '对GP变化的精确贡献',
    `exact_contribution_ratio_to_gp_change_pct` DECIMAL(16,8) COMMENT '对GP变化的精确贡献比率（百分比）',
INDEX idx_st_tm(st_tm)
) COMMENT='保险毛利归因分析表'