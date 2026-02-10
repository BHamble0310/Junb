#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

#媒体监测报告群  头条计划消耗TOP10占比通报   dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/learningPhase/*
hdfs dfs -get /user/qinhz/monitor/learningPhaseMonitor/*.csv /opt/data/datax/monitor/learningPhase
mv /opt/data/datax/monitor/learningPhase/*.csv /opt/data/datax/monitor/learningPhase/learningPhase.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202108251805001'  -F 'file=@/opt/data/datax/monitor/learningPhase/learningPhase.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData