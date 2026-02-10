#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

#优化师群  预测激活成本偏差通报   dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/activeCost/*
hdfs dfs -get /user/qinhz/monitor/audience_targeting/cost/*.csv /opt/data/datax/monitor/activeCost
mv /opt/data/datax/monitor/activeCost/*.csv /opt/data/datax/monitor/activeCost/activeCost.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202109091010001'  -F 'file=@/opt/data/datax/monitor/activeCost/activeCost.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData