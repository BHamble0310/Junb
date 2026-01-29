import re
import pymysql
import os
import logging
import concurrent.futures
from pymysql.cursors import DictCursor

import os
import logging

def init_logging():
    """配置日志系统，日志文件统一写入 D:\\Notes\\visualizer_GUI\\log\\vg.log"""
    log_file = r"D:\Notes\visualizer_GUI\log\vg.log"  
    log_dir = os.path.dirname(log_file)
    
    os.makedirs(log_dir, exist_ok=True)
    
    logging.basicConfig(
        level=logging.WARNING, 
        format="%(asctime)s - %(levelname)s - %(message)s", 
        handlers=[
            logging.FileHandler(log_file, encoding="utf-8"), 
            logging.StreamHandler()  
        ]
    )
    

# 去除代码注释
def remove_comments(scala_code):
    code_without_multiline = re.sub(r'/\*.*?\*/', '', scala_code, flags=re.DOTALL)
    code_without_comments = re.sub(r'//.*$', '', code_without_multiline, flags=re.MULTILINE)
    return code_without_comments

# 提取变量映射
def extract_all_variables(code_lines):
    variable_mapping = {}  
    patterns = [
        r'(val|var)\s+(\w+)\s*:\s*(\w+)\s*=\s*(.*)',  
        r'(val|var)\s+(\w+)\s*=\s*(.*)',              
        r'(val|var)\s+(\w+)\s*:\s*(\w+)'             
    ]
    for line_num, line in enumerate(code_lines, 1):
        stripped_line = line.strip()
        if not stripped_line:
            continue
        for pattern in patterns:
            match = re.search(pattern, stripped_line)
            if match:
                var_name = match.group(2)
                if len(match.groups()) >= 3 and match.group(3):
                    variable_info = f"{match.group(3)}"
                    if len(match.groups()) == 4 and match.group(4):
                        variable_info += f" = {match.group(4)}"
                else:
                    variable_info = match.group(3) if len(match.groups()) > 2 else ""
                variable_mapping[var_name] = variable_info
                break
    return variable_mapping

# 提取Service类映射
def extract_service_classes(variable_mapping):
    service_mapping = {}  
    for var_name, var_info in variable_mapping.items():
        # 处理SparkDynamicService
        match_dynamic = re.search(
            r'new\s+SparkDynamicService\s*\(\s*([^)]+?)\s*\)', 
            var_info, 
            flags=re.IGNORECASE
        )
        if match_dynamic:
            param = match_dynamic.group(1).strip()
            service_mapping[var_name] = f"SparkDynamicService({param})"
            continue

        match_new = re.search(r'new\s+(\w+Service)(\s*\(.*?\))?', var_info, flags=re.IGNORECASE)
        if match_new:
            service_mapping[var_name] = f"{match_new.group(1)}()"
            continue
        match_apply = re.search(r'(\w+Service)\s*\(.*?\)', var_info, flags=re.IGNORECASE)
        if match_apply:
            service_mapping[var_name] = f"{match_apply.group(1)}()"
            continue
    return service_mapping

# 解析SparkDynamicService表名
def parse_spark_dynamic_table(param_str, variable_mapping):
    if param_str in variable_mapping:
        var_value = variable_mapping[param_str].strip()
        logging.debug(f"SparkDynamicService参数'{param_str}'是变量，对应值：{var_value}")
    else:
        var_value = param_str.strip()
        logging.debug(f"SparkDynamicService参数'{param_str}'不是变量，直接使用：{var_value}")

    quote_match = re.search(r'["\'](.*?)["\']', var_value, flags=re.DOTALL)
    if quote_match:
        table_name = quote_match.group(1).strip()
        logging.debug(f"从SparkDynamicService提取到表名：{table_name}")
        return table_name
    else:
        warning_msg = f"SparkDynamicService参数无引号包裹，参数值：{var_value}，将用原始值作为表名"
        logging.warning(warning_msg)
        return var_value

# 查找特定代码模式
def find_specific_patterns(code_lines, variable_mapping, code_without_comments):
    table_names = []          
    getdf_matches = []        
    insertdf_matches = []     
    insertinto_matches = []   
    writehive_tables = []     
    select_insertinto_tables = []  
    service_mapping = extract_service_classes(variable_mapping)
    saveastable_tables = []  
    
    # 1. select+spark.read.table+insertInto
    select_insert_regex = r'\.\s*select\s*\(\s*spark\.read\.table\s*\(\s*([^)]+?)\s*\)\.schema\.fieldNames\.map\(col\)\s*:\s*_\*\s*\)\s*.*?\.\s*insertInto\s*\(\s*\1\s*\)'
    for match in re.finditer(select_insert_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
        table_param = match.group(1).strip()
        final_table_name = table_param
        if table_param in variable_mapping:
            var_value = variable_mapping[table_param]
            value_match = re.search(r'["\'](.*?)["\']', var_value)
            final_table_name = value_match.group(1) if value_match else var_value
        else:
            quote_match = re.search(r'["\'](.*?)["\']', table_param)
            final_table_name = quote_match.group(1) if quote_match else table_param
        start_pos = match.start()
        line_num = code_without_comments[:start_pos].count('\n') + 1
        original_code = match.group(0).strip()
        select_insertinto_tables.append((line_num, final_table_name, original_code))
    
    # 2. 匹配 spark.read.table & spark.table
    spark_table_regex = r'spark\s*\.\s*read\s*\.\s*table\s*\(\s*([^)]+?)\s*\)'  
    for match in re.finditer(spark_table_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
        table_param = match.group(1).strip()
        final_table_name = table_param
        if table_param in variable_mapping:
            var_value = variable_mapping[table_param]
            value_match = re.search(r'["\'](.*?)["\']', var_value)
            final_table_name = value_match.group(1) if value_match else var_value
        else:
            quote_match = re.search(r'["\'](.*?)["\']', table_param)
            final_table_name = quote_match.group(1) if quote_match else table_param
        start_pos = match.start()
        line_num = code_without_comments[:start_pos].count('\n') + 1
        original_code = match.group(0).strip()
        table_names.append((line_num, final_table_name, original_code))
    spark_table_regex = r'spark\s*\.\s*table\s*\(\s*([^)]+?)\s*\)' 
    for match in re.finditer(spark_table_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
        table_param = match.group(1).strip()
        final_table_name = table_param
        if table_param in variable_mapping:
            var_value = variable_mapping[table_param]
            value_match = re.search(r'["\'](.*?)["\']', var_value)
            final_table_name = value_match.group(1) if value_match else var_value
        else:
            quote_match = re.search(r'["\'](.*?)["\']', table_param)
            final_table_name = quote_match.group(1) if quote_match else table_param
        start_pos = match.start()
        line_num = code_without_comments[:start_pos].count('\n') + 1
        original_code = match.group(0).strip()
        table_names.append((line_num, final_table_name, original_code))
    
    # 3. 匹配 getDF()
    getdf_var_regex = r'(\w+)\s*\.\s*getDF\s*\(\s*\)'  
    for match in re.finditer(getdf_var_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
        var_name = match.group(1).strip()
        start_pos = match.start()
        line_num = code_without_comments[:start_pos].count('\n') + 1
        original_code = match.group(0).strip()
        getdf_matches.append((line_num, var_name, original_code))
    getdf_direct_regex = r'new\s+(\w+Service)\s*\(.*?\)\s*\.\s*getDF\s*\(\s*\)'  
    for match in re.finditer(getdf_direct_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
        service_name = f"new {match.group(1)}()"
        start_pos = match.start()
        line_num = code_without_comments[:start_pos].count('\n') + 1
        original_code = match.group(0).strip()
        getdf_matches.append((line_num, service_name, original_code))
    
    # 4. 匹配 insertDF()
    insertdf_regex = r'insertDF\s*\(\s*(?:["\']?.+?["\']?\s*,\s*)(\w+)(?:\s*,\s*.+?)?\s*\)'  
    for match in re.finditer(insertdf_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
        var_name = match.group(1).strip()
        start_pos = match.start()
        line_num = code_without_comments[:start_pos].count('\n') + 1
        original_code = match.group(0).strip()
        insertdf_matches.append((line_num, var_name, original_code))
    
    # 5. 匹配 insertIntoOverwrite()
    insertinto_regex = r'(\w+)\s*\.\s*insertIntoOverwrite\s*\('  
    for match in re.finditer(insertinto_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
        var_name = match.group(1).strip()
        start_pos = match.start()
        line_num = code_without_comments[:start_pos].count('\n') + 1
        original_code = match.group(0).strip()
        insertinto_matches.append((line_num, var_name, original_code))
    
    # 6. 匹配 WriteFileUtil.WriteHive
    writehive_regex = r'WriteFileUtil\s*\.\s*WriteHive\s*\(\s*.*?,\s*([\w_]+)\s*\)'  
    for match in re.finditer(writehive_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
        table_param = match.group(1).strip()
        final_table_name = table_param
        if table_param in variable_mapping:
            var_value = variable_mapping[table_param]
            value_match = re.search(r'["\'](.*?)["\']', var_value)
            final_table_name = value_match.group(1) if value_match else var_value
        start_pos = match.start()
        line_num = code_without_comments[:start_pos].count('\n') + 1
        original_code = match.group(0).strip()
        writehive_tables.append((line_num, final_table_name, original_code))
    
    # 7. 匹配 .write.xxx.saveAsTable() 
    saveastable_regex = r'(\w+)\s*\.\s*write\s*(?:\.\s*\w+\s*\([^)]*?\)\s*)*\.\s*saveAsTable\s*\(\s*([^)]+?)\s*\)'
    for match in re.finditer(saveastable_regex, code_without_comments, flags=re.DOTALL | re.IGNORECASE):
        table_param = match.group(2).strip()
        final_table_name = table_param
        if table_param in variable_mapping:
            var_value = variable_mapping[table_param].strip()
            logging.debug(f"saveAsTable参数'{table_param}'是变量，对应值：{var_value}")
            value_match = re.search(r'["\'](.*?)["\']', var_value, flags=re.DOTALL)
            final_table_name = value_match.group(1).strip() if value_match else var_value
        else:
            quote_match = re.search(r'["\'](.*?)["\']', table_param, flags=re.DOTALL)
            final_table_name = quote_match.group(1).strip() if quote_match else table_param
            logging.debug(f"saveAsTable参数'{table_param}'不是变量，解析后表名：{final_table_name}")

        start_pos = match.start()
        line_num = code_without_comments[:start_pos].count('\n') + 1
        original_code = match.group(0).strip()
        saveastable_tables.append((line_num, final_table_name, original_code))

    return {
        'table_names': table_names,
        'getdf_matches': getdf_matches,
        'insertdf_matches': insertdf_matches,
        'insertinto_matches': insertinto_matches,
        'writehive_tables': writehive_tables,
        'service_mapping': service_mapping,
        'select_insertinto_tables': select_insertinto_tables,
        'saveastable_tables': saveastable_tables
    }


def init_service_cache(db_config):
    """一次性加载所有Service->表名映射到内存，避免重复数据库查询"""
    service_cache = {}
    connection = None
    try:
        connection = pymysql.connect(**db_config, cursorclass=DictCursor)
        with connection.cursor() as cursor:
            
            sql = "SELECT service_name, full_table_name FROM service_dao_info"
            cursor.execute(sql)
            results = cursor.fetchall()
            for row in results:
                
                service_cache[row['service_name']] = row['full_table_name']
        logging.info(f"Service缓存初始化完成，共加载 {len(service_cache)} 个Service映射")
    except pymysql.MySQLError as e:
        logging.error(f"Service缓存初始化失败: {str(e)}")
    finally:
        if connection:
            connection.close()
    return service_cache


def process_single_file(file_path, service_cache):
    """处理单个Scala文件，返回该文件的血缘数据（用于后续批量插入）"""
    file_basename = os.path.basename(file_path)
    file_lineage_data = []  

    try:
        with open(file_path, 'r', encoding='utf-8') as file:
            scala_code = file.read()
        code_without_comments = remove_comments(scala_code)
        code_lines = code_without_comments.split('\n')
        variable_mapping = extract_all_variables(code_lines)
        patterns_result = find_specific_patterns(code_lines, variable_mapping, code_without_comments)
        service_mapping = patterns_result['service_mapping']

        getdf_services = []
        for _, var_info, _ in patterns_result['getdf_matches']:
            if var_info.startswith("new "):
                getdf_services.append(var_info.split("new ")[1])
            elif var_info in service_mapping:
                getdf_services.append(service_mapping[var_info])
        getdf_services = list(set(getdf_services))

        insertdf_services = [service_mapping[var] for _, var, _ in patterns_result['insertdf_matches'] if var in service_mapping]
        insertdf_services = list(set(insertdf_services))

        insertinto_services = [service_mapping[var] for _, var, _ in patterns_result['insertinto_matches'] if var in service_mapping]
        insertinto_services = list(set(insertinto_services))

        # 收集上游表
        upstream_tables = set()
        # 1. spark.read.table 相关
        for _, table_name, _ in patterns_result['table_names']:
            if table_name:
                upstream_tables.add(table_name)
        # 2. getDF 相关Service
        for service in getdf_services:
            if service.startswith("SparkDynamicService("):
                continue
            service_name = service.rstrip('()') 
            table_name = service_cache.get(service_name, service) 
            upstream_tables.add(table_name)

        # 收集下游表
        downstream_tables = set()
        # 1. insertDF 相关Service
        for service in insertdf_services:
            if service.startswith("SparkDynamicService("):
                param_match = re.search(r'SparkDynamicService\((.*?)\)', service, flags=re.DOTALL)
                table_name = parse_spark_dynamic_table(param_match.group(1).strip(), variable_mapping) if param_match else f"ERROR_{service}"
                downstream_tables.add(table_name)
            else:
                service_name = service.rstrip('()')
                table_name = service_cache.get(service_name, service)
                downstream_tables.add(table_name)
        # 2. insertIntoOverwrite 相关Service
        for service in insertinto_services:
            if service.startswith("SparkDynamicService("):
                continue
            service_name = service.rstrip('()')
            table_name = service_cache.get(service_name, service)
            downstream_tables.add(table_name)
        # 3. 其他写入方式（WriteHive/select+insertInto/saveAsTable）
        for _, tn, _ in patterns_result['writehive_tables'] + patterns_result['select_insertinto_tables'] + patterns_result['saveastable_tables']:
            if tn:
                downstream_tables.add(tn)

        # 输出当前文件分析日志
        # logging.info(f"\n{'='*50} 开始分析文件：{file_path} {'='*50}")
        # logging.info(f"【{file_basename}】上游表：{sorted(upstream_tables) if upstream_tables else '无'}")
        # logging.info(f"【{file_basename}】下游表：{sorted(downstream_tables) if downstream_tables else '无'}")

        # 构建当前文件的血缘数据
        upstream_list = list(upstream_tables)
        downstream_list = list(downstream_tables)
        if upstream_list and downstream_list:
            for up in upstream_list:
                for down in downstream_list:
                    file_lineage_data.append((up, down, file_basename))
        elif upstream_list:
            file_lineage_data.extend([(up, "", file_basename) for up in upstream_list])
        elif downstream_list:
            file_lineage_data.extend([("", down, file_basename) for down in downstream_list])
        else:
            file_lineage_data.append(("", "", file_basename))

        # logging.info(f"【{file_basename}】分析完成，生成 {len(file_lineage_data)} 条血缘记录")
        return file_lineage_data

    except Exception as e:
        logging.error(f"【{file_basename}】处理失败: {str(e)}", exc_info=True)
        return []

# 多线程处理文件
def scan_and_process_directory(root_dir, service_cache, max_workers=4):
    """扫描目录并并行处理所有Scala文件，返回汇总的血缘数据"""
    # 收集所有Scala文件路径（单线程遍历，避免多线程IO竞争）
    scala_files = []
    if not os.path.isdir(root_dir):
        logging.error(f"目录不存在：{root_dir}")
        return []
    for dirpath, _, filenames in os.walk(root_dir):
        for filename in filenames:
            if filename.endswith(".scala"):
                scala_files.append(os.path.join(dirpath, filename))
    logging.info(f"在目录【{root_dir}】中找到 {len(scala_files)} 个Scala文件")

    if not scala_files:
        return []

    # 多线程处理文件
    all_lineage_data = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=max_workers) as executor:
        results = executor.map(
            lambda file_path: process_single_file(file_path, service_cache),
            scala_files
        )
        for file_data in results:
            if file_data:
                all_lineage_data.extend(file_data)

    logging.info(f"目录【{root_dir}】并行处理完成，汇总 {len(all_lineage_data)} 条血缘记录")
    return all_lineage_data

# 批量插入数据库
def insert_result_to_db(data_list, db_config, result_table="table_lineage_scala"):
    if not data_list:
        logging.info("无血缘数据可插入")
        return
    connection = None
    try:
        connection = pymysql.connect(**db_config, cursorclass=DictCursor)
        with connection.cursor() as cursor:
            insert_sql = f"""
                INSERT IGNORE INTO {result_table} (upstream_table, downstream_table, source_file)
                VALUES (%s, %s, %s)
            """
            cursor.executemany(insert_sql, data_list)
        connection.commit()
        logging.info(f"成功批量插入 {len(data_list)} 条血缘数据到表【{result_table}】")
    except pymysql.MySQLError as e:
        if connection:
            connection.rollback()
        logging.error(f"批量插入血缘数据失败: {str(e)}")
    finally:
        if connection:
            connection.close()


def extract_lineage():     
    init_logging()
    logging.info('程序运行中............')
    # 配置参数
    root_directory = [  
        "D:\\Notes\\visualizer_GUI\\my_local_repo\\dw-scope-salecard\\salecard-service\\src\\main\\scala\\com\\junbo\\dw\\scope",
        "D:\\Notes\\visualizer_GUI\\my_local_repo\\dw-scope-landingpage\\landingpage-service\\src\\main\\scala\\com\\junbo\\dw\\scope\\landingpage",
        "D:\\Notes\\visualizer_GUI\\my_local_repo\\dw-scope-media\\media-service\\src\\main\\scala\\com\\junbo\\dw\\scope\\media",
        "D:\\Notes\\visualizer_GUI\\my_local_repo\\dw-scope-finance\\finance-service\\src\\main\\scala\\com\\junbo\\dw\\scope",
        "D:\\Notes\\visualizer_GUI\\my_local_repo\\dw-scope-useroperation\\useroperation-service\\src\\main\\scala\\com\\junbo\\dw\\scope",
        "D:\\Notes\\visualizer_GUI\\my_local_repo\\dw-scope-newenegry\\newenegry-service\\src\\main\\scala\\com\\junbo\\dw\\scope",
        "D:\\Notes\\visualizer_GUI\\my_local_repo\\dw-scope-data-warehouse\\data-warehouse-service\\src\\main\\scala\\com\\junbo\\dw\\scope\\txy" 
    ]
    db_config = {
        'host': 'localhost',    
        'user': 'root',         
        'password': 'root',     
        'database': 'service_dao'     
    }
    MAX_WORKERS = 10

    # 清空历史数据
    logging.info("开始清空历史血缘数据")
    try:
        with pymysql.connect(**db_config, cursorclass=DictCursor) as conn:
            with conn.cursor() as cursor:
                cursor.execute("DELETE FROM table_lineage_scala")
            conn.commit()
        logging.info("历史数据清空完成")
    except pymysql.MySQLError as e:
        logging.error(f"清空历史数据失败: {str(e)}")

    # 初始化Service缓存
    service_cache = init_service_cache(db_config)

    # 并行处理所有目录的Scala文件，收集血缘数据
    all_lineage_data = []
    for root_dir in root_directory:
        dir_data = scan_and_process_directory(root_dir, service_cache, MAX_WORKERS)
        all_lineage_data.extend(dir_data)

    # 批量插入所有血缘数据
    insert_result_to_db(all_lineage_data, db_config)

    logging.info("运行结束")

# if __name__ == "__main__":