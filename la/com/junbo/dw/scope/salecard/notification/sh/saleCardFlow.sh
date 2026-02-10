#!/bin/bash
export JAVA_HOME=/usr/local/jdk1.8.0_151
export JRE_HOME=${JAVA_HOME}/jre
export CLASSPATH=.:${JAVA_HOME}/lib:${JRE_HOME}/lib
export PATH=${JAVA_HOME}/bin:$PATH
#视频彩铃订单总数通报  dir: bigdata9:/opt/data/datax/monitor
rm -rf /opt/data/datax/monitor/salecardFlow/*
hdfs dfs -get /user/chenzy/notification/salecardFlow/hnyd/*.csv /opt/data/datax/monitor/salecardFlow/
mv /opt/data/datax/monitor/salecardFlow/part-*.csv /opt/data/datax/monitor/salecardFlow/hnyd.csv

hdfs dfs -get /user/chenzy/notification/salecardFlow/gzlt1/*.csv /opt/data/datax/monitor/salecardFlow/
mv /opt/data/datax/monitor/salecardFlow/part-*.csv /opt/data/datax/monitor/salecardFlow/gzlt1.csv

hdfs dfs -get /user/chenzy/notification/salecardFlow/ahyd/*.csv /opt/data/datax/monitor/salecardFlow/
mv /opt/data/datax/monitor/salecardFlow/part-*.csv /opt/data/datax/monitor/salecardFlow/ahyd.csv

hdfs dfs -get /user/chenzy/notification/salecardFlow/yd/*.csv /opt/data/datax/monitor/salecardFlow/
mv /opt/data/datax/monitor/salecardFlow/part-*.csv /opt/data/datax/monitor/salecardFlow/yd.csv

hdfs dfs -get /user/chenzy/notification/salecardFlow/gzlt2/*.csv /opt/data/datax/monitor/salecardFlow/
mv /opt/data/datax/monitor/salecardFlow/part-*.csv /opt/data/datax/monitor/salecardFlow/gzlt2.csv

curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202207271505001' -F 'title=【抖音】湖南移动视频彩铃PLUS（首惠）'  -F 'file=@/opt/data/datax/monitor/salecardFlow/hnyd.csv; type=text/comma-separated-values' http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData
sleep 20
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202207271505001' -F 'title=广州联通-30元6GB视频会员'  -F 'file=@/opt/data/datax/monitor/salecardFlow/gzlt1.csv; type=text/comma-separated-values' http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData
sleep 20
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202207271505001' -F 'title=安徽移动19.9随心选铂金会员'  -F 'file=@/opt/data/datax/monitor/salecardFlow/ahyd.csv; type=text/comma-separated-values' http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData
sleep 20
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202207271505001' -F 'title=破解沃阅读15元爱听尊享会员包（编码一）,沃阅读-15元爱听尊享会员包（编码一）'  -F 'file=@/opt/data/datax/monitor/salecardFlow/yd.csv; type=text/comma-separated-values' http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData
sleep 20
curl -H 'Content-Type:multipart/form-data' -F 'monitorId=202207271505001' -F 'title=广州联通-25元畅享钻石月会员'  -F 'file=@/opt/data/datax/monitor/salecardFlow/gzlt2.csv; type=text/comma-separated-values' http://test-cms-admin.jetmobo.com/api/monitor/senMonitorData


