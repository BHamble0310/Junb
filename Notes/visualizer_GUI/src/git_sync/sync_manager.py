"""
Git Sync Manager with retry mechanism
"""
import os
import git
from git import Repo
from tenacity import retry, stop_after_attempt, wait_exponential, retry_if_exception_type
import logging
from typing import Optional
from .credential_manager import CredentialManager

logger = logging.getLogger(__name__)


class GitSyncManager:
    """Manages Git repository synchronization with retry logic"""

    def __init__(self, credential_manager: Optional[CredentialManager] = None):
        """
        Initialize Git sync manager

        Args:
            credential_manager: Credential manager for authentication (optional)
        """
        self.credential_manager = credential_manager

    def _build_auth_url(self, base_url: str, username: str, password: str) -> str:
        """
        Build authenticated Git URL

        Args:
            base_url: Base repository URL
            username: Git username
            password: Git password

        Returns:
            Authenticated URL
        """
        # Extract protocol and path
        if '://' in base_url:
            protocol, path = base_url.split('://', 1)
            return f"{protocol}://{username}:{password}@{path}"
        else:
            return f"https://{username}:{password}@{base_url}"

    @retry(
        stop=stop_after_attempt(3),
        wait=wait_exponential(multiplier=1, min=4, max=10),
        retry=retry_if_exception_type((git.GitCommandError, git.exc.GitError)),
        reraise=True
    )
    def sync_repo(self, repo_url: str, local_path: str, branch: str = 'develop-spark3',
                  username: Optional[str] = None, password: Optional[str] = None) -> bool:
        """
        Sync a Git repository (clone or pull)

        Args:
            repo_url: Repository URL
            local_path: Local path to clone/pull to
            branch: Branch name (default: develop-spark3)
            username: Git username (optional)
            password: Git password (optional)

        Returns:
            True if successful, False otherwise
        """
        try:
            # Build authenticated URL if credentials provided
            if username and password:
                auth_url = self._build_auth_url(repo_url, username, password)
            else:
                auth_url = repo_url

            if os.path.exists(local_path):
                # Repository exists, pull latest changes
                logger.info(f"Pulling repository: {local_path}")
                repo = Repo(local_path)

                # Checkout branch
                if repo.active_branch.name != branch:
                    logger.info(f"Switching to branch: {branch}")
                    repo.git.checkout(branch)

                # Pull changes
                origin = repo.remotes.origin
                origin.pull()
                logger.info(f"Repository updated: {local_path}")

            else:
                # Repository doesn't exist, clone it
                logger.info(f"Cloning repository: {repo_url} -> {local_path}")

                # Create parent directory if not exists
                parent_dir = os.path.dirname(local_path)
                if parent_dir and not os.path.exists(parent_dir):
                    os.makedirs(parent_dir)

                # Clone repository
                repo = Repo.clone_from(auth_url, local_path, branch=branch)
                logger.info(f"Repository cloned: {local_path}")

            return True

        except git.GitCommandError as e:
            logger.error(f"Git command error for {local_path}: {e}")
            raise
        except git.exc.GitError as e:
            logger.error(f"Git error for {local_path}: {e}")
            raise
        except Exception as e:
            logger.error(f"Unexpected error syncing {local_path}: {e}")
            return False

    def sync_all_repos(self, repos: list, base_url: str, local_base_path: str,
                       branch: str = 'develop-spark3',
                       username: Optional[str] = None,
                       password: Optional[str] = None) -> dict:
        """
        Sync all repositories

        Args:
            repos: List of repository names
            base_url: Base URL for repositories
            local_base_path: Base path for local repositories
            branch: Branch name (default: develop-spark3)
            username: Git username (optional)
            password: Git password (optional)

        Returns:
            Dictionary with sync results {repo_name: success_bool}
        """
        results = {}

        for repo_name in repos:
            repo_url = f"{base_url}/{repo_name}.git"
            local_path = os.path.join(local_base_path, repo_name)

            logger.info(f"Syncing repository: {repo_name}")

            try:
                success = self.sync_repo(repo_url, local_path, branch, username, password)
                results[repo_name] = success
            except Exception as e:
                logger.error(f"Failed to sync {repo_name} after retries: {e}")
                results[repo_name] = False

        # Log summary
        success_count = sum(1 for v in results.values() if v)
        logger.info(f"Sync completed: {success_count}/{len(repos)} repositories successful")

        return results
