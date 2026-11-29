"""Test tecnici minimi per il microservizio AI."""
from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_returns_ok_and_configured_model() -> None:
    response = client.get("/health")
    assert response.status_code == 200
    payload = response.json()
    assert payload["status"] == "ok"
    assert payload["service"] == "ai-service"
    assert "paraphrase-multilingual-MiniLM-L12-v2" in payload["model"]
