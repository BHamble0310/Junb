#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

#对应钉钉群【头条低质计划占比告警群】的所有低质计划告警  dir:bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/badAdAccount/*
hdfs dfs -get /user/qinhz/monitor/bad_ad/account/*.csv /opt/data/datax/monitor/badAdAccount
mv /opt/data/datax/monitor/badAdAccount/*.csv /opt/data/datax/monitor/badAdAccount/badAdAccount.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202111291726001'  -F 'file=@/opt/data/datax/monitor/badAdAccount/badAdAccount.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

rm -rf /opt/data/datax/monitor/badAdOptimizer/*
hdfs dfs -get /user/qinhz/monitor/bad_ad/optimizer/*.csv /opt/data/datax/monitor/badAdOptimizer
mv /opt/data/datax/monitor/badAdOptimizer/*.csv /opt/data/datax/monitor/badAdOptimizer/badAdOptimizer.csv

sleep 20

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202111291726002'  -F 'file=@/opt/data/datax/monitor/badAdOptimizer/badAdOptimizer.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

rm -rf /opt/data/datax/monitor/badAdSubject/*
hdfs dfs -get /user/qinhz/monitor/bad_ad/subject/*.csv /opt/data/datax/monitor/badAdSubject
mv /opt/data/datax/monitor/badAdSubject/*.csv /opt/data/datax/monitor/badAdSubject/badAdSubject.csv

sleep 20

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202111291726003'  -F 'file=@/opt/data/datax/monitor/badAdSubject/badAdSubject.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData