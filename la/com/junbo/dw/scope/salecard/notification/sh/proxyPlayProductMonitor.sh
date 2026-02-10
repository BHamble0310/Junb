#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH

# 产品
rm -rf /opt/data/datax/monitor/mcn/product/*
hdfs dfs -get /user/wuj/notification/mcn/product/*.csv /opt/data/datax/monitor/mcn/product/
mv /opt/data/datax/monitor/mcn/product/part-*.csv /opt/data/datax/monitor/mcn/product/product.csv
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202206141712002'  -F 'file=@/opt/data/datax/monitor/mcn/product/product.csv; type=text/comma-separated-values' https://cms-admin.jetmobo.com/api/monitor/senMonitorData