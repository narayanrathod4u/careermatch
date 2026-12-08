"""Read-only reflection helpers for existing MySQL tables."""

from sqlalchemy import MetaData, Table
from sqlalchemy.engine import Engine


def reflect_existing_table(engine: Engine, table_name: str) -> Table:
    """Reflect a table without creating it or applying schema changes."""
    metadata = MetaData()
    return Table(table_name, metadata, autoload_with=engine)
