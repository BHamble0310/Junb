#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH
#视频彩铃订单总数通报  dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/videoRBTEffective/*
hdfs dfs -get /user/chenzy/notification/videoRBTEffective/all/*.csv /opt/data/datax/monitor/videoRBTEffective
mv /opt/data/datax/monitor/videoRBTEffective/part-*.csv /opt/data/datax/monitor/videoRBTEffective/salecardEffectiveRBT.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202202241635001'  -F 'file=@/opt/data/datax/monitor/videoRBTEffective/salecardEffectiveRBT.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData
