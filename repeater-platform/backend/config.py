from pydantic_settings import BaseSettings
from typing import Literal


class Settings(BaseSettings):
    app_name: str = "Repeater Platform"
    debug: bool = False

    # Database
    db_type: Literal["sqlite", "mysql"] = "sqlite"
    db_url: str = "sqlite+aiosqlite:///./repeater_platform.db"

    # Security
    secret_key: str = ""
    api_key_header: str = "X-API-Key"

    # CORS
    cors_origins: list[str] = ["*"]

    # SSH key storage base path (on this platform host)
    ssh_keys_dir: str = "./ssh_keys"

    # JVM-Sandbox distribution path on this platform host
    sandbox_dist_path: str = "./sandbox-dist"

    class Config:
        env_file = ".env"
        env_prefix = "RP_"


settings = Settings()
