from fastapi import APIRouter

from app.database.connection import check_database_connection
from app.schemas.health import HealthResponse

router = APIRouter()


@router.get("/health", response_model=HealthResponse)
def health_check() -> HealthResponse:
    """Report API liveness and the configured MySQL connection state."""
    database_status = check_database_connection()
    return HealthResponse(
        status="ok" if database_status == "connected" else "degraded",
        database=database_status,
    )
