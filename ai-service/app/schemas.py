"""Schemi Pydantic del microservizio AI."""
from pydantic import BaseModel, Field, field_validator


class HealthResponse(BaseModel):
    """Risposta dell'endpoint tecnico di health."""

    status: str
    service: str
    model: str


class DomandaDTO(BaseModel):
    """Rappresentazione JSON di una domanda del questionario delle preferenze."""

    idDomanda: str = Field(min_length=1)
    testo: str = ""
    opzioni: list[str] = Field(default_factory=list)
    peso: float = Field(default=1.0, gt=0.0)

    @field_validator("idDomanda")
    @classmethod
    def validate_id_domanda(cls, value: str) -> str:
        """Verifica che l'identificativo della domanda non sia vuoto."""
        stripped = value.strip()
        if not stripped:
            raise ValueError("idDomanda non può essere vuoto")
        return stripped


class RispostaDTO(BaseModel):
    """Rappresentazione JSON della risposta di un utente a una domanda."""

    idDomanda: str = Field(min_length=1)
    valore: str

    @field_validator("idDomanda")
    @classmethod
    def validate_id_domanda(cls, value: str) -> str:
        """Verifica che l'identificativo della domanda non sia vuoto."""
        stripped = value.strip()
        if not stripped:
            raise ValueError("idDomanda non può essere vuoto")
        return stripped


class CompatibilityRequest(BaseModel):
    """Richiesta di calcolo della compatibilità per una coppia Host-Guest."""

    domande: list[DomandaDTO] = Field(min_length=1)
    risposteHost: list[RispostaDTO]
    risposteGuest: list[RispostaDTO]


class CompatibilityResponse(BaseModel):
    """Risposta con punteggio aggregato e sottopunteggi in [0.0, 1.0]."""

    score: float = Field(ge=0.0, le=1.0)
    structuredScore: float | None = Field(default=None, ge=0.0, le=1.0)
    semanticScore: float | None = Field(default=None, ge=0.0, le=1.0)
