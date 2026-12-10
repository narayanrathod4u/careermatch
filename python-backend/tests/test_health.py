from app.api.routes import health as health_route
from fastapi.testclient import TestClient

from app.database import connection
from app.main import app

client = TestClient(app)


def test_health_is_ready_when_optional_mysql_is_not_configured(monkeypatch) -> None:
    monkeypatch.setattr(connection, "engine", None)

    response = client.get("/api/ai/health")

    assert response.status_code == 200
    assert response.json() == {"status": "ok", "database": "not_configured"}


def test_health_reports_a_successful_mysql_probe(monkeypatch) -> None:
    monkeypatch.setattr(health_route, "check_database_connection", lambda: "connected")

    response = client.get("/api/ai/health")

    assert response.status_code == 200
    assert response.json() == {"status": "ok", "database": "connected"}


def test_health_reports_unavailable_configured_mysql_as_degraded(monkeypatch) -> None:
    monkeypatch.setattr(health_route, "check_database_connection", lambda: "unavailable")

    response = client.get("/api/ai/health")

    assert response.status_code == 200
    assert response.json() == {"status": "degraded", "database": "unavailable"}
