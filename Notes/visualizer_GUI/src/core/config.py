"""
Configuration Manager with logging setup
"""
import logging
from logging.handlers import RotatingFileHandler
import os
from typing import Dict, Any
import configparser


def setup_logging(log_file: str = 'log/vg.log',
                  max_bytes: int = 10*1024*1024,
                  backup_count: int = 5,
                  level: str = 'INFO') -> None:
    """
    Setup logging with rotation

    Args:
        log_file: Path to log file
        max_bytes: Maximum log file size in bytes (default: 10MB)
        backup_count: Number of backup files to keep (default: 5)
        level: Logging level (default: INFO)
    """
    # Create log directory if not exists
    log_dir = os.path.dirname(log_file)
    if log_dir and not os.path.exists(log_dir):
        os.makedirs(log_dir)

    # Create rotating file handler
    file_handler = RotatingFileHandler(
        log_file,
        maxBytes=max_bytes,
        backupCount=backup_count,
        encoding='utf-8'
    )

    # Create console handler
    console_handler = logging.StreamHandler()

    # Create formatter
    formatter = logging.Formatter(
        '%(asctime)s - %(name)s - %(levelname)s - %(message)s',
        datefmt='%Y-%m-%d %H:%M:%S'
    )

    file_handler.setFormatter(formatter)
    console_handler.setFormatter(formatter)

    # Setup root logger
    root_logger = logging.getLogger()
    root_logger.setLevel(getattr(logging, level.upper()))
    root_logger.addHandler(file_handler)
    root_logger.addHandler(console_handler)

    logging.info(f"Logging initialized: {log_file} (max: {max_bytes} bytes, backups: {backup_count})")


class ConfigManager:
    """Configuration manager for application settings"""

    def __init__(self, config_file: str = 'config/git_config.ini'):
        """
        Initialize configuration manager

        Args:
            config_file: Path to configuration file
        """
        self.config_file = config_file
        self.config = configparser.ConfigParser()

        if os.path.exists(config_file):
            self.config.read(config_file, encoding='utf-8')
            logging.info(f"Configuration loaded: {config_file}")
        else:
            logging.warning(f"Configuration file not found: {config_file}")

    def get_database_config(self) -> Dict[str, Any]:
        """
        Get database configuration

        Returns:
            Database configuration dictionary
        """
        if 'database' in self.config:
            return {
                'host': self.config.get('database', 'host', fallback='localhost'),
                'port': self.config.getint('database', 'port', fallback=3306),
                'user': self.config.get('database', 'user', fallback='root'),
                'password': self.config.get('database', 'password', fallback='root'),
                'database': self.config.get('database', 'database', fallback='service_dao')
            }
        else:
            # Default configuration
            return {
                'host': 'localhost',
                'port': 3306,
                'user': 'root',
                'password': 'root',
                'database': 'service_dao'
            }

    def get_git_config(self) -> Dict[str, Any]:
        """
        Get Git configuration

        Returns:
            Git configuration dictionary
        """
        if 'git' in self.config:
            return {
                'username': self.config.get('git', 'username', fallback=''),
                'password': self.config.get('git', 'password', fallback=''),
                'base_url': self.config.get('git', 'base_url', fallback='https://git.gzjunbo.net/junbo'),
                'branch': self.config.get('git', 'branch', fallback='develop-spark3'),
                'local_base_path': self.config.get('git', 'local_base_path', fallback='./my_local_repo')
            }
        else:
            return {
                'username': '',
                'password': '',
                'base_url': 'https://git.gzjunbo.net/junbo',
                'branch': 'develop-spark3',
                'local_base_path': './my_local_repo'
            }

    def get_web_config(self) -> Dict[str, Any]:
        """
        Get web application configuration

        Returns:
            Web configuration dictionary
        """
        if 'web' in self.config:
            return {
                'port': self.config.getint('web', 'port', fallback=8051),
                'cache_ttl': self.config.getint('web', 'cache_ttl', fallback=1800),
                'debug': self.config.getboolean('web', 'debug', fallback=False)
            }
        else:
            return {
                'port': 8051,
                'cache_ttl': 1800,
                'debug': False
            }

    def get_scheduler_config(self) -> Dict[str, Any]:
        """
        Get scheduler configuration

        Returns:
            Scheduler configuration dictionary
        """
        if 'scheduler' in self.config:
            return {
                'run_time': self.config.get('scheduler', 'run_time', fallback='03:00'),
                'timezone': self.config.get('scheduler', 'timezone', fallback='Asia/Shanghai'),
                'run_on_startup': self.config.getboolean('scheduler', 'run_on_startup', fallback=True)
            }
        else:
            return {
                'run_time': '03:00',
                'timezone': 'Asia/Shanghai',
                'run_on_startup': True
            }

    def get_repos(self) -> list:
        """
        Get list of Git repositories to sync

        Returns:
            List of repository names
        """
        return [
            'dw-analytics-framework',
            'dw-scope-salecard',
            'dw-scope-mcn',
            'dw-scope-finance',
            'dw-scope-landingpage',
            'dw-scope-media',
            'dw-scope-newenegry',
            'dw-scope-useroperation',
            'dw-scope-data-warehouse'
        ]
