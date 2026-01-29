"""
Scala Code Parser for extracting table dependencies
Fully compatible with original extraction logic
"""
import re
import logging
from typing import List, Set, Tuple, Optional, Dict

logger = logging.getLogger(__name__)


class ScalaParser:
    """Parser for Scala/Spark code to extract table dependencies"""

    # Pattern for Service class definition (original system compatible)
    SERVICE_PATTERN = r'class\s+(\w+Service)\s+extends\s+[^}]+?override\s+protected\s+val\s+dao\s*:\s*BaseHiveDao\s*\[.*?\]\s*=\s*new\s+(\w+)'

    # Pattern for DAO field definitions (with type declarations)
    DAO_FIELD_PATTERNS = {
        'TABLE': r'TABLE\s*:\s*String\s*=\s*"([^"]+)"',
        'FULL_TABLE_NAME': r'FULL_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"',
        'IDC_FULL_TABLE_NAME': r'IDC_FULL_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"',
        'ALI_TABLE_NAME': r'ALI_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"',
        'TX_TABLE_NAME': r'TX_TABLE_NAME\s*:\s*String\s*=\s*"([^"]+)"',
        'fineBiTableName': r'fineBiTableName\s*:\s*String\s*=\s*"([^"]+)"'
    }

    # Variable extraction patterns
    VARIABLE_PATTERNS = [
        r'(val|var)\s+(\w+)\s*:\s*(\w+)\s*=\s*(.*)',  # val x: Type = value
        r'(val|var)\s+(\w+)\s*=\s*(.*)',              # val x = value
        r'(val|var)\s+(\w+)\s*:\s*(\w+)'              # val x: Type
    ]

    def __init__(self):
        """Initialize Scala parser"""
        # Compile patterns for better performance
        self.service_pattern = re.compile(self.SERVICE_PATTERN, re.MULTILINE | re.DOTALL)
        self.dao_field_patterns = {
            field: re.compile(pattern, re.MULTILINE)
            for field, pattern in self.DAO_FIELD_PATTERNS.items()
        }
        self.variable_patterns = [re.compile(p) for p in self.VARIABLE_PATTERNS]

    def remove_comments(self, scala_code: str) -> str:
        """
        Remove Scala comments (multi-line and single-line)

        Args:
            scala_code: Scala source code

        Returns:
            Code without comments
        """
        # Remove multi-line comments /* ... */
        code_without_multiline = re.sub(r'/\*.*?\*/', '', scala_code, flags=re.DOTALL)
        # Remove single-line comments // ...
        code_without_comments = re.sub(r'//.*$', '', code_without_multiline, flags=re.MULTILINE)
        return code_without_comments

    def extract_all_variables(self, code_lines: List[str]) -> Dict[str, str]:
        """
        Extract all variable definitions from code

        Args:
            code_lines: List of code lines

        Returns:
            Dictionary mapping variable names to their values
        """
        variable_mapping = {}

        for line_num, line in enumerate(code_lines, 1):
            stripped_line = line.strip()
            if not stripped_line:
                continue

            for pattern in self.variable_patterns:
                match = pattern.search(stripped_line)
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

        logger.debug(f"Extracted {len(variable_mapping)} variables")
        return variable_mapping

    def extract_service_classes(self, variable_mapping: Dict[str, str]) -> Dict[str, str]:
        """
        Extract Service class mappings from variables

        Args:
            variable_mapping: Variable name to value mapping

        Returns:
            Dictionary mapping variable names to Service class names
        """
        service_mapping = {}

        for var_name, var_info in variable_mapping.items():
            # Handle SparkDynamicService
            match_dynamic = re.search(
                r'new\s+SparkDynamicService\s*\(\s*([^)]+?)\s*\)',
                var_info,
                flags=re.IGNORECASE
            )
            if match_dynamic:
                param = match_dynamic.group(1).strip()
                service_mapping[var_name] = f"SparkDynamicService({param})"
                continue

            # Handle new XXXService()
            match_new = re.search(r'new\s+(\w+Service)(\s*\(.*?\))?', var_info, flags=re.IGNORECASE)
            if match_new:
                service_mapping[var_name] = f"{match_new.group(1)}()"
                continue

            # Handle XXXService()
            match_apply = re.search(r'(\w+Service)\s*\(.*?\)', var_info, flags=re.IGNORECASE)
            if match_apply:
                service_mapping[var_name] = f"{match_apply.group(1)}()"
                continue

        logger.debug(f"Extracted {len(service_mapping)} service mappings")
        return service_mapping

    def parse_spark_dynamic_table(self, param_str: str, variable_mapping: Dict[str, str]) -> str:
        """
        Parse SparkDynamicService table name parameter

        Args:
            param_str: Parameter string
            variable_mapping: Variable name to value mapping

        Returns:
            Table name
        """
        # Check if parameter is a variable
        if param_str in variable_mapping:
            var_value = variable_mapping[param_str].strip()
            logger.debug(f"SparkDynamicService param '{param_str}' is variable, value: {var_value}")
        else:
            var_value = param_str.strip()
            logger.debug(f"SparkDynamicService param '{param_str}' is literal, using: {var_value}")

        # Extract quoted string
        quote_match = re.search(r'["\'](.*?)["\']', var_value, flags=re.DOTALL)
        if quote_match:
            table_name = quote_match.group(1).strip()
            logger.debug(f"Extracted table name from SparkDynamicService: {table_name}")
            return table_name
        else:
            logger.warning(f"SparkDynamicService param has no quotes, using raw value: {var_value}")
            return var_value

    def resolve_table_name(self, table_param: str, variable_mapping: Dict[str, str]) -> str:
        """
        Resolve table name from parameter (variable or literal)

        Args:
            table_param: Table parameter (variable name or literal)
            variable_mapping: Variable name to value mapping

        Returns:
            Resolved table name
        """
        final_table_name = table_param

        # Check if it's a variable
        if table_param in variable_mapping:
            var_value = variable_mapping[table_param]
            value_match = re.search(r'["\'](.*?)["\']', var_value)
            final_table_name = value_match.group(1) if value_match else var_value
        else:
            # Try to extract quoted string
            quote_match = re.search(r'["\'](.*?)["\']', table_param)
            final_table_name = quote_match.group(1) if quote_match else table_param

        return final_table_name

    def extract_upstream_tables(self, code: str, variable_mapping: Dict[str, str]) -> Set[str]:
        """
        Extract upstream table names from Scala code

        Args:
            code: Scala source code (without comments)
            variable_mapping: Variable name to value mapping

        Returns:
            Set of upstream table names
        """
        tables = set()

        # 1. spark.read.table()
        spark_read_regex = r'spark\s*\.\s*read\s*\.\s*table\s*\(\s*([^)]+?)\s*\)'
        for match in re.finditer(spark_read_regex, code, flags=re.DOTALL | re.IGNORECASE):
            table_param = match.group(1).strip()
            table_name = self.resolve_table_name(table_param, variable_mapping)
            if table_name:
                tables.add(table_name)

        # 2. spark.table()
        spark_table_regex = r'spark\s*\.\s*table\s*\(\s*([^)]+?)\s*\)'
        for match in re.finditer(spark_table_regex, code, flags=re.DOTALL | re.IGNORECASE):
            table_param = match.group(1).strip()
            table_name = self.resolve_table_name(table_param, variable_mapping)
            if table_name:
                tables.add(table_name)

        logger.debug(f"Extracted {len(tables)} upstream tables")
        return tables

    def extract_getdf_calls(self, code: str, variable_mapping: Dict[str, str]) -> List[Tuple[str, str]]:
        """
        Extract getDF() calls

        Args:
            code: Scala source code (without comments)
            variable_mapping: Variable name to value mapping

        Returns:
            List of (service_identifier, original_code) tuples
        """
        getdf_matches = []

        # 1. Variable call: someVar.getDF()
        getdf_var_regex = r'(\w+)\s*\.\s*getDF\s*\(\s*\)'
        for match in re.finditer(getdf_var_regex, code, flags=re.DOTALL | re.IGNORECASE):
            var_name = match.group(1).strip()
            original_code = match.group(0).strip()
            getdf_matches.append((var_name, original_code))

        # 2. Direct call: new XXXService().getDF()
        getdf_direct_regex = r'new\s+(\w+Service)\s*\(.*?\)\s*\.\s*getDF\s*\(\s*\)'
        for match in re.finditer(getdf_direct_regex, code, flags=re.DOTALL | re.IGNORECASE):
            service_name = f"new {match.group(1)}()"
            original_code = match.group(0).strip()
            getdf_matches.append((service_name, original_code))

        logger.debug(f"Extracted {len(getdf_matches)} getDF calls")
        return getdf_matches

    def extract_downstream_tables(self, code: str, variable_mapping: Dict[str, str]) -> Set[str]:
        """
        Extract downstream table names from Scala code

        Args:
            code: Scala source code (without comments)
            variable_mapping: Variable name to value mapping

        Returns:
            Set of downstream table names
        """
        tables = set()

        # 1. WriteFileUtil.WriteHive()
        writehive_regex = r'WriteFileUtil\s*\.\s*WriteHive\s*\(\s*.*?,\s*([\w_]+)\s*\)'
        for match in re.finditer(writehive_regex, code, flags=re.DOTALL | re.IGNORECASE):
            table_param = match.group(1).strip()
            table_name = self.resolve_table_name(table_param, variable_mapping)
            if table_name:
                tables.add(table_name)

        # 2. .write.xxx.saveAsTable() - with chain call support
        saveastable_regex = r'(\w+)\s*\.\s*write\s*(?:\.\s*\w+\s*\([^)]*?\)\s*)*\.\s*saveAsTable\s*\(\s*([^)]+?)\s*\)'
        for match in re.finditer(saveastable_regex, code, flags=re.DOTALL | re.IGNORECASE):
            table_param = match.group(2).strip()
            table_name = self.resolve_table_name(table_param, variable_mapping)
            if table_name:
                tables.add(table_name)

        # 3. select().insertInto() combination
        select_insert_regex = r'\.\s*select\s*\(\s*spark\.read\.table\s*\(\s*([^)]+?)\s*\)\.schema\.fieldNames\.map\(col\)\s*:\s*_\*\s*\)\s*.*?\.\s*insertInto\s*\(\s*\1\s*\)'
        for match in re.finditer(select_insert_regex, code, flags=re.DOTALL | re.IGNORECASE):
            table_param = match.group(1).strip()
            table_name = self.resolve_table_name(table_param, variable_mapping)
            if table_name:
                tables.add(table_name)

        logger.debug(f"Extracted {len(tables)} downstream tables")
        return tables

    def extract_insertdf_calls(self, code: str) -> List[Tuple[str, str]]:
        """
        Extract insertDF() calls

        Args:
            code: Scala source code (without comments)

        Returns:
            List of (variable_name, original_code) tuples
        """
        insertdf_matches = []

        # insertDF(xxx, varName, ...)
        insertdf_regex = r'insertDF\s*\(\s*(?:["\']?.+?["\']?\s*,\s*)(\w+)(?:\s*,\s*.+?)?\s*\)'
        for match in re.finditer(insertdf_regex, code, flags=re.DOTALL | re.IGNORECASE):
            var_name = match.group(1).strip()
            original_code = match.group(0).strip()
            insertdf_matches.append((var_name, original_code))

        logger.debug(f"Extracted {len(insertdf_matches)} insertDF calls")
        return insertdf_matches

    def extract_insertinto_calls(self, code: str) -> List[Tuple[str, str]]:
        """
        Extract insertIntoOverwrite() calls

        Args:
            code: Scala source code (without comments)

        Returns:
            List of (variable_name, original_code) tuples
        """
        insertinto_matches = []

        # varName.insertIntoOverwrite()
        insertinto_regex = r'(\w+)\s*\.\s*insertIntoOverwrite\s*\('
        for match in re.finditer(insertinto_regex, code, flags=re.DOTALL | re.IGNORECASE):
            var_name = match.group(1).strip()
            original_code = match.group(0).strip()
            insertinto_matches.append((var_name, original_code))

        logger.debug(f"Extracted {len(insertinto_matches)} insertIntoOverwrite calls")
        return insertinto_matches

    def extract_service_dao_mapping(self, code: str) -> Optional[Tuple[str, str]]:
        """
        Extract Service -> DAO mapping from Scala code

        Args:
            code: Scala source code

        Returns:
            Tuple of (service_name, dao_name) or None if not found
        """
        match = self.service_pattern.search(code)
        if match:
            service_name = match.group(1)
            dao_name = match.group(2)
            logger.debug(f"Found Service-DAO mapping: {service_name} -> {dao_name}")
            return service_name, dao_name

        return None

    def extract_dao_fields(self, code: str) -> dict:
        """
        Extract DAO field values from Scala code

        Args:
            code: Scala source code

        Returns:
            Dictionary of field values
        """
        # Remove comments first
        code_without_multiline = re.sub(r'/\*.*?\*/', '', code, flags=re.DOTALL)
        code_without_comments = re.sub(r'//.*$', '', code_without_multiline, flags=re.MULTILINE)

        # Clean up code
        lines = code_without_comments.split('\n')
        cleaned_lines = [line.strip() for line in lines if line.strip()]
        cleaned_code = '\n'.join(cleaned_lines)

        fields = {}

        for field_name, pattern in self.dao_field_patterns.items():
            match = pattern.search(cleaned_code)
            if match:
                fields[field_name] = match.group(1).strip()

        logger.debug(f"Extracted {len(fields)} DAO fields")
        return fields

    def extract_class_name(self, code: str) -> Optional[str]:
        """
        Extract class name from Scala code

        Args:
            code: Scala source code

        Returns:
            Class name or None if not found
        """
        # Try to find class definition
        class_pattern = re.compile(r'class\s+(\w+)', re.MULTILINE)
        match = class_pattern.search(code)

        if match:
            return match.group(1)

        # Try to find object definition
        object_pattern = re.compile(r'object\s+(\w+)', re.MULTILINE)
        match = object_pattern.search(code)

        if match:
            return match.group(1)

        return None

    def is_service_file(self, code: str) -> bool:
        """
        Check if code contains a Service class definition

        Args:
            code: Scala source code

        Returns:
            True if Service class found, False otherwise
        """
        return self.service_pattern.search(code) is not None

    def is_dao_file(self, code: str) -> bool:
        """
        Check if code contains a DAO class definition

        Args:
            code: Scala source code

        Returns:
            True if DAO class found, False otherwise
        """
        # Check for DAO class pattern
        dao_pattern = re.compile(r'class\s+\w+Dao\s+extends', re.MULTILINE)
        return dao_pattern.search(code) is not None
