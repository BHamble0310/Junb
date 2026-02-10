#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

# 毛利
rm -rf /opt/data/datax/monitor/mcn/profit/*
hdfs dfs -get /user/wuj/notification/mcn/profit/*.csv /opt/data/datax/monitor/mcn/profit/
mv /opt/data/datax/monitor/mcn/profit/part-*.csv /opt/data/datax/monitor/mcn/profit/profit.csv
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202206081455002'  -F 'file=@/opt/data/datax/monitor/mcn/profit/profit.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

# 任务
rm -rf /opt/data/datax/monitor/mcn/task/*
hdfs dfs -get /user/wuj/notification/mcn/task/*.csv /opt/data/datax/monitor/mcn/task/
mv /opt/data/datax/monitor/mcn/task/part-*.csv /opt/data/datax/monitor/mcn/task/task.csv
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202206081455001'  -F 'file=@/opt/data/datax/monitor/mcn/task/task.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

# 激活率
rm -rf /opt/data/datax/monitor/mcn/activeRate/*
hdfs dfs -get /user/wuj/notification/mcn/activeRate/*.csv /opt/data/datax/monitor/mcn/activeRate/
mv /opt/data/datax/monitor/mcn/activeRate/part-*.csv /opt/data/datax/monitor/mcn/activeRate/activeRate.csv
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202206081455003'  -F 'file=@/opt/data/datax/monitor/mcn/activeRate/activeRate.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

# PVR
rm -rf /opt/data/datax/monitor/mcn/pvr/*
hdfs dfs -get /user/wuj/notification/mcn/pvr/*.csv /opt/data/datax/monitor/mcn/pvr/
mv /opt/data/datax/monitor/mcn/pvr/part-*.csv /opt/data/datax/monitor/mcn/pvr/pvr.csv
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202206081455004'  -F 'file=@/opt/data/datax/monitor/mcn/pvr/pvr.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData

# view
rm -rf /opt/data/datax/monitor/mcn/view/*
hdfs dfs -get /user/wuj/notification/mcn/view/*.csv /opt/data/datax/monitor/mcn/view/
mv /opt/data/datax/monitor/mcn/view/part-*.csv /opt/data/datax/monitor/mcn/view/view.csv
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202206141712001'  -F 'file=@/opt/data/datax/monitor/mcn/view/view.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData


