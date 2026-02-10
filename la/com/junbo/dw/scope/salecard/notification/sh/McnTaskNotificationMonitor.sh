#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH
#广点通金融保险微信MP通报  现已停用  dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/mcn/*
hdfs dfs -get /user/fuge/monitor/mcn/task/*.csv /opt/data/datax/monitor/mcn
mv /opt/data/datax/monitor/mcn/*.csv /opt/data/datax/monitor/mcn/mcn_task.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202204251520001'  -F 'file=@/opt/data/datax/monitor/mcn/mcn_task.csv; type=text/comma-separated-values' http://test-cms-admin.jetmobo.com/api/lifeCycle/playMonitor