"""
Credential Manager for Git authentication with encryption
"""
from cryptography.fernet import Fernet
import os
import logging

logger = logging.getLogger(__name__)


class CredentialManager:
    """Manages encrypted Git credentials"""

    def __init__(self, key_file: str = 'config/secret.key'):
        """
        Initialize credential manager

        Args:
            key_file: Path to encryption key file
        """
        self.key_file = key_file
        self.cipher = None

        if os.path.exists(key_file):
            with open(key_file, 'rb') as f:
                key = f.read()
                self.cipher = Fernet(key)
                logger.info(f"Encryption key loaded: {key_file}")
        else:
            logger.warning(f"Encryption key not found: {key_file}")

    def generate_key(self) -> None:
        """Generate and save a new encryption key"""
        key = Fernet.generate_key()

        # Create config directory if not exists
        key_dir = os.path.dirname(self.key_file)
        if key_dir and not os.path.exists(key_dir):
            os.makedirs(key_dir)

        with open(self.key_file, 'wb') as f:
            f.write(key)

        self.cipher = Fernet(key)
        logger.info(f"New encryption key generated: {self.key_file}")

    def encrypt(self, plaintext: str) -> str:
        """
        Encrypt a string

        Args:
            plaintext: String to encrypt

        Returns:
            Encrypted string (base64 encoded)
        """
        if not self.cipher:
            raise ValueError("Encryption key not loaded")

        encrypted = self.cipher.encrypt(plaintext.encode('utf-8'))
        return encrypted.decode('utf-8')

    def decrypt(self, encrypted: str) -> str:
        """
        Decrypt a string

        Args:
            encrypted: Encrypted string (base64 encoded)

        Returns:
            Decrypted plaintext string
        """
        if not self.cipher:
            raise ValueError("Encryption key not loaded")

        decrypted = self.cipher.decrypt(encrypted.encode('utf-8'))
        return decrypted.decode('utf-8')

    def encrypt_credentials(self, username: str, password: str) -> tuple:
        """
        Encrypt username and password

        Args:
            username: Git username
            password: Git password

        Returns:
            Tuple of (encrypted_username, encrypted_password)
        """
        return self.encrypt(username), self.encrypt(password)

    def decrypt_credentials(self, encrypted_username: str, encrypted_password: str) -> tuple:
        """
        Decrypt username and password

        Args:
            encrypted_username: Encrypted username
            encrypted_password: Encrypted password

        Returns:
            Tuple of (username, password)
        """
        return self.decrypt(encrypted_username), self.decrypt(encrypted_password)
