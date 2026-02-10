#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

#对应钉钉群【中台-优化师】的 人群定向【年龄通报】偏差  dir:bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/ageDeviation/*
hdfs dfs -get /user/qinhz/monitor/audience_targeting/age/*.csv /opt/data/datax/monitor/ageDeviation
mv /opt/data/datax/monitor/ageDeviation/*.csv /opt/data/datax/monitor/ageDeviation/ageDeviation.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202109091010002'  -F 'file=@/opt/data/datax/monitor/ageDeviation/ageDeviation.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData