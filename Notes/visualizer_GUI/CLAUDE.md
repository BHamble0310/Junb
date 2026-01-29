# CLAUDE.md
## role
你是一个全栈开发工程师,开发一流,审美在线,并且在输出时保持说中文

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a **data lineage visualization system** that tracks and displays table dependencies across multiple Scala/Spark data warehouse projects. It consists of:

1. **Python Dash Web Application** (`visualizer.py`) - Interactive graph-based visualization of table lineage
2. **Automated Data Pipeline** (`auto_git_pull.py`) - Daily Git sync + metadata extraction
3. **Scala/Spark Data Warehouses** (`my_local_repo/`) - 9 business domain projects analyzed for lineage

## Common Commands

### Python Application

```bash
# Install dependencies
pip install -r requirements.txt

# Run the visualizer web application (port 8051)
python visualizer.py

# Run in background (Windows)
pythonw.exe visualizer.py

# Test the visualizer
python test_visualizer.py

# Run the automated pipeline manually
python auto_git_pull.py
```

### Scala/Spark Projects (in my_local_repo/)

**Prerequisites**: Configure `~/.gradle/init.gradle` with Nexus credentials:
```groovy
ext {
    nexus = 'http://nexus.jetmobo.com'
    username = 'download_username'
    password = 'download_password'
    upload_username = 'upload_username'
    upload_password = 'upload_password'
}
```

**Build Commands**:
```bash
# Build all modules
gradle build

# Build specific module
gradle :module-name:build

# Clean build
gradle clean build

# Run tests
gradle test

# Create fat JAR
gradle shadowJar
```

**IDEA Configuration**: Add VM parameter for logging:
```
-Dlog4j.configuration=junbo-log4j.properties
```

## Architecture

### System Architecture

The system operates in three stages:

1. **Git Synchronization** (Stage 1)
   - Clones/pulls 9 repositories from `git.gzjunbo.net`
   - Branch: `develop-spark3`
   - Repositories stored in `my_local_repo/`:
     - `dw-analytics-framework` - Core framework
     - `dw-scope-salecard` - Salecard business domain
     - `dw-scope-mcn` - MCN business domain
     - `dw-scope-finance` - Finance business domain
     - `dw-scope-landingpage` - Landing page analytics
     - `dw-scope-media` - Media analytics
     - `dw-scope-newenegry` - New energy business
     - `dw-scope-useroperation` - User operations
     - `dw-scope-data-warehouse` - Data warehouse core

2. **Service-DAO Extraction** (Stage 2)
   - Parses Scala files to extract Service → DAO → Table mappings
   - Script: `extract_service_dao_infoV9.py`
   - Writes to: `service_dao_info`, `service_dao.dao_info`, `service_dao.service_info` tables

3. **Lineage Extraction** (Stage 3)
   - Analyzes Scala code to build table dependency graphs
   - Script: `extract_lineage_from_scalaV11.py`
   - Writes to: `table_lineage_scala` table

### Database Schema

**Database**: MySQL (localhost:3306, database: `service_dao`)

**Required Tables**:
1. `service_dao_info` - Service/DAO/table mappings
2. `service_dao.dao_info` - DAO to table mappings
3. `service_dao.service_info` - Service information
4. `table_lineage_scala` - Table lineage relationships (upstream/downstream)

### Web Application Architecture

- **Framework**: Dash 2.16.1 with Plotly and Cytoscape
- **Port**: 8051 (configured in `visualizer.py`)
- **Caching**: 30-minute TTL for query results
- **Features**:
  - Upstream/downstream lineage queries (1-50 levels deep)
  - Multiple layout algorithms (cose, grid, circle, breadthfirst)
  - Click-to-view table details and relationship metadata
  - Real-time graph visualization

### Scala Project Structure

Each project in `my_local_repo/` follows this structure:
```
dw-scope-{domain}/
├── build.gradle              # Project configuration
├── settings.gradle           # Module definitions
├── dependency.gradle         # Centralized dependency versions
├── azkaban.gradle           # Workflow orchestration
├── {domain}-service/        # Business logic and Spark jobs
├── {domain}-app/            # Application entry points
└── dw-test-project/         # Test data and configurations
    └── data/{domain}/       # CSV-based test fixtures
```

**Technology Stack**:
- Java 1.8.x
- Scala 2.11.8
- Spark 2.3.0 (migrating to Spark 3.x)
- Flink 1.9.1
- Gradle 5.x

## Development Guidelines

### Git Commit Conventions

Follow these commit message formats:
```
feat(module): New feature
fix(module): Bug fix
refactor(module): Code refactoring
perf(module): Performance optimization
chore(module): Maintenance tasks
update(module): Updates
```

### Testing

**Python**: Basic smoke test in `test_visualizer.py`

**Scala**: Data-driven testing framework
- Test files: `src/test/scala/*Test.scala`
- Test engine: `ScalaTestBase`, `TestEngine`
- Test data: CSV fixtures in `dw-test-project/data/{domain}/{test_name}/`
  - `input_*.csv` - Input data
  - `output_*.csv` - Expected output

### Automated Pipeline

**Schedule**: Daily at 3:00 AM (configured in `auto_git_pull.py`)

**Manual Execution**:
```bash
python auto_git_pull.py
```

**Logs**:
- Application: `log/vg.log`
- Git sync: `config/git_sync.log`

**Configuration**:
- Git credentials: Encrypted in `config/git_config.ini`
- Encryption key: `config/secret.key`

### Database Configuration

Default configuration in `visualizer.py`:
```python
db_config = {
    'host': 'localhost',
    'user': 'root',
    'password': 'root',
    'database': 'service_dao'
}
```

## Important Notes

1. **Query Depth**: Limit lineage queries to reasonable depths (1-10 levels) to avoid performance issues
2. **Caching**: Query results are cached for 30 minutes in the web application
3. **Credentials**: Nexus credentials required for building Scala projects
4. **Logging**: Use `-Dlog4j.configuration=junbo-log4j.properties` VM parameter in IDEA
5. **Port**: Web application runs on port 8051 (not the default 8050)
6. **Branch**: All repositories use `develop-spark3` branch
7. **Encryption**: Git credentials are encrypted using Fernet (cryptography library)
