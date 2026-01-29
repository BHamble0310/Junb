
DROP TABLE  `finebi_report`.`ads_bi_broadband_private_message_channel_order_di`；

CREATE TABLE  `finebi_report`.`ads_bi_broadband_private_message_channel_order_di` (
    st_tm                               date                 COMMENT '订单创建日期',
    account_id                          varchar(100)         COMMENT '账号ID',
    business_type                       varchar(100)         COMMENT '业务类型',
    media_name                          varchar(100)         COMMENT '媒体名称',
    clue_source                         varchar(100)         COMMENT '来源标识',
    order_channel                       varchar(100)         COMMENT '下单渠道',
    follow_user_chinese_name            varchar(100)         COMMENT '跟进人',
    pid                                 varchar(100)         COMMENT '投放PID',
    og_product_name                     varchar(100)         COMMENT '投放产品名称',
    og_product_code                     varchar(100)         COMMENT '投放产品编码',
    product_name                        varchar(100)         COMMENT '报装产品名称',
    product_code                        varchar(100)         COMMENT '报装产品编码',
    brand                               varchar(100)         COMMENT '报装产品运营商',
    un_finish_reason                    varchar(100)         COMMENT '未竣工原因',
    install_province                    varchar(100)         COMMENT '报装省份',
    install_city                        varchar(100)         COMMENT '报装城市',
    order_cnt                           bigint               COMMENT '订单数',
    new_user_order_cnt                  bigint               COMMENT '新用户订单数',
    old_user_order_cnt                  bigint               COMMENT '老用户订单数',
    completed_cnt                       bigint               COMMENT '竣工数',
    following_cnt                       bigint               COMMENT '跟进中数',
    install_subsidy_total               decimal(16, 8)       COMMENT '安装补贴',
    following_install_subsidy_total     decimal(16, 8)       COMMENT '跟进中安装补贴',
    charge_subsidy_total                decimal(16, 8)       COMMENT '话费补贴',
    following_charge_subsidy_total      decimal(16, 8)       COMMENT '跟进中话费补贴',
    income                              decimal(16, 8)       COMMENT '收入',
    following_income                    decimal(16, 8)       COMMENT '跟进中收入',
    stat_cost                           decimal(16, 8)       COMMENT '账面消耗',
    real_cost                           decimal(16, 8)       COMMENT '实际消耗',
    indemnity_amt                       decimal(16, 8)       COMMENT '赔付金额',
    media_exposure_cnt                  bigint               COMMENT '媒体曝光',
    media_click_cnt                     bigint               COMMENT '媒体点击',
    media_convert_cnt                   bigint               COMMENT '媒体转化',
     INDEX IDX_ST_TM (ST_TM)
);



CREATE TABLE `ads_bi_broadband_private_message_channel_clue_di` (
    `st_tm`                            date           COMMENT '日期',
    `business_type`                    string         COMMENT '业务类型',
    `media_name`                       string         COMMENT '媒体名称',
    `clue_source`                      string         COMMENT '来源标识',
    `operate_user_name`                string         COMMENT '导购人员',
    `account_id`                       string         COMMENT '账号ID',
    `pid`                              string         COMMENT 'PID',
    `og_product_code`                  string         COMMENT '投放产品编码',
    `og_product_name`                  string         COMMENT '投放产品名称',
    `add_v_cnt`                        bigint         COMMENT '加微数',
    `order_cnt`                        bigint         COMMENT '下单数',
    `clue_cnt`                         bigint         COMMENT '线索数',
    `open_talk_cnt`                    bigint         COMMENT '开口数',
    `completed_cnt`                    bigint         COMMENT '竣工数',
    `following_cnt`                    bigint         COMMENT '跟进中数',
    `install_subsidy_total`            decimal(16, 8) COMMENT '安装补贴',
    `charge_subsidy_total`             decimal(16, 8) COMMENT '话费补贴',
    `income`                           decimal(16, 8) COMMENT '收入',
    `stat_cost`                        decimal(16, 8) COMMENT '账面消耗',
    `real_cost`                        decimal(16, 8) COMMENT '实际消耗',
    `clue_province`                    string         COMMENT '线索省份',
    `clue_city`                        string         COMMENT '线索城市',
    `unordered_reason`                 string         COMMENT '未下单原因',
    `following_install_subsidy_total`  decimal(16, 8) COMMENT '跟进中安装补贴',
    `following_charge_subsidy_total`   decimal(16, 8) COMMENT '跟进中话费补贴',
    `indemnity_amt`                    decimal(16, 8) COMMENT '赔付金额',
    `media_exposure_cnt`               double         COMMENT '媒体曝光',
    `media_click_cnt`                  double         COMMENT '媒体点击',
    `media_convert_cnt`                double         COMMENT '媒体转化',
    `vendor_user_name`                 string         COMMENT '外部跟进人',
    `following_income`                 decimal(16, 8) COMMENT '跟进中收入',
    `follow_time`                      string      COMMENT '分配时间'
)
COMMENT '私域线索营收表'
PARTITIONED BY (
    `pt_day` string COMMENT '分区日期'
)

CREATE TABLE `ads_bi_broadband_private_message_channel_order_di` (
    `st_tm`                          string         COMMENT '订单创建日期',
    `account_id`                     string         COMMENT '账号ID',
    `business_type`                  string         COMMENT '业务类型',
    `media_name`                     string         COMMENT '媒体名称',
    `clue_source`                    string         COMMENT '来源标识',
    `order_channel`                  string         COMMENT '下单渠道',
    `follow_user_chinese_name`       string         COMMENT '跟进人',
    `pid`                            string         COMMENT '投放PID',
    `og_product_name`                string         COMMENT '投放产品名称',
    `og_product_code`                string         COMMENT '投放产品编码',
    `product_name`                   string         COMMENT '报装产品名称',
    `product_code`                   string         COMMENT '报装产品编码',
    `brand`                          string         COMMENT '报装产品运营商',
    `un_finish_reason`               string         COMMENT '未竣工原因',
    `install_province`               string         COMMENT '报装省份',
    `install_city`                   string         COMMENT '报装城市',
    `order_cnt`                      bigint         COMMENT '订单数',
    `new_user_order_cnt`             bigint         COMMENT '新用户订单数',
    `old_user_order_cnt`             bigint         COMMENT '老用户订单数',
    `completed_cnt`                  bigint         COMMENT '竣工数',
    `following_cnt`                  bigint         COMMENT '跟进中数',
    `install_subsidy_total`          decimal(16, 8) COMMENT '安装补贴',
    `following_install_subsidy_total` decimal(16, 8) COMMENT '跟进中安装补贴',
    `charge_subsidy_total`           decimal(16, 8) COMMENT '话费补贴',
    `following_charge_subsidy_total` decimal(16, 8) COMMENT '跟进中话费补贴',
    `income`                         decimal(16, 8) COMMENT '收入',
    `following_income`               decimal(16, 8) COMMENT '跟进中收入',
    `stat_cost`                      decimal(16, 8) COMMENT '账面消耗',
    `real_cost`                      decimal(16, 8) COMMENT '实际消耗',
    `indemnity_amt`                  decimal(16, 8) COMMENT '赔付金额',
    `media_exposure_cnt`             double         COMMENT '媒体曝光',
    `media_click_cnt`                double         COMMENT '媒体点击',
    `media_convert_cnt`              double         COMMENT '媒体转化'
)
COMMENT '私域订单营收表'
PARTITIONED BY (
    `pt_day` string COMMENT '分区字段'
)


ALTER TABLE `finebi_report`.`ads_bi_broadband_private_message_channel_order_di`
MODIFY COLUMN media_exposure_cnt DOUBLE COMMENT '媒体曝光',
MODIFY COLUMN media_click_cnt DOUBLE COMMENT '媒体点击',
MODIFY COLUMN media_convert_cnt DOUBLE COMMENT '媒体转化';

ALTER TABLE `finebi_report`.`ads_bi_broadband_private_message_channel_clue_di`
MODIFY COLUMN follow_time varchar(64) COMMENT '分配时间';