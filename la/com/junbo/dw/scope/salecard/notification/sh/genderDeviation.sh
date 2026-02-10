#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

#对应钉钉群【中台-优化师】的 人群定向【性别】偏差  dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/genderDeviation/*
hdfs dfs -get /user/qinhz/monitor/audience_targeting/gender/*.csv /opt/data/datax/monitor/genderDeviation
mv /opt/data/datax/monitor/genderDeviation/*.csv /opt/data/datax/monitor/genderDeviation/genderDeviation.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202109091010003'  -F 'file=@/opt/data/datax/monitor/genderDeviation/genderDeviation.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData