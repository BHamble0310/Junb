#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

#对应钉钉群【号卡分渠道通报（保密）-测试】 的号卡订单通报 dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/salecardEffectiveAccount/*/*.csv

hdfs dfs -get /user/qinhz/notification/accountbelong/all/*.csv /opt/data/datax/monitor/salecardEffectiveAccount/ALL
mv /opt/data/datax/monitor/salecardEffectiveAccount/ALL/part-*.csv /opt/data/datax/monitor/salecardEffectiveAccount/ALL/salecardEffectiveAccountAll.csv

hdfs dfs -get /user/qinhz/notification/accountbelong/dx/*.csv /opt/data/datax/monitor/salecardEffectiveAccount/DX
mv /opt/data/datax/monitor/salecardEffectiveAccount/DX/part-*.csv /opt/data/datax/monitor/salecardEffectiveAccount/DX/salecardEffectiveAccountDx.csv

hdfs dfs -get /user/qinhz/notification/accountbelong/lt/*.csv /opt/data/datax/monitor/salecardEffectiveAccount/LT
mv /opt/data/datax/monitor/salecardEffectiveAccount/LT/part-*.csv /opt/data/datax/monitor/salecardEffectiveAccount/LT/salecardEffectiveAccountLt.csv

hdfs dfs -get /user/qinhz/notification/accountbelong/yd/*.csv /opt/data/datax/monitor/salecardEffectiveAccount/YD
mv /opt/data/datax/monitor/salecardEffectiveAccount/YD/part-*.csv /opt/data/datax/monitor/salecardEffectiveAccount/YD/salecardEffectiveAccountYd.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202201201455001'  -F 'file=@/opt/data/datax/monitor/salecardEffectiveAccount/ALL/salecardEffectiveAccountAll.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

sleep 20

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202201201455002'  -F 'file=@/opt/data/datax/monitor/salecardEffectiveAccount/YD/salecardEffectiveAccountYd.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

sleep 20

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202201201455003'  -F 'file=@/opt/data/datax/monitor/salecardEffectiveAccount/LT/salecardEffectiveAccountLt.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

sleep 20

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202201201455004'  -F 'file=@/opt/data/datax/monitor/salecardEffectiveAccount/DX/salecardEffectiveAccountDx.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData