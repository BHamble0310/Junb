#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

#广点通金融保险数据通报  现已停用 dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/gdtConvertMonitor/*
hdfs dfs -get /user/qinhz/monitor/gdtConvertMonitor/*.csv /opt/data/datax/monitor/gdtConvertMonitor
mv /opt/data/datax/monitor/gdtConvertMonitor/*.csv /opt/data/datax/monitor/gdtConvertMonitor/gdtConvert.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202107141425001'  -F 'file=@/opt/data/datax/monitor/gdtConvertMonitor/gdtConvert.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData