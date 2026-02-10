#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH
#广点通金融保险微信MP通报  现已停用  dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/wxmpConvertMonitor/*
hdfs dfs -get /user/qinhz/monitor/wxmpConvertMonitor/*.csv /opt/data/datax/monitor/wxmpConvertMonitor
mv /opt/data/datax/monitor/wxmpConvertMonitor/*.csv /opt/data/datax/monitor/wxmpConvertMonitor/wxmpConvert.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202108161612001'  -F 'file=@/opt/data/datax/monitor/wxmpConvertMonitor/wxmpConvert.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData