import os
import subprocess
import time
import schedule
import logging
from datetime import datetime
from urllib.parse import urlparse, urlunparse, quote
import configparser
from cryptography.fernet import Fernet
# 导入两个提取函数
from extract_service_dao_infoV9 import extract_service_dao
from extract_lineage_from_scalaV11 import extract_lineage

def get_config_dir():
    """获取当前脚本目录下的 config 文件夹路径（若不存在则报错）"""
    script_dir = os.path.dirname(os.path.abspath(__file__))
    config_dir = os.path.join(script_dir, "config")
    
    if not os.path.exists(config_dir):
        raise FileNotFoundError(
            f"未找到 config 文件夹！请在脚本目录下创建 'config' 文件夹，路径应为：{config_dir}"
        )
    return config_dir

def setup_logging():
    """配置日志系统，日志文件保存到 D:\\Notes\\visualizer_GUI\\log\\vg.log"""
    log_format = "%(asctime)s - %(levelname)s - %(message)s"
    log_file = r"D:\Notes\visualizer_GUI\log\vg.log" 
    log_dir = os.path.dirname(log_file)
    
    os.makedirs(log_dir, exist_ok=True)
    
    logging.basicConfig(
        level=logging.INFO,
        format=log_format,
        handlers=[
            logging.FileHandler(log_file, encoding="utf-8"),
            logging.StreamHandler()
        ]
    )
    logging.info(f"日志系统已初始化，日志文件路径：{log_file}")

def load_key():
    """从 config 文件夹加载加密密钥（secret.key）"""
    config_dir = get_config_dir()
    key_path = os.path.join(config_dir, "secret.key")
    
    if not os.path.exists(key_path):
        raise FileNotFoundError(f"密钥文件不存在！请将 secret.key 放入 config 文件夹，路径应为：{key_path}")
    
    try:
        with open(key_path, "rb") as key_file:
            logging.info(f"成功从 config 文件夹读取密钥：{key_path}")
            return key_file.read()
    except Exception as e:
        raise Exception(f"读取密钥失败（路径：{key_path}）：{str(e)}")

def decrypt_message(encrypted_message, key):
    """解密信息"""
    fernet = Fernet(key)
    return fernet.decrypt(encrypted_message.encode()).decode()

def load_credentials():
    """从 config 文件夹的配置文件加载并解密凭据（git_config.ini）"""
    try:
        key = load_key()
        config_dir = get_config_dir()
        config_path = os.path.join(config_dir, "git_config.ini")
        
        if not os.path.exists(config_path):
            raise FileNotFoundError(f"配置文件不存在！请将 git_config.ini 放入 config 文件夹，路径应为：{config_path}")
        
        config = configparser.ConfigParser()
        config.read(config_path, encoding="utf-8")
        
        if "credentials" not in config.sections():
            raise ValueError(f"配置文件 {config_path} 中缺少 'credentials' 配置段")
        
        encrypted_user = config["credentials"]["username"]
        encrypted_pwd = config["credentials"]["password"]
        
        return (
            decrypt_message(encrypted_user, key),
            decrypt_message(encrypted_pwd, key)
        )
    except Exception as e:
        logging.error(f"加载凭据失败：{str(e)}")
        raise

def encode_credentials(username: str, password: str) -> tuple[str, str]:
    """对用户名和密码进行URL编码"""
    return quote(username, safe=''), quote(password, safe='')

def build_auth_url(repo_url: str, username: str, password: str) -> str:
    """构建带认证信息的HTTPS URL"""
    parsed = urlparse(repo_url)
    if parsed.scheme != 'https':
        raise ValueError("仅支持HTTPS协议的仓库")
    
    encoded_user, encoded_pwd = encode_credentials(username, password)
    auth_netloc = f"{encoded_user}:{encoded_pwd}@{parsed.netloc}"
    return urlunparse(parsed._replace(netloc=auth_netloc))

def get_repo_name_from_url(repo_url: str) -> str:
    """从仓库URL中提取仓库名称（作为专属文件夹名）"""
    parsed_url = urlparse(repo_url)
    repo_path = parsed_url.path
    repo_filename = os.path.basename(repo_path)
    repo_name = repo_filename.replace(".git", "") if repo_filename.endswith(".git") else repo_filename
    if not repo_name:
        repo_name = f"repo_{datetime.now().strftime('%Y%m%d%H%M%S')}"
    return repo_name

def sync_single_repo(repo_info, username, password):
    """同步单个仓库：在my_local_repo下创建仓库专属文件夹，再克隆/更新"""
    repo_url, base_local_dir, branch = repo_info
    repo_name = get_repo_name_from_url(repo_url)
    
    # 处理基础路径（my_local_repo）
    if not os.path.isabs(base_local_dir):
        script_dir = os.path.dirname(os.path.abspath(__file__))
        base_local_dir = os.path.join(script_dir, base_local_dir)
    if not os.path.exists(base_local_dir):
        os.makedirs(base_local_dir)
        logging.info(f"基础文件夹不存在，已自动创建：{base_local_dir}")
    
    final_local_path = os.path.join(base_local_dir, repo_name)
    logging.info(f"开始同步仓库：{repo_url}")
    logging.info(f"配置：分支={branch}，基础路径={base_local_dir}，专属文件夹={repo_name}，最终路径={final_local_path}")
    
    try:
        auth_url = build_auth_url(repo_url, username, password)
    except ValueError as e:
        logging.error(f"仓库 {repo_url} 认证配置错误：{str(e)}")
        return

    # 克隆或拉取仓库
    if not os.path.exists(final_local_path):
        try:
            logging.info(f"仓库专属文件夹不存在，开始克隆到 {final_local_path}...")
            result = subprocess.run(
                ["git", "clone", "-b", branch, auth_url, final_local_path],
                check=True,
                capture_output=True,
                text=True
            )
            logging.info(f"仓库 {repo_url} 克隆成功：{result.stdout.strip()}")
        except subprocess.CalledProcessError as e:
            logging.error(f"仓库 {repo_url} 克隆失败：{e.stderr.strip()}")
        return
    if not os.path.isdir(os.path.join(final_local_path, ".git")):
        logging.error(f"错误：{final_local_path} 不是Git仓库，跳过同步")
        return
    
    try:
        subprocess.run(
            ["git", "remote", "set-url", "origin", auth_url],
            cwd=final_local_path,
            check=True,
            capture_output=True,
            text=True
        )
        logging.info(f"仓库 {repo_url} 远程地址已更新")
        result = subprocess.run(
            ["git", "pull", "origin", branch],
            cwd=final_local_path,
            check=True,
            capture_output=True,
            text=True
        )
        logging.info(f"仓库 {repo_url} 拉取成功：{result.stdout.strip()}")
    except subprocess.CalledProcessError as e:
        logging.error(f"仓库 {repo_url} 操作失败：{e.stderr.strip()}")
    
    logging.info(f"仓库 {repo_url} 同步结束\n")

def sync_all_repos(repos, username, password):
    """同步所有仓库"""
    logging.info("===== 【步骤1/3】开始批量同步所有Git仓库 =====")
    for repo in repos:
        sync_single_repo(repo, username, password)
    logging.info("===== 【步骤1/3】所有Git仓库同步结束 =====")

def run_full_pipeline(repos, username, password):
    """完整流程：Git同步 → Service-DAO提取 → 血缘提取"""
    try:
        # 步骤1：执行Git仓库同步
        sync_all_repos(repos, username, password)
        time.sleep(1)
        # 步骤2：执行Service-DAO信息提取
        logging.info("===== 【步骤2/3】开始执行Service-DAO信息提取 =====")        
        extract_service_dao()
        logging.info("===== 【步骤2/3】Service-DAO信息提取完成 =====")
        time.sleep(1)
        # 步骤3：执行血缘信息提取（无需额外参数，内部已配置路径）
        logging.info("===== 【步骤3/3】开始执行血缘信息提取 =====")
        extract_lineage()  # 调用血缘提取函数
        logging.info("===== 【步骤3/3】血缘信息提取完成 =====")
        
        logging.info("本次完整流程（同步→提取→血缘）执行完成！\n")
    
    except Exception as e:
        logging.error(f"完整流程执行失败：{str(e)}", exc_info=True)
        raise

def start_scheduler(repos, username, password):
    """启动定时任务（执行完整流程）"""
    # 每天凌晨3点执行完整流程
    schedule.every().day.at("03:00").do(
        run_full_pipeline,  
        repos=repos,
        username=username,
        password=password
    )
    
    logging.info("定时任务已启动，将在每天北京时间03:00自动执行完整流程（Git同步→Service-DAO提取→血缘提取）")
    logging.info(f"当前时间: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
    logging.info("按Ctrl+C停止程序...")
    
    # 首次运行立即执行完整流程
    logging.info("首次运行，立即执行完整流程...")
    run_full_pipeline(repos, username, password)
    
    # 保持程序运行
    try:
        while True:
            schedule.run_pending()
            time.sleep(3600)  
    except KeyboardInterrupt:
        logging.info("\n程序已手动停止")

def auto_pull():
    # 初始化日志
    setup_logging()
    
    # 加载Git凭据
    username, password = load_credentials()
    
    # 仓库配置列表
    REPOS = [
        (
            "https://git.gzjunbo.net/junbo/dw-scope-salecard.git",
            "./my_local_repo",  
            "develop-spark3"
        ),
        (
            "https://git.gzjunbo.net/junbo/dw-analytics-framework.git", 
            "./my_local_repo",
            "develop-spark3"
        ),
        (
            "https://git.gzjunbo.net/junbo/dw-scope-mcn.git",
            "./my_local_repo",
            "develop-spark3"
        ),
        (
            "https://git.gzjunbo.net/junbo/dw-scope-finance.git",
            "./my_local_repo",
            "develop-spark3"
        ),
        (
            "https://git.gzjunbo.net/junbo/dw-scope-landingpage.git",
            "./my_local_repo",
            "develop-spark3"
        ),
        (
            "https://git.gzjunbo.net/junbo/dw-scope-media.git",
            "./my_local_repo",
            "develop-spark3"
        ),
        (
            "https://git.gzjunbo.net/junbo/dw-scope-newenegry.git",
            "./my_local_repo",
            "develop-spark3"
        ),
        (
            "https://git.gzjunbo.net/junbo/dw-scope-useroperation.git",
            "./my_local_repo",
            "develop-spark3"
        ),
        (
            "https://git.gzjunbo.net/junbo/dw-scope-data-warehouse.git",
            "./my_local_repo",
            "develop-spark3"
        )
    ]

    # 启动定时任务
    start_scheduler(REPOS, username, password)
