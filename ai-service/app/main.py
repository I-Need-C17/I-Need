"""Entrypoint FastAPI del modulo AI di I-Need."""
from fastapi import FastAPI

from app.config import settings
from app.schemas import HealthResponse

app = FastAPI(title="I-Need AI Service", version="0.1.0")


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    """Endpoint tecnico minimo per verificare la disponibilità del microservizio."""
    return HealthResponse(
        status="ok",
        service="ai-service",
        model=settings.ai_model_name,
    )
