/*
删除的维度：
product_name
product_code
order_channel
省、市、区
新增：
clue_source



*/
CREATE TABLE `ads_bi_broadband_private_message_channel_clue_di` (
    `st_tm`                  string  COMMENT '日期',
    `business_type`          string  COMMENT '业务类型',
    `media_name`    string  COMMENT '媒体名称',
    `clue_source`            string  COMMENT '来源标识',
    `operate_user_name`      string  COMMENT '导购人员',
    `account_id`       string  COMMENT '账号ID',
    `pid`                    string  COMMENT 'PID',
    `og_product_code`        string  COMMENT '投放产品编码',
    `og_product_name`        string  COMMENT '投放产品名称',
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
    `real_cost`     decimal(16,8)  COMMENT '实际消耗'
) PARTITIONED BY (
    `pt_day` string COMMENT '分区日期'
) ROW FORMAT SERDE 'org.apache.hadoop.hive.ql.io.parquet.serde.ParquetHiveSerDe'
WITH SERDEPROPERTIES (
    'serialization.format' = '1'
) STORED AS 
    INPUTFORMAT 'org.apache.hadoop.hive.ql.io.parquet.MapredParquetInputFormat'
    OUTPUTFORMAT 'org.apache.hadoop.hive.ql.io.parquet.MapredParquetOutputFormat'
TBLPROPERTIES (
    'bucketing_version' = '2',
    'transient_lastDdlTime' = '1758707711'
);

tidb 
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



线索宽表(云下)
ALTER TABLE dws_private_message_channel_di
ADD COLUMNS (
  og_product_code string COMMENT '溯源产品编码',
  og_product_name string COMMENT '溯源产品名称',
  uu_id string COMMENT '联系号码',
  open_talk_status string COMMENT '活跃状态',
  add_v_status string COMMENT '加微状态',
  operate_name string COMMENT '联系号码-运营商',
  province_name string COMMENT '联系号码-省',
  city_name string COMMENT '联系号码-市',
  is_following int COMMENT '是否跟进中'
);
线索宽表(云上)
ALTER TABLE dws.dws_private_message_channel_di
ADD COLUMNS (
  og_product_code string COMMENT '溯源产品编码',
  og_product_name string COMMENT '溯源产品名称',
  uu_id string COMMENT '联系号码',
  open_talk_status string COMMENT '活跃状态',
  add_v_status string COMMENT '加微状态',
  operate_name string COMMENT '联系号码-运营商',
  province_name string COMMENT '联系号码-省',
  city_name string COMMENT '联系号码-市',
  is_following int COMMENT '是否跟进中'
);
https://git.gzjunbo.net/mawl/dw-scope-salecard.git


,12596,12502,12513,12608,12631,12514,12511,12536,12519,12541,12538,12500,12515,12540,12565,12537,12609,12521,12544,12638,12528


宽表：
云上
ALTER TABLE dws.dws_private_message_channel_di_beta ADD COLUMNS (
unordered_reason string comment "未下单原因"
)
云下
ALTER TABLE dws_private_message_channel_di ADD COLUMNS (
unordered_reason string comment "未下单原因"
)
报表：
云下
alter table `ads_bi_broadband_private_message_channel_clue_di_beta`
add columns (
    `clue_province` string COMMENT '线索省份',
    `clue_city` string COMMENT '线索城市',
    `unordered_reason` string COMMENT '未下单原因',
    `following_install_subsidy_total` decimal(16,8) COMMENT '跟进中安装补贴',
    `following_charge_subsidy_total` decimal(16,8) COMMENT '跟进中话费补贴',
    `indemnity_amt` decimal(16,8) COMMENT '赔付金额',
    `media_exposure_cnt` bigint COMMENT '媒体曝光',
    `media_click_cnt` bigint COMMENT '媒体点击',
    `media_convert_cnt` bigint COMMENT '媒体转化'
)
tidb：
alter table `finebi_report`.`ads_bi_broadband_private_message_channel_clue_di`
add column (
    `clue_province` varchar(64) COMMENT '线索省份',
    `clue_city` varchar(64) COMMENT '线索城市',
    `unordered_reason` varchar(64) COMMENT '未下单原因',
    `following_install_subsidy_total` decimal(16,8) COMMENT '跟进中安装补贴',
    `following_charge_subsidy_total` decimal(16,8) COMMENT '跟进中话费补贴',
    `indemnity_amt` decimal(16,8) COMMENT '赔付金额',
    `media_exposure_cnt` bigint COMMENT '媒体曝光',
    `media_click_cnt` bigint COMMENT '媒体点击',
    `media_convert_cnt` bigint COMMENT '媒体转化'
)

alter table ads_bi_broadband_private_message_channel_clue_di
add columns
(
    `vendor_user_name` STRING COMMENT '外部跟进人',
    `following_income` decimal(16,8) COMMENT '跟进中收入'
)


alter table `finebi_report`.`ads_bi_broadband_private_message_channel_clue_di`
add column
(
    `vendor_user_name` STRING COMMENT '外部跟进人',
    `following_income` decimal(16,8) COMMENT '跟进中收入'
)


alter table finebi_report.ads_bi_broadband_private_message_channel_clue_di
add column (
    follow_time timestamp comment '分配时间'
)