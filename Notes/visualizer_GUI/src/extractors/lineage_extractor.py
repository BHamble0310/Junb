"""
Lineage Extractor for extracting table dependencies with multi-threading
Fully compatible with original extraction logic including Service cache
"""
import os
import logging
import re
from typing import List, Dict, Any, Set, Tuple
from concurrent.futures import ThreadPoolExecutor, as_completed
from .scala_parser import ScalaParser

logger = logging.getLogger(__name__)


class LineageExtractor:
    """Extracts table lineage from Scala/Spark code with multi-threading and Service cache"""

    # Business domain repositories to scan
    BUSINESS_REPOS = [
        'dw-scope-salecard',
        'dw-scope-landingpage',
        'dw-scope-media',
        'dw-scope-finance',
        'dw-scope-useroperation',
        'dw-scope-newenegry',
        'dw-scope-data-warehouse'
    ]

    def __init__(self, parser: ScalaParser, max_workers: int = 10):
        """
        Initialize lineage extractor

        Args:
            parser: Scala parser instance
            max_workers: Maximum number of worker threads (default: 10)
        """
        self.parser = parser
        self.max_workers = max_workers
        self.service_cache = {}  # Service name -> table name mapping

    def init_service_cache(self, db_manager) -> None:
        """
        Initialize Service cache from database

        Args:
            db_manager: Database manager instance
        """
        try:
            query = "SELECT service_name, full_table_name FROM service_dao_info"
            results = db_manager.execute_query(query)

            for row in results:
                service_name = row['service_name']
                table_name = row['full_table_name']
                if service_name and table_name:
                    self.service_cache[service_name] = table_name

            logger.info(f"Service cache initialized: {len(self.service_cache)} mappings loaded")

        except Exception as e:
            logger.error(f"Failed to initialize Service cache: {e}")
            self.service_cache = {}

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

        logger.debug(f"Found {len(scala_files)} Scala files in {directory}")
        return scala_files

    def extract_lineage_from_file(self, file_path: str, repo_name: str) -> List[Tuple[str, str, str]]:
        """
        Extract lineage from a single file

        Args:
            file_path: Path to Scala file
            repo_name: Repository name

        Returns:
            List of tuples (upstream_table, downstream_table, source_file)
        """
        try:
            with open(file_path, 'r', encoding='utf-8') as f:
                scala_code = f.read()

            # Get relative file path
            file_name = os.path.basename(file_path)
            source_file = f"{repo_name}:{file_name}"

            # Remove comments
            code_without_comments = self.parser.remove_comments(scala_code)

            # Extract variables
            code_lines = code_without_comments.split('\n')
            variable_mapping = self.parser.extract_all_variables(code_lines)

            # Extract Service mappings
            service_mapping = self.parser.extract_service_classes(variable_mapping)

            # Extract upstream tables
            upstream_tables = set()

            # 1. spark.read.table() and spark.table()
            upstream_from_spark = self.parser.extract_upstream_tables(code_without_comments, variable_mapping)
            upstream_tables.update(upstream_from_spark)

            # 2. getDF() calls
            getdf_calls = self.parser.extract_getdf_calls(code_without_comments, variable_mapping)
            for service_identifier, _ in getdf_calls:
                # Check if it's a direct call
                if service_identifier.startswith("new "):
                    service_name = service_identifier.split("new ")[1].rstrip('()')
                # Check if it's a variable
                elif service_identifier in service_mapping:
                    service_info = service_mapping[service_identifier]

                    # Handle SparkDynamicService
                    if service_info.startswith("SparkDynamicService("):
                        continue  # Skip SparkDynamicService for upstream

                    service_name = service_info.rstrip('()')
                else:
                    continue

                # Lookup table name from cache
                if service_name in self.service_cache:
                    table_name = self.service_cache[service_name]
                    upstream_tables.add(table_name)
                else:
                    # Use service name as fallback
                    upstream_tables.add(service_name)

            # Extract downstream tables
            downstream_tables = set()

            # 1. Direct downstream patterns (WriteHive, saveAsTable, select+insertInto)
            downstream_from_patterns = self.parser.extract_downstream_tables(code_without_comments, variable_mapping)
            downstream_tables.update(downstream_from_patterns)

            # 2. insertDF() calls
            insertdf_calls = self.parser.extract_insertdf_calls(code_without_comments)
            for var_name, _ in insertdf_calls:
                if var_name in service_mapping:
                    service_info = service_mapping[var_name]

                    # Handle SparkDynamicService
                    if service_info.startswith("SparkDynamicService("):
                        param_match = re.search(r'SparkDynamicService\((.*?)\)', service_info, flags=re.DOTALL)
                        if param_match:
                            param = param_match.group(1).strip()
                            table_name = self.parser.parse_spark_dynamic_table(param, variable_mapping)
                            downstream_tables.add(table_name)
                    else:
                        service_name = service_info.rstrip('()')
                        # Lookup table name from cache
                        if service_name in self.service_cache:
                            table_name = self.service_cache[service_name]
                            downstream_tables.add(table_name)
                        else:
                            # Use service name as fallback
                            downstream_tables.add(service_name)

            # 3. insertIntoOverwrite() calls
            insertinto_calls = self.parser.extract_insertinto_calls(code_without_comments)
            for var_name, _ in insertinto_calls:
                if var_name in service_mapping:
                    service_info = service_mapping[var_name]

                    # Skip SparkDynamicService
                    if service_info.startswith("SparkDynamicService("):
                        continue

                    service_name = service_info.rstrip('()')
                    # Lookup table name from cache
                    if service_name in self.service_cache:
                        table_name = self.service_cache[service_name]
                        downstream_tables.add(table_name)
                    else:
                        # Use service name as fallback
                        downstream_tables.add(service_name)

            # Build lineage relationships
            lineage = []
            upstream_list = list(upstream_tables)
            downstream_list = list(downstream_tables)

            if upstream_list and downstream_list:
                # Create cartesian product
                for upstream in upstream_list:
                    for downstream in downstream_list:
                        lineage.append((upstream, downstream, source_file))
            elif upstream_list:
                # Only upstream tables found
                for upstream in upstream_list:
                    lineage.append((upstream, "", source_file))
            elif downstream_list:
                # Only downstream tables found
                for downstream in downstream_list:
                    lineage.append(("", downstream, source_file))
            else:
                # No tables found
                lineage.append(("", "", source_file))

            return lineage

        except Exception as e:
            logger.error(f"Error processing {file_path}: {e}")
            return []

    def extract_lineage_from_repo(self, repo_path: str, repo_name: str) -> List[Tuple[str, str, str]]:
        """
        Extract lineage from a repository

        Args:
            repo_path: Path to repository
            repo_name: Repository name

        Returns:
            List of tuples (upstream_table, downstream_table, source_file)
        """
        logger.info(f"Extracting lineage from {repo_name}")

        # Scan for Scala files
        scala_files = self.scan_directory(repo_path)

        if not scala_files:
            logger.warning(f"No Scala files found in {repo_name}")
            return []

        # Extract lineage from all files using thread pool
        all_lineage = []

        with ThreadPoolExecutor(max_workers=self.max_workers) as executor:
            # Submit all tasks
            future_to_file = {
                executor.submit(self.extract_lineage_from_file, file_path, repo_name): file_path
                for file_path in scala_files
            }

            # Collect results as they complete
            for future in as_completed(future_to_file):
                file_path = future_to_file[future]
                try:
                    lineage = future.result()
                    all_lineage.extend(lineage)
                except Exception as e:
                    logger.error(f"Error processing {file_path}: {e}")

        logger.info(f"Extracted {len(all_lineage)} lineage relationships from {repo_name}")
        return all_lineage

    def extract_all_lineage(self, base_path: str) -> List[Tuple[str, str, str]]:
        """
        Extract lineage from all business repositories

        Args:
            base_path: Base path to repositories

        Returns:
            List of tuples (upstream_table, downstream_table, source_file)
        """
        logger.info(f"Extracting lineage from {len(self.BUSINESS_REPOS)} repositories")

        all_lineage = []

        for repo_name in self.BUSINESS_REPOS:
            repo_path = os.path.join(base_path, repo_name)

            if not os.path.exists(repo_path):
                logger.warning(f"Repository not found: {repo_path}")
                continue

            lineage = self.extract_lineage_from_repo(repo_path, repo_name)
            all_lineage.extend(lineage)

        # Remove duplicates
        unique_lineage = list(set(all_lineage))

        logger.info(f"Total lineage relationships: {len(all_lineage)} ({len(unique_lineage)} unique)")
        return unique_lineage

    def deduplicate_lineage(self, lineage: List[Tuple[str, str, str]]) -> List[Dict[str, Any]]:
        """
        Deduplicate lineage and convert to dictionary format

        Args:
            lineage: List of tuples (upstream_table, downstream_table, source_file)

        Returns:
            List of lineage dictionaries
        """
        # Group by (upstream, downstream) and collect all source files
        lineage_map = {}

        for upstream, downstream, source_file in lineage:
            key = (upstream, downstream)

            if key not in lineage_map:
                lineage_map[key] = {
                    'upstream_table': upstream,
                    'downstream_table': downstream,
                    'source_files': set()
                }

            lineage_map[key]['source_files'].add(source_file)

        # Convert to list and join source files (limit length to avoid database errors)
        result = []
        for key, value in lineage_map.items():
            # Join source files and limit to 255 characters (typical VARCHAR limit)
            source_files_str = ', '.join(sorted(value['source_files']))
            if len(source_files_str) > 250:
                # Truncate and add ellipsis
                source_files_str = source_files_str[:247] + '...'

            result.append({
                'upstream_table': value['upstream_table'],
                'downstream_table': value['downstream_table'],
                'source_file': source_files_str
            })

        logger.info(f"Deduplicated to {len(result)} unique lineage relationships")
        return result
