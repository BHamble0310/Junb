"""
Automated pipeline scheduler
"""
import schedule
import time
import logging
from typing import Optional
from ..core import DatabaseManager, ConfigManager
from ..git_sync import GitSyncManager, CredentialManager
from ..extractors import ScalaParser, ServiceDAOExtractor, LineageExtractor

logger = logging.getLogger(__name__)


class PipelineScheduler:
    """Automated pipeline scheduler for Git sync and data extraction"""

    def __init__(self, config_manager: ConfigManager):
        """
        Initialize pipeline scheduler

        Args:
            config_manager: Configuration manager instance
        """
        self.config_manager = config_manager
        self.db_config = config_manager.get_database_config()
        self.git_config = config_manager.get_git_config()
        self.scheduler_config = config_manager.get_scheduler_config()

        # Initialize components
        self.db_manager = DatabaseManager(self.db_config)
        self.credential_manager = CredentialManager()
        self.git_sync_manager = GitSyncManager(self.credential_manager)
        self.scala_parser = ScalaParser()
        self.service_dao_extractor = ServiceDAOExtractor(self.scala_parser)
        self.lineage_extractor = LineageExtractor(self.scala_parser)

        logger.info("Pipeline scheduler initialized")

    def run_git_sync(self) -> bool:
        """
        Run Git synchronization for all repositories

        Returns:
            True if all repos synced successfully, False otherwise
        """
        logger.info("Starting Git synchronization")

        try:
            # Get Git credentials
            username = self.git_config.get('username', '')
            password = self.git_config.get('password', '')

            # Decrypt if encrypted
            if username and password:
                try:
                    username, password = self.credential_manager.decrypt_credentials(username, password)
                except Exception as e:
                    logger.warning(f"Failed to decrypt credentials, using as-is: {e}")

            # Sync all repositories
            repos = self.config_manager.get_repos()
            results = self.git_sync_manager.sync_all_repos(
                repos=repos,
                base_url=self.git_config['base_url'],
                local_base_path=self.git_config['local_base_path'],
                branch=self.git_config['branch'],
                username=username if username else None,
                password=password if password else None
            )

            # Check results
            success_count = sum(1 for v in results.values() if v)
            total_count = len(results)

            logger.info(f"Git sync completed: {success_count}/{total_count} successful")

            return success_count == total_count

        except Exception as e:
            logger.error(f"Error during Git sync: {e}")
            return False

    def run_service_dao_extraction(self) -> bool:
        """
        Run Service-DAO extraction

        Returns:
            True if successful, False otherwise
        """
        logger.info("Starting Service-DAO extraction")

        try:
            # Get framework path
            framework_path = f"{self.git_config['local_base_path']}/dw-analytics-framework"

            # Extract Service-DAO information
            service_info, dao_info, service_dao_info = self.service_dao_extractor.extract_all(framework_path)

            # Truncate tables
            self.db_manager.truncate_table('service_info')
            self.db_manager.truncate_table('dao_info')
            self.db_manager.truncate_table('service_dao_info')

            # Insert service_info
            if service_info:
                query = """
                INSERT INTO service_info (service_name, dao_name, source_file)
                VALUES (%s, %s, %s)
                ON DUPLICATE KEY UPDATE
                    dao_name = VALUES(dao_name),
                    source_file = VALUES(source_file)
                """
                params = [(s['service_name'], s['dao_name'], s['source_file']) for s in service_info]
                self.db_manager.execute_many(query, params)
                logger.info(f"Inserted {len(service_info)} service records")

            # Insert dao_info
            if dao_info:
                query = """
                INSERT INTO dao_info (dao_name, table_name_cn, full_table_name,
                                     idc_full_table_name, ali_table_name, tx_table_name, fineBiTableName)
                VALUES (%s, %s, %s, %s, %s, %s, %s)
                ON DUPLICATE KEY UPDATE
                    table_name_cn = VALUES(table_name_cn),
                    full_table_name = VALUES(full_table_name),
                    idc_full_table_name = VALUES(idc_full_table_name),
                    ali_table_name = VALUES(ali_table_name),
                    tx_table_name = VALUES(tx_table_name),
                    fineBiTableName = VALUES(fineBiTableName)
                """
                params = [(d['dao_name'], d['table_name_cn'], d['full_table_name'],
                          d['idc_full_table_name'], d['ali_table_name'], d['tx_table_name'],
                          d['fineBiTableName']) for d in dao_info]
                self.db_manager.execute_many(query, params)
                logger.info(f"Inserted {len(dao_info)} DAO records")

            # Insert service_dao_info
            if service_dao_info:
                query = """
                INSERT INTO service_dao_info (dao_name, service_name, table_name_cn, full_table_name,
                                             idc_full_table_name, ali_table_name, tx_table_name, fineBiTableName)
                VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
                ON DUPLICATE KEY UPDATE
                    table_name_cn = VALUES(table_name_cn),
                    full_table_name = VALUES(full_table_name),
                    idc_full_table_name = VALUES(idc_full_table_name),
                    ali_table_name = VALUES(ali_table_name),
                    tx_table_name = VALUES(tx_table_name),
                    fineBiTableName = VALUES(fineBiTableName)
                """
                params = [(s['dao_name'], s['service_name'], s['table_name_cn'], s['full_table_name'],
                          s['idc_full_table_name'], s['ali_table_name'], s['tx_table_name'],
                          s['fineBiTableName']) for s in service_dao_info]
                self.db_manager.execute_many(query, params)
                logger.info(f"Inserted {len(service_dao_info)} service-DAO mapping records")

            logger.info("Service-DAO extraction completed successfully")
            return True

        except Exception as e:
            logger.error(f"Error during Service-DAO extraction: {e}")
            return False

    def run_lineage_extraction(self) -> bool:
        """
        Run lineage extraction

        Returns:
            True if successful, False otherwise
        """
        logger.info("Starting lineage extraction")

        try:
            # Initialize Service cache from database
            logger.info("Initializing Service cache from database")
            self.lineage_extractor.init_service_cache(self.db_manager)

            # Extract lineage from all business repositories
            lineage_data = self.lineage_extractor.extract_all_lineage(
                self.git_config['local_base_path']
            )

            # Deduplicate lineage
            unique_lineage = self.lineage_extractor.deduplicate_lineage(lineage_data)

            # Truncate table
            self.db_manager.truncate_table('table_lineage_scala')

            # Insert lineage data
            if unique_lineage:
                query = """
                INSERT INTO table_lineage_scala (upstream_table, downstream_table, source_file)
                VALUES (%s, %s, %s)
                """
                params = [(l['upstream_table'], l['downstream_table'], l['source_file'])
                         for l in unique_lineage]
                self.db_manager.execute_many(query, params)
                logger.info(f"Inserted {len(unique_lineage)} lineage records")

            logger.info("Lineage extraction completed successfully")
            return True

        except Exception as e:
            logger.error(f"Error during lineage extraction: {e}")
            return False

    def run_full_pipeline(self) -> bool:
        """
        Run the full pipeline: Git sync -> Service-DAO extraction -> Lineage extraction

        Returns:
            True if all steps successful, False otherwise
        """
        logger.info("=" * 80)
        logger.info("Starting full pipeline execution")
        logger.info("=" * 80)

        start_time = time.time()

        # Step 1: Git sync
        git_success = self.run_git_sync()
        if not git_success:
            logger.error("Git sync failed, aborting pipeline")
            return False

        # Step 2: Service-DAO extraction
        service_dao_success = self.run_service_dao_extraction()
        if not service_dao_success:
            logger.error("Service-DAO extraction failed, aborting pipeline")
            return False

        # Step 3: Lineage extraction
        lineage_success = self.run_lineage_extraction()
        if not lineage_success:
            logger.error("Lineage extraction failed")
            return False

        elapsed_time = time.time() - start_time
        logger.info("=" * 80)
        logger.info(f"Full pipeline completed successfully in {elapsed_time:.2f}s")
        logger.info("=" * 80)

        return True

    def schedule_pipeline(self):
        """Schedule the pipeline to run at configured time"""
        run_time = self.scheduler_config['run_time']

        # Schedule daily run
        schedule.every().day.at(run_time).do(self.run_full_pipeline)

        logger.info(f"Pipeline scheduled to run daily at {run_time}")

        # Run immediately on startup if configured
        if self.scheduler_config.get('run_on_startup', True):
            logger.info("Running pipeline immediately on startup")
            self.run_full_pipeline()

        # Keep running
        while True:
            schedule.run_pending()
            time.sleep(60)  # Check every minute


def run_scheduler(config_manager: ConfigManager):
    """
    Run the pipeline scheduler

    Args:
        config_manager: Configuration manager instance
    """
    scheduler = PipelineScheduler(config_manager)
    scheduler.schedule_pipeline()
