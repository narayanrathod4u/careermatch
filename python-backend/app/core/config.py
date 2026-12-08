import os
from dataclasses import dataclass
from pathlib import Path

from dotenv import load_dotenv
from sqlalchemy.engine import URL

load_dotenv(Path(__file__).resolve().parents[2] / ".env")


@dataclass(frozen=True)
class Settings:
    app_name: str
    api_prefix: str
    mysql_host: str
    mysql_port: str
    mysql_user: str
    mysql_password: str
    mysql_database: str
    ai_api_key: str
    cors_origins: tuple[str, ...]

    @classmethod
    def from_environment(cls) -> "Settings":
        return cls(
            app_name=os.getenv("APP_NAME", "CareerMatch AI Backend").strip(),
            api_prefix=os.getenv("API_PREFIX", "/api/ai").strip().rstrip("/"),
            mysql_host=os.getenv("MYSQL_HOST", "").strip(),
            mysql_port=os.getenv("MYSQL_PORT", "3306").strip(),
            mysql_user=os.getenv("MYSQL_USER", "").strip(),
            mysql_password=os.getenv("MYSQL_PASSWORD", ""),
            mysql_database=os.getenv("MYSQL_DATABASE", "").strip(),
            ai_api_key=os.getenv("AI_API_KEY", "").strip(),
            cors_origins=tuple(
                origin.strip()
                for origin in os.getenv("CORS_ORIGINS", "").split(",")
                if origin.strip()
            ),
        )

    def mysql_url(self) -> URL | None:
        supplied = (self.mysql_host, self.mysql_user, self.mysql_password, self.mysql_database)
        if not any(supplied):
            return None

        if not self.mysql_host or not self.mysql_user or not self.mysql_database:
            raise ValueError(
                "Set MYSQL_HOST, MYSQL_USER, and MYSQL_DATABASE together to enable MySQL."
            )

        try:
            port = int(self.mysql_port)
        except ValueError as error:
            raise ValueError("MYSQL_PORT must be a valid integer.") from error

        if not 1 <= port <= 65535:
            raise ValueError("MYSQL_PORT must be between 1 and 65535.")

        return URL.create(
            drivername="mysql+pymysql",
            username=self.mysql_user,
            password=self.mysql_password or None,
            host=self.mysql_host,
            port=port,
            database=self.mysql_database,
        )


settings = Settings.from_environment()
