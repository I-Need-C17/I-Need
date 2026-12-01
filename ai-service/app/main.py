"""Entrypoint FastAPI del modulo AI di I-Need."""
from fastapi import Depends, FastAPI, HTTPException

from app.compatibility import compute_compatibility
from app.config import settings
from app.embeddings import EmbeddingProvider, get_embedding_provider
from app.schemas import CompatibilityRequest, CompatibilityResponse, HealthResponse

app = FastAPI(title="I-Need AI Service", version="0.1.0")


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    """Endpoint tecnico minimo per verificare la disponibilità del microservizio."""
    return HealthResponse(
        status="ok",
        service="ai-service",
        model=settings.ai_model_name,
    )


@app.post("/api/v1/compatibility", response_model=CompatibilityResponse)
def compatibility(
    request: CompatibilityRequest,
    embedding_provider: EmbeddingProvider = Depends(get_embedding_provider),
) -> CompatibilityResponse:
    """Calcola il punteggio di compatibilità tra Host e Guest secondo il contratto HTTP/JSON."""
    try:
        return compute_compatibility(request, embedding_provider)
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
