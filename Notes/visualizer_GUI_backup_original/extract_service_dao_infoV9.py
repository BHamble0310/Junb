import re
import os
import sys
import pymysql
import logging
from pymysql.cursors import DictCursor

def init_logging():
    """配置日志系统，日志文件写入 D:\\Notes\\visualizer_GUI\\log\\vg.log"""
    log_file = r"D:\Notes\visualizer_GUI\log\vg.log"
    log_dir = os.path.dirname(log_file)
    os.makedirs(log_dir, exist_ok=True)
    
    logging.basicConfig(
        level=logging.INFO,  
        format="%(asctime)s - %(levelname)s - %(message)s",
        handlers=[
            logging.FileHandler(log_file, encoding="utf-8"),  
        ]
    )

# 数据库配置
db_config = {
    'host': 'localhost',    
    'user': 'root',         
    'password': 'root',     
    'database': 'service_dao'     
}

def remove_scala_comments(scala_code):
    """移除Scala代码中的注释"""
    code_without_block_comments = re.sub(r'/\*.*?\*/', '', scala_code, flags=re.DOTALL)
    code_without_comments = re.sub(r'//.*$', '', code_without_block_comments, flags=re.MULTILINE)
    
    return code_without_comments

def extract_hive_dao_implementation(scala_code):
    """从Scala代码中提取Service类对应的BaseHiveDao实现类"""
    code_without_comments = remove_scala_comments(scala_code)
    
    pattern = r'class\s+(\w+Service)\s+extends\s+[^}]+?override\s+protected\s+val\s+dao\s*:\s*BaseHiveDao\s*\[.*?\]\s*=\s*new\s+(\w+)'
    
    matches = re.finditer(pattern, code_without_comments, re.DOTALL)
    
    results = []
    for match in matches:
        service_class = match.group(1)
        dao_implementation = match.group(2)
        results.append({
            'service_class': service_class,
            'dao_implementation': dao_implementation
        })
    
    return results

def process_scala_service_file(file_path):
    """处理单个Scala文件，提取Service和DAO信息"""
    try:
        with open(file_path, 'r', encoding='utf-8') as f:
            code = f.read()
            return extract_hive_dao_implementation(code)
    except Exception as e:
        # 错误信息写入日志（级别：ERROR）
        logging.error(f"处理文件 {file_path} 时出错: {str(e)}")
        return []

def scan_service_directory(directory):
    """递归扫描目录下以Service结尾的Scala文件（XXXService.scala）"""
    if not os.path.isdir(directory):
        # 错误信息写入日志（级别：ERROR）
        logging.error(f"错误: {directory} 不是一个有效的目录")
        return []
    
    results = []
    
    # 递归遍历目录
    for root, dirs, files in os.walk(directory):
        for file in files:
            if file.endswith('Service.scala'):
                full_path = os.path.join(root, file) 
                file_name = os.path.basename(full_path) 
                
                file_results = process_scala_service_file(full_path)
                
                for result in file_results:
                    result['file_name'] = file_name
                    results.append(result)
    
    return results

def scan_dao_directory(source_dir):
    field_mappings = {
        r'TABLE\s*:\s*String\s*=\s*"([^"]+)"': 'table_name_cn',
        r'FULL_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"': 'full_table_name',
        r'IDC_FULL_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"': 'idc_full_table_name',
        r'ALI_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"': 'ali_table_name',
        r'TX_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"': 'tx_table_name',
        r'fineBiTableName\s*:\s*String\s*=\s*"([^"]+)"': 'fineBiTableName'
    }
    
    multi_line_comment_pattern = re.compile(r'/\*.*?\*/', re.DOTALL)
    single_line_comment_pattern = re.compile(r'//.*$', re.MULTILINE)
    
    results = []
    
    try:
        for root, dirs, files in os.walk(source_dir):
            for file in files:
                if file.endswith('Dao.scala'):
                    file_path = os.path.join(root, file)
                    try:
                        with open(file_path, 'r', encoding='utf-8') as f:
                            content = f.read()
                    
                        dao_name = os.path.splitext(file)[0]
                        code_without_multi = multi_line_comment_pattern.sub('', content)
                        code_without_comments = single_line_comment_pattern.sub('', code_without_multi)
                        lines = code_without_comments.split('\n')
                        cleaned_lines = [line.strip() for line in lines if line.strip()]
                        cleaned_code = '\n'.join(cleaned_lines)
                        
                        current_entry = {
                            'dao_name': dao_name,
                            'table_name_cn': '',
                            'full_table_name': '',
                            'idc_full_table_name': '',
                            'ali_table_name': '',
                            'tx_table_name': '',
                            'fineBiTableName': ''
                        }
                        
                        for pattern_str, db_field in field_mappings.items():
                            match = re.search(pattern_str, cleaned_code)
                            if match:
                                current_entry[db_field] = match.group(1).strip()
                        
                        results.append(current_entry)
                    
                    except UnicodeDecodeError:
                        # 编码错误写入日志（级别：ERROR）
                        logging.error(f"文件 {file_path} 编码错误，无法用utf-8解析")
                    except Exception as e:
                        # 处理文件错误写入日志（级别：ERROR）
                        logging.error(f"处理文件 {file_path} 时出错: {str(e)}")
    except Exception as e:
        # 扫描目录错误写入日志（级别：ERROR）
        logging.error(f"处理过程中出错: {str(e)}")
    
    return results


def get_db_connection():
    """获取数据库连接"""
    try:
        connection = pymysql.connect(
            host=db_config['host'],
            user=db_config['user'],
            password=db_config['password'],
            database=db_config['database'],
            cursorclass=DictCursor
        )
        return connection
    except Exception as e:
        # 数据库连接错误写入日志（级别：ERROR）
        logging.error(f"数据库连接失败: {str(e)}")
        return None

def insert_service_info(connection, results):
    """将Service结果插入到数据库"""
    if not connection or not results:
        return 0
    
    try:
        with connection.cursor() as cursor:
            sql = """
            INSERT INTO service_info (service_name, dao_name, source_file)
            VALUES (%s, %s, %s)
            ON DUPLICATE KEY UPDATE
                dao_name = VALUES(dao_name),
                source_file = VALUES(source_file)
            """
            data = [
                (result['service_class'], result['dao_implementation'], result['file_name'])
                for result in results
            ]
            affected_rows = cursor.executemany(sql, data)
        
        connection.commit()
        return affected_rows
        
    except Exception as e:
        # 数据库操作错误写入日志（级别：ERROR）
        logging.error(f"Service数据库操作失败: {str(e)}")
        connection.rollback()
        return 0

def insert_dao_info(connection, results):
    """将DAO结果插入到数据库"""
    if not connection or not results:
        return 0
    
    try:
        with connection.cursor() as cursor:
            insert_sql = """
            INSERT INTO dao_info (
                dao_name, table_name_cn, full_table_name, idc_full_table_name,
                ali_table_name, tx_table_name, fineBiTableName
            ) VALUES (
                %(dao_name)s, %(table_name_cn)s, %(full_table_name)s, %(idc_full_table_name)s,
                %(ali_table_name)s, %(tx_table_name)s, %(fineBiTableName)s
            ) ON DUPLICATE KEY UPDATE
                table_name_cn = VALUES(table_name_cn),
                full_table_name = VALUES(full_table_name),
                idc_full_table_name = VALUES(idc_full_table_name),
                ali_table_name = VALUES(ali_table_name),
                tx_table_name = VALUES(tx_table_name),
                fineBiTableName = VALUES(fineBiTableName);
            """
            affected_rows = cursor.executemany(insert_sql, results)
        
        connection.commit()
        return affected_rows
        
    except Exception as e:
        # 数据库操作错误写入日志（级别：ERROR）
        logging.error(f"DAO数据库操作失败: {str(e)}")
        connection.rollback()
        return 0

def sync_service_dao_info(connection):
    """关联service_info和dao_info表，将结果写入service_dao_info"""
    if not connection:
        return 0
    
    try:
        with connection.cursor() as cursor:
            sql = """
            INSERT INTO service_dao_info (
                dao_name, service_name, table_name_cn, full_table_name, 
                idc_full_table_name, ali_table_name, tx_table_name, fineBiTableName
            )
            SELECT 
                s.dao_name, s.service_name, 
                d.table_name_cn, d.full_table_name, 
                d.idc_full_table_name, d.ali_table_name, 
                d.tx_table_name, d.fineBiTableName
            FROM service_info s
            LEFT JOIN dao_info d ON s.dao_name = d.dao_name
            ON DUPLICATE KEY UPDATE
                table_name_cn = VALUES(table_name_cn),
                full_table_name = VALUES(full_table_name),
                idc_full_table_name = VALUES(idc_full_table_name),
                ali_table_name = VALUES(ali_table_name),
                tx_table_name = VALUES(tx_table_name),
                fineBiTableName = VALUES(fineBiTableName);
            """
            cursor.execute(sql)
            affected_rows = cursor.rowcount
        
        connection.commit()
        return affected_rows
        
    except Exception as e:
        # 数据库关联操作错误写入日志（级别：ERROR）
        logging.error(f"关联表操作失败: {str(e)}")
        connection.rollback()
        return 0


def main(service_directory, dao_directory):
    # 日志记录扫描开始信息（级别：INFO）
    logging.info(f"开始扫描Service目录（仅XXXService.scala）: {service_directory}")
    service_results = scan_service_directory(service_directory)
    
    logging.info(f"开始扫描DAO目录（仅XXXDao.scala）: {dao_directory}")
    dao_results = scan_dao_directory(dao_directory)
    
    connection = get_db_connection()
    if connection:
        try:
            # 插入Service信息
            if service_results:
                service_rows = insert_service_info(connection, service_results)
                logging.info(f"成功将 {service_rows} 条Service记录写入数据库")
            else:
                logging.info("未找到任何XXXService.scala文件或对应的BaseHiveDao实现类")
            
            # 插入DAO信息
            if dao_results:
                dao_rows = insert_dao_info(connection, dao_results)
                logging.info(f"成功将 {dao_rows} 条DAO记录写入数据库")
            else:
                logging.info("未找到任何XXXDao.scala文件或DAO类信息")
            
            # 关联表并写入service_dao_info
            if service_results or dao_results:
                join_rows = sync_service_dao_info(connection)
                logging.info(f"成功将 {join_rows} 条关联记录写入service_dao_info表")
            else:
                logging.info("没有数据可关联，不执行service_dao_info表同步")
                
        finally:
            connection.close()

def extract_service_dao():
    init_logging()
    
    service_directory = r"D:\\Notes\\visualizer_GUI\\my_local_repo\\dw-analytics-framework\\dw-analytics-service"
    dao_directory = r"D:\\Notes\\visualizer_GUI\\my_local_repo\\dw-analytics-framework\\dw-analytics-dao\\src\\main\scala\\com\\junbo\\dw\\dao"
    
    main(service_directory, dao_directory)