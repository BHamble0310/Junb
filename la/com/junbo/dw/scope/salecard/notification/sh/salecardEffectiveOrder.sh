#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH
#对应钉钉群【号卡业务有效订单数时段通报】  dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/salecardEffectiveOrder/*
hdfs dfs -get /user/qinhz/notification/salecardEffective/all/*.csv /opt/data/datax/monitor/salecardEffectiveOrder
mv /opt/data/datax/monitor/salecardEffectiveOrder/part-*.csv /opt/data/datax/monitor/salecardEffectiveOrder/salecardEffectiveAll.csv
hdfs dfs -get /user/qinhz/notification/salecardEffective/dx/*.csv /opt/data/datax/monitor/salecardEffectiveOrder
mv /opt/data/datax/monitor/salecardEffectiveOrder/part-*.csv /opt/data/datax/monitor/salecardEffectiveOrder/salecardEffectiveDx.csv
hdfs dfs -get /user/qinhz/notification/salecardEffective/lt/*.csv /opt/data/datax/monitor/salecardEffectiveOrder
mv /opt/data/datax/monitor/salecardEffectiveOrder/part-*.csv /opt/data/datax/monitor/salecardEffectiveOrder/salecardEffectiveLt.csv
hdfs dfs -get /user/qinhz/notification/salecardEffective/yd/*.csv /opt/data/datax/monitor/salecardEffectiveOrder
mv /opt/data/datax/monitor/salecardEffectiveOrder/part-*.csv /opt/data/datax/monitor/salecardEffectiveOrder/salecardEffectiveYd.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202108021425001'  -F 'file=@/opt/data/datax/monitor/salecardEffectiveOrder/salecardEffectiveAll.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

sleep 20

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202112071836001'  -F 'file=@/opt/data/datax/monitor/salecardEffectiveOrder/salecardEffectiveDx.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

sleep 20

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202112071836002'  -F 'file=@/opt/data/datax/monitor/salecardEffectiveOrder/salecardEffectiveLt.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

sleep 20

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202201201455005'  -F 'file=@/opt/data/datax/monitor/salecardEffectiveOrder/salecardEffectiveYd.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData