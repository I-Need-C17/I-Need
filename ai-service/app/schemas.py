"""Schemi Pydantic del microservizio AI."""
from pydantic import BaseModel


class HealthResponse(BaseModel):
    """Risposta dell'endpoint tecnico di health."""

    status: str
    service: str
    model: str
