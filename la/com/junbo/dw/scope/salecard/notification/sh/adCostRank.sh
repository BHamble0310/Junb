#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

#媒体监测报告群  头条计划消耗Top3占比通报   dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/adCostRank/*
hdfs dfs -get /user/qinhz/monitor/costRank/*.csv /opt/data/datax/monitor/adCostRank
mv /opt/data/datax/monitor/adCostRank/*.csv /opt/data/datax/monitor/adCostRank/adCostRank.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202108161812002'  -F 'file=@/opt/data/datax/monitor/adCostRank/adCostRank.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData