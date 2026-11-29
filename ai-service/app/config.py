"""Configurazione applicativa del microservizio AI."""
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Impostazioni lette da variabili d'ambiente."""

    ai_model_name: str = "sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2"
    hf_home: str = "/cache/huggingface"

    model_config = SettingsConfigDict(extra="ignore")


settings = Settings()
