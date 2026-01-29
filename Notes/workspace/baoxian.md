全业务宽表：
服务器时间	beacon_page_data_source	time	
用户行为时间	beacon_page_data_source	page_time	
用户唯一id	beacon_page_data_source	解析url中junbo_pv_id	
点击id	beacon_page_data_source	解析url中click_id	
页面id	beacon_page_data_source	解析url中页面ID	
pid	beacon_page_data_source	解析url中pid	
溯源pid	beacon_page_data_source	解析url中ogpid第一个	
解析url里面最后一个ogPid	beacon_page_data_source	解析url中ogpid最后一个	
解析url里面全部的ogPid	beacon_page_data_source	解析url中ogpid	
行为类型	beacon_page_data_source	type	
计划id	beacon_page_data_source	解析url中计划id	
解析url里面的解密param,场景类型	beacon_page_data_source	SCENE_CODE	
场景类型对应的枚举页面返回:scene_code=1001,下单失败:scene_code=1200,验证码下发失败:scene_code=1100,空白页直投:scene_code=1000	beacon_page_data_source	SCENE_CODE_STR	
解析url里面的解密param	beacon_page_data_source	PARAM	
page_time对应的时间戳转成yyyy-MM-dd HH:mm:ss	beacon_page_data_source	page_time_str	
UUID	beacon_page_data_source	UUID	
IP地址	beacon_page_data_source	PAGE_IP	
用户UA	beacon_page_data_source	PAGE_UA	
广告位ID	beacon_page_data_source	LLH_ID	
系统标签,I流量或者是非I流量	beacon_page_data_source	SYS_TAG	
策略ID	beacon_page_data_source	STRATEGY_SET_ID	
推荐值版本	beacon_page_data_source	IFLOW_AD_VERSION	
跳转类型	beacon_page_data_source	OG_ACTION	
跳转类型映射	beacon_page_data_source	OG_ACTION_STR	
媒体版位	beacon_page_data_source	UNION_SITE	
媒体账号ID	beacon_page_data_source	ADV_ID	
小程序ID	beacon_page_data_source	app_id	
设备平台	beacon_page_data_source	platform	
小程序环境	beacon_page_data_source	env	
小程序广告ID	beacon_page_data_source	scene_id	
小程序平台	beacon_page_data_source	uniPlatform	
上报值	beacon_page_data_source	extrastr	
溯源业务类型	ds1152_product	通过first_pid_product_code关联【product】product_code获取product_type	
业务类型	ds1152_product	pid关联【channel_info】的channel获取product_code关联【ds1152_product】的product_id 获取product_type（如关联不上则product_code关联【ds81707_insurance_product】的product_id 获取type）	
溯源产品归属	ds1152_product	pid关联【channel_info】的channel 获取product_code关联【ds1152_product】获取business_type	
产品归属	ds1152_product	pid关联【channel_info】的channel 获取product_code关联【ds1152_product】product_code获取business_type	
溯源媒体名称	td_channel_info_wide_table	溯源pid关联【channel_info】channel获取media_name	
媒体名称	td_channel_info_wide_table	pid关联【channel_info】channel获取media_name	
溯源账号ID	td_channel_info_wide_table	ogpid关联【td_channel_info_wide_table】channel获取account_id	
账号ID	td_channel_info_wide_table	pid关联【td_channel_info_wide_table】channel获取account_id	
溯源优化师	td_me_optimizer_f	溯源pid关联【channel_info】channel获取account_id,再create_time+account_id关联【optimizer】st_tm+account_id获取optimizer	
优化师	td_me_optimizer_f	pid关联【channel_info】channel获取account_id,再create_time+account_id关联【optimizer】st_tm+account_id获取optimizer	
溯源运营助理	tm_pub_media_account_nf	ogpid关联【channel_info】channel获取account_id,再account_id关联【account_nf】account_id获取assistant	
运营助理	tm_pub_media_account_nf	pid关联【channel_info】channel获取account_id,再account_id关联【account_nf】account_id获取assistant	
溯源产品名称	td_channel_info_wide_table	溯源pid关联【channel_info】channel获取product_name	
溯源产品编码	td_channel_info_wide_table	溯源pid关联【channel_info】channel获取product_code	
产品名称	td_channel_info_wide_table	pid关联【channel_info】channel获取product_name	
产品编码	td_channel_info_wide_table	pid关联【channel_info】channel获取product_code	
溯源数据归属	tm_pub_media_account_nf	溯源pid关联【channel_info】channel获取account_id,再account_id关联【account_nf】account_id获取data_affiliation_name	
数据归属	tm_pub_media_account_nf	pid关联【channel_info】channel获取account_id,再account_id关联【account_nf】account_id获取data_affiliation_name	
溯源产品运营商	ds1152_product	溯源pid关联【channel_info】channel获取product_code,再product_code关联【ds1152_product】product_code获取uppder_operator_name	
产品运营商	ds1152_product	pid关联【channel_info】channel获取product_code,再product_code关联【ds1152_product】product_code获取uppder_operator_name	
页面类型	beacon_page_data_source	pageType	

落地页漏斗报表
日期	pt_day
溯源业务类型	溯源pid关联【channel_info】channel获取product_code,再product_code关联【ds1152_product】的product_id 获取product_type   （如关联不上则product_code关联【ds81707_insurance_product】的product_id 获取type）
业务类型	截取url的pid关联【channel_info】channel获取product_code,再product_code关联【ds1152_product】的product_id 获取product_type   （如关联不上则product_code关联【ds81707_insurance_product】的product_id 获取type）
溯源产品归属	截取url的pid，关联【channel_info】的channel 获取product_code，product_code关联【ds1152_product】product_code获取business_type
产品归属	截取url的pid，关联【channel_info】的channel 获取product_code，product_code关联【ds1152_product】product_code获取business_type
溯源媒体名称	截取url的溯源pid关联【channel_info】channel获取media_name
媒体名称	截取url的pid关联【channel_info】channel获取media_name
溯源pid	截取url的ogpid,按下划线分割取第一个 (如果ogpid为空，则ogpid=pid)
pid	截取url的pid
页面ID	regexp_extract(url, 'id=([0-9]{19})', 1)
溯源账号ID	截取url的ogpid关联【channel_info】channel获取account_id
账号ID	截取url的pid关联【channel_info】channel获取account_id
溯源优化师	截取url的溯源pid关联【channel_info】channel获取account_id,再create_time+account_id关联【optimizer】st_tm+account_id获取optimizer
优化师	截取url的pid关联【channel_info】channel获取account_id,再create_time+account_id关联【optimizer】st_tm+account_id获取optimizer
溯源运营助理	截取url的ogpid关联【channel_info】channel获取account_id,再account_id关联【account_nf】account_id获取assistant
运营助理	截取url的pid关联【channel_info】channel获取account_id,再account_id关联【account_nf】account_id获取assistant
溯源产品名称	截取url的溯源pid关联【channel_info】channel获取product_name
溯源产品编码	截取url的溯源pid关联【channel_info】channel获取product_code
产品名称	截取url的pid关联【channel_info】channel获取product_name
产品编码	截取url的pid关联【channel_info】channel获取product_code
溯源数据归属	截取url的溯源pid关联【channel_info】channel获取account_id,再account_id关联【account_nf】account_id获取data_affiliation_name
数据归属	截取url的pid关联【channel_info】channel获取account_id,再account_id关联【account_nf】account_id获取data_affiliation_name
赠险页-请求uv	count(distinct case when pagetype='赠险' and type=1 then junbo_pv_id end) 
赠险页-请求pv	count(           case when pagetype='赠险' and type=1 then junbo_pv_id end) 
赠险页-进入页面uv	count(distinct case when pagetype='赠险' and type=8 then junbo_pv_id end)  
赠险页-进入页面pv	count(           case when pagetype='赠险' and type=8 then junbo_pv_id end)
赠险页-加载完成uv	count(distinct case when pagetype='赠险' and type=10 then junbo_pv_id end)  
赠险页-加载完成pv	count(           case when pagetype='赠险' and type=10 then junbo_pv_id end) 
赠险页-加载总时长	sum(             case when pagetype='赠险' and type=10 then extrastr end) 
赠险页-进入后停留3秒uv	count(distinct case when pagetype='赠险' and type=65 then junbo_pv_id end) 
赠险页-加载后停留3秒uv	count(distinct case when pagetype='赠险' and type=66 then junbo_pv_id end) 
赠险页-联系号码输入uv	count(distinct case when pagetype='赠险' and type in (11,15,30) then junbo_pv_id end) 
赠险页-联系号码手动输入uv	count(distinct case when pagetype='赠险' and type=11 and fill_type='手动填写' and then junbo_pv_id end) 
赠险页-联系号码缓存输入uv	count(distinct case when pagetype='赠险' and (type=15 or (type=11 and fill_type in ('本地缓存','链接缓存'))) then junbo_pv_id end) 
赠险页-联系号码中移输入uv	count(distinct case when pagetype='赠险' and (type=30 or (type=11 and fill_type='中移')) then junbo_pv_id end) 
赠险页-姓名输入uv	count(distinct case when pagetype='赠险' and type=47 then junbo_pv_id end) 
赠险页-姓名手动输入uv	count(distinct case when pagetype='赠险' and type=47 and fill_type='手动填写' then junbo_pv_id end) 
赠险页-姓名缓存输入uv	count(distinct case when pagetype='赠险' and type=47 and fill_type in ('本地缓存','链接缓存') then junbo_pv_id end) 
赠险页-姓名接口输入uv	count(distinct case when pagetype='赠险' and type=47 and fill_type='内部接口' then junbo_pv_id end) 
赠险页-身份证输入uv	count(distinct case when pagetype='赠险' and type=48 then junbo_pv_id end) 
赠险页-身份证手动输入uv	count(distinct case when pagetype='赠险' and type=48 and fill_type='手动填写' then junbo_pv_id end) 
赠险页-身份证缓存输入uv	count(distinct case when pagetype='赠险' and type=48 and fill_type in ('本地缓存','链接缓存') then junbo_pv_id end) 
赠险页-身份证接口输入uv	count(distinct case when pagetype='赠险' and type=48 and fill_type='内部接口' then junbo_pv_id end) 
赠险页-勾选协议uv	count(distinct case when pagetype='赠险' and type=28 then junbo_pv_id end) 
赠险页-弹窗展示uv	count(distinct case when pagetype='赠险' and type=61 then junbo_pv_id end) 
赠险页-关闭弹窗uv	count(distinct case when pagetype='赠险' and type=68 then junbo_pv_id end) 
赠险页-点击领赠uv	count(distinct case when pagetype='赠险' and type in ('14','69') then junbo_pv_id end) 
赠险页-页面领赠uv	count(distinct case when pagetype='赠险' and type=14 and eventType='赠险领取' then junbo_pv_id end) 
短险页-请求uv	count(distinct case when pagetype='短险' and type=1 then junbo_pv_id end) 
短险页-请求pv	count(           case when pagetype='短险' and type=1 then junbo_pv_id end)
短险页-进入页面uv	count(distinct case when pagetype='短险' and type=8 then junbo_pv_id end) 
短险页-进入页面pv	count(           case when pagetype='短险' and type=8 then junbo_pv_id end) 
短险页-加载完成uv	count(distinct case when pagetype='短险' and type=10 then junbo_pv_id end) 
短险页-加载完成pv	count(           case when pagetype='短险' and type=10 then junbo_pv_id end) 
短险页-加载总时长	sum(             case when pagetype='短险' and type=10 then extrastr end) 
短险页-进入后停留3秒uv	count(distinct case when pagetype='短险' and type=65 then junbo_pv_id end) 
短险页-加载后停留3秒uv	count(distinct case when pagetype='短险' and type=66 then junbo_pv_id end) 
短险页-联系号码输入uv	count(distinct case when pagetype='短险' and type in (11,15,30) then junbo_pv_id end) 
短险页-联系号码手动输入uv	count(distinct case when pagetype='短险' and type=11 and fill_type='手动填写' and then junbo_pv_id end) 
短险页-联系号码缓存输入uv	count(distinct case when pagetype='短险' and (type=15 or (type=11 and fill_type in ('本地缓存','链接缓存'))) then junbo_pv_id end) 
短险页-联系号码中移输入uv	count(distinct case when pagetype='短险' and (type=30 or (type=11 and fill_type='中移')) then junbo_pv_id end) 
短险页-请求中移接口uv	count(distinct case when pagetype='短险' and type=31 then junbo_pv_id end) 
短险页-展示中移弹窗uv	count(distinct case when pagetype='短险' and type=29 then junbo_pv_id end) 
短险页-姓名输入uv	count(distinct case when pagetype='短险' and type=47 then junbo_pv_id end) 
短险页-姓名手动输入uv	count(distinct case when pagetype='短险' and type=47 and fill_type='手动填写' then junbo_pv_id end) 
短险页-姓名缓存输入uv	count(distinct case when pagetype='短险' and type=47 and fill_type in ('本地缓存','链接缓存') then junbo_pv_id end) 
短险页-姓名接口输入uv	count(distinct case when pagetype='短险' and type=47 and fill_type='内部接口' then junbo_pv_id end) 
短险页-身份证输入uv	count(distinct case when pagetype='短险' and type=48 then junbo_pv_id end) 
短险页-身份证手动输入uv	count(distinct case when pagetype='短险' and type=48 and fill_type='手动填写' then junbo_pv_id end) 
短险页-身份证缓存输入uv	count(distinct case when pagetype='短险' and type=48 and fill_type in ('本地缓存','链接缓存') then junbo_pv_id end) 
短险页-身份证接口输入uv	count(distinct case when pagetype='短险' and type=48 and fill_type='内部接口' then junbo_pv_id end) 
短险页-勾选协议uv	count(distinct case when pagetype='短险' and type=28 then junbo_pv_id end) 
短险页-弹窗展示uv	count(distinct case when pagetype='短险' and type=61 then junbo_pv_id end) 
短险页-关闭弹窗uv	count(distinct case when pagetype='短险' and type=68 then junbo_pv_id end) 
短险页-点击支付uv	count(distinct case when pagetype='短险' and type in ('14','69') then junbo_pv_id end) 
短险页-页面支付uv	count(distinct case when pagetype='短险' and type=14 and eventType='基础支付' then junbo_pv_id end) 
短险页-弹窗支付uv	count(distinct case when pagetype='短险' and type=69 and eventType='基础支付' then junbo_pv_id end) 
短险页-页面前置升级uv	count(distinct case when pagetype='短险' and type=14 and eventType='短险-前置升级' then junbo_pv_id end) 
短险页-弹窗前置升级uv	count(distinct case when pagetype='短险' and type=69 and eventType='短险-前置升级' then junbo_pv_id end) 
短险页-点击获取验证码uv	count(distinct case when pagetype='短险' and type=12 then junbo_pv_id end) 
短险页-页面失效uv	count(distinct case when pagetype='短险' and type=100 then junbo_pv_id end) 
升级页-请求uv	count(distinct case when pagetype='升级' and type=1 then junbo_pv_id end) 
升级页-请求pv	count(           case when pagetype='升级' and type=1 then junbo_pv_id end)
升级页-进入页面uv	count(distinct case when pagetype='升级' and type=8 then junbo_pv_id end) 
升级页-进入页面pv	count(           case when pagetype='升级' and type=8 then junbo_pv_id end) 
升级页-加载完成uv	count(distinct case when pagetype='升级' and type=10 then junbo_pv_id end) 
升级页-加载完成pv	count(           case when pagetype='升级' and type=10 then junbo_pv_id end) 
升级页-加载总时长	sum(             case when pagetype='升级' and type=10 then extrastr end) 
升级页-进入后停留3秒uv	count(distinct case when pagetype='升级' and type=65 then junbo_pv_id end) 
升级页-加载后停留3秒uv	count(distinct case when pagetype='升级' and type=66 then junbo_pv_id end) 
升级页-勾选协议uv	count(distinct case when pagetype='升级' and type=28 then junbo_pv_id end) 
升级页-弹窗展示uv	count(distinct case when pagetype='升级' and type=61 then junbo_pv_id end) 
升级页-关闭弹窗uv	count(distinct case when pagetype='升级' and type=68 then junbo_pv_id end) 
升级页-点击升级uv	count(distinct case when pagetype='升级' and type in ('14','69') then junbo_pv_id end) 
升级页-页面升级uv	count(distinct case when pagetype='升级' and type=14 then junbo_pv_id end) 
升级页-弹窗升级uv	count(distinct case when pagetype='升级' and type=69 then junbo_pv_id end) 
成功页-请求uv	count(distinct case when pagetype='升级成功' and type=1 then junbo_pv_id end) 
成功页-请求pv	count(           case when pagetype='升级成功' and type=1 then junbo_pv_id end)
成功页-进入页面uv	count(distinct case when pagetype='升级成功' and type=8 then junbo_pv_id end) 
成功页-进入页面pv	count(           case when pagetype='升级成功' and type=8 then junbo_pv_id end) 
成功页-加载完成uv	count(distinct case when pagetype='升级成功' and type=10 then junbo_pv_id end) 
成功页-加载完成pv	count(           case when pagetype='升级成功' and type=10 then junbo_pv_id end) 
成功页-加载总时长	sum(             case when pagetype='升级成功' and type=10 then extrastr end) 
成功页-进入后停留3秒uv	count(distinct case when pagetype='升级成功' and type=65 then junbo_pv_id end) 
成功页-加载后停留3秒uv	count(distinct case when pagetype='升级成功' and type=66 then junbo_pv_id end) 
成功页-弹窗展示uv	count(distinct case when pagetype='升级成功' and type=61 then junbo_pv_id end) 
成功页-关闭弹窗uv	count(distinct case when pagetype='升级成功' and type=68 then junbo_pv_id end) 