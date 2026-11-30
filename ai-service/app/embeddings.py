"""Provider di embedding testuali con caricamento lazy su CPU."""
from __future__ import annotations

import os
from typing import Any, Protocol

import numpy as np

from app.config import settings


class EmbeddingProvider(Protocol):
    """Interfaccia astratta per il calcolo di embedding semantici."""

    def encode(self, texts: list[str]) -> np.ndarray:
        """Restituisce una matrice (N, D) di embedding per i testi forniti."""


class SentenceTransformerProvider:
    """Wrapper lazy attorno a SentenceTransformer configurato su CPU."""

    def __init__(self, model_name: str | None = None, hf_home: str | None = None) -> None:
        self._model_name = model_name or settings.ai_model_name
        self._hf_home = hf_home or settings.hf_home
        self._model: Any = None

    def _get_model(self) -> Any:
        if self._model is None:
            # L'import resta lazy per evitare caricamenti o download nei test unitari ordinari.
            os.environ.setdefault("HF_HOME", self._hf_home)
            from sentence_transformers import SentenceTransformer

            self._model = SentenceTransformer(self._model_name, device="cpu")
        return self._model

    def encode(self, texts: list[str]) -> np.ndarray:
        """Calcola gli embedding CPU per la lista di testi in ingresso."""
        if not texts:
            return np.empty((0, 0), dtype=float)
        model = self._get_model()
        return np.asarray(model.encode(texts), dtype=float)


_default_provider = SentenceTransformerProvider()


def get_embedding_provider() -> EmbeddingProvider:
    """Dependency FastAPI per ottenere il provider di embedding."""
    return _default_provider
