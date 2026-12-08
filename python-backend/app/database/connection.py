import logging

from sqlalchemy import create_engine, text
from sqlalchemy.engine import Engine
from sqlalchemy.exc import SQLAlchemyError

from app.core.config import settings

logger = logging.getLogger(__name__)

database_url = settings.mysql_url()
engine: Engine | None = (
    create_engine(database_url, pool_pre_ping=True) if database_url is not None else None
)


def check_database_connection() -> str:
    """Check MySQL with a read-only probe; never create or modify tables."""
    if engine is None:
        return "not_configured"

    try:
        with engine.connect() as connection:
            connection.execute(text("SELECT 1"))
        return "connected"
    except SQLAlchemyError:
        logger.warning("Configured MySQL health check failed.")
        return "unavailable"
