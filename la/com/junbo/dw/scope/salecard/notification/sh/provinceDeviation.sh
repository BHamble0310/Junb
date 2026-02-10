#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

#对应钉钉群【中台-优化师】的 人群定向【省份】偏差  dir:bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/provinceDeviation/*
hdfs dfs -get /user/qinhz/monitor/audience_targeting/province/*.csv /opt/data/datax/monitor/provinceDeviation
mv /opt/data/datax/monitor/provinceDeviation/*.csv /opt/data/datax/monitor/provinceDeviation/provinceDeviation.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202109091010004'  -F 'file=@/opt/data/datax/monitor/provinceDeviation/provinceDeviation.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData