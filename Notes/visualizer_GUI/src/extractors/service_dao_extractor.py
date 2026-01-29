"""
Service-DAO Extractor for extracting Service and DAO mappings
"""
import os
import logging
from typing import List, Dict, Any
from .scala_parser import ScalaParser

logger = logging.getLogger(__name__)


class ServiceDAOExtractor:
    """Extracts Service-DAO-Table mappings from Scala code"""

    def __init__(self, parser: ScalaParser):
        """
        Initialize Service-DAO extractor

        Args:
            parser: Scala parser instance
        """
        self.parser = parser

    def scan_directory(self, directory: str, extensions: tuple = ('.scala',)) -> List[str]:
        """
        Recursively scan directory for Scala files

        Args:
            directory: Directory to scan
            extensions: File extensions to include

        Returns:
            List of file paths
        """
        scala_files = []

        if not os.path.exists(directory):
            logger.warning(f"Directory not found: {directory}")
            return scala_files

        for root, dirs, files in os.walk(directory):
            for file in files:
                if file.endswith(extensions):
                    file_path = os.path.join(root, file)
                    scala_files.append(file_path)

        logger.info(f"Found {len(scala_files)} Scala files in {directory}")
        return scala_files

    def extract_service_info(self, base_path: str) -> List[Dict[str, Any]]:
        """
        Extract Service information from dw-analytics-service directory

        Args:
            base_path: Base path to dw-analytics-framework repository

        Returns:
            List of service info dictionaries
        """
        service_dir = os.path.join(base_path, 'dw-analytics-service')
        service_files = self.scan_directory(service_dir)

        service_info = []

        for file_path in service_files:
            try:
                with open(file_path, 'r', encoding='utf-8') as f:
                    code = f.read()

                # Check if this is a Service file
                if not self.parser.is_service_file(code):
                    continue

                # Extract Service-DAO mapping
                mapping = self.parser.extract_service_dao_mapping(code)
                if mapping:
                    service_name, dao_name = mapping

                    # Get relative file path
                    rel_path = os.path.relpath(file_path, base_path)
                    source_file = f"dw-analytics-framework:{rel_path}"

                    service_info.append({
                        'service_name': service_name,
                        'dao_name': dao_name,
                        'source_file': source_file
                    })

                    logger.debug(f"Extracted Service: {service_name} -> {dao_name}")

            except Exception as e:
                logger.error(f"Error processing {file_path}: {e}")

        logger.info(f"Extracted {len(service_info)} Service definitions")
        return service_info

    def extract_dao_info(self, base_path: str) -> List[Dict[str, Any]]:
        """
        Extract DAO information from dw-analytics-dao directory

        Args:
            base_path: Base path to dw-analytics-framework repository

        Returns:
            List of DAO info dictionaries
        """
        dao_dir = os.path.join(base_path, 'dw-analytics-dao')
        dao_files = self.scan_directory(dao_dir)

        dao_info = []

        for file_path in dao_files:
            try:
                with open(file_path, 'r', encoding='utf-8') as f:
                    code = f.read()

                # Check if this is a DAO file
                if not self.parser.is_dao_file(code):
                    continue

                # Extract DAO class name
                class_name = self.parser.extract_class_name(code)
                if not class_name or not class_name.endswith('Dao'):
                    continue

                # Extract DAO fields
                fields = self.parser.extract_dao_fields(code)

                if fields:
                    dao_info.append({
                        'dao_name': class_name,
                        'table_name_cn': fields.get('TABLE', ''),
                        'full_table_name': fields.get('FULL_TABLE_NAME', ''),
                        'idc_full_table_name': fields.get('IDC_FULL_TABLE_NAME', ''),
                        'ali_table_name': fields.get('ALI_TABLE_NAME', ''),
                        'tx_table_name': fields.get('TX_TABLE_NAME', ''),
                        'fineBiTableName': fields.get('fineBiTableName', '')
                    })

                    logger.debug(f"Extracted DAO: {class_name}")

            except Exception as e:
                logger.error(f"Error processing {file_path}: {e}")

        logger.info(f"Extracted {len(dao_info)} DAO definitions")
        return dao_info

    def merge_service_dao_info(self, service_info: List[Dict[str, Any]],
                               dao_info: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
        """
        Merge Service and DAO information

        Args:
            service_info: List of service info dictionaries
            dao_info: List of DAO info dictionaries

        Returns:
            List of merged service_dao_info dictionaries
        """
        # Create DAO lookup dictionary
        dao_lookup = {dao['dao_name']: dao for dao in dao_info}

        merged_info = []

        for service in service_info:
            dao_name = service['dao_name']

            if dao_name in dao_lookup:
                dao = dao_lookup[dao_name]

                merged_info.append({
                    'dao_name': dao_name,
                    'service_name': service['service_name'],
                    'table_name_cn': dao['table_name_cn'],
                    'full_table_name': dao['full_table_name'],
                    'idc_full_table_name': dao['idc_full_table_name'],
                    'ali_table_name': dao['ali_table_name'],
                    'tx_table_name': dao['tx_table_name'],
                    'fineBiTableName': dao['fineBiTableName']
                })
            else:
                logger.warning(f"DAO not found for Service: {service['service_name']} -> {dao_name}")

        logger.info(f"Merged {len(merged_info)} Service-DAO mappings")
        return merged_info

    def extract_all(self, base_path: str) -> tuple:
        """
        Extract all Service-DAO information

        Args:
            base_path: Base path to dw-analytics-framework repository

        Returns:
            Tuple of (service_info, dao_info, service_dao_info)
        """
        logger.info(f"Extracting Service-DAO information from {base_path}")

        service_info = self.extract_service_info(base_path)
        dao_info = self.extract_dao_info(base_path)
        service_dao_info = self.merge_service_dao_info(service_info, dao_info)

        return service_info, dao_info, service_dao_info
