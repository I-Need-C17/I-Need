"""Test unitari e API per il calcolo di compatibilità del microservizio AI (senza download HF)."""
from collections.abc import Iterator

import numpy as np
import pytest
from fastapi.testclient import TestClient

from app.embeddings import get_embedding_provider
from app.main import app


class FakeEmbeddingProvider:
    """Provider deterministico di test che evita il caricamento di SentenceTransformer."""

    def __init__(self, vectors: dict[str, list[float]] | None = None) -> None:
        self._vectors = vectors or {}

    def encode(self, texts: list[str]) -> np.ndarray:
        rows = [self._vectors.get(text, [1.0, 0.0, 0.0]) for text in texts]
        return np.asarray(rows, dtype=float)


QP01_DOMANDE = [
    {
        "idDomanda": "D-01",
        "testo": "Abitudine al fumo",
        "opzioni": [
            "Non fumatore",
            "Non fumatrice",
            "Fumatore solo all’esterno",
            "Fumatrice solo all’esterno",
            "Fumatore",
            "Fumatrice",
        ],
    },
    {
        "idDomanda": "D-02",
        "testo": "Orari di quiete negli ambienti comuni",
        "opzioni": [
            "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00",
            "Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00",
            "Nessuna preferenza sugli orari",
        ],
    },
    {
        "idDomanda": "D-03",
        "testo": "Condivisione degli spazi comuni",
        "opzioni": [
            "Disponibile a condividere gli spazi comuni",
            "Preferisce un uso limitato degli spazi comuni",
        ],
    },
    {
        "idDomanda": "D-04",
        "testo": "Descrivi le tue abitudini quotidiane in casa",
        "opzioni": [],
    },
    {
        "idDomanda": "D-05",
        "testo": "Cosa ti aspetti dalla convivenza?",
        "opzioni": [],
    },
]


@pytest.fixture
def client_with_fake_embeddings() -> Iterator[TestClient]:
    fake = FakeEmbeddingProvider(
        {
            "Host testo identico": [1.0, 0.0],
            "Guest testo identico": [1.0, 0.0],
            "Host ortogonale": [0.0, 1.0],
            "Guest medio": [0.6, 0.8],
            "Casa silenziosa e cene": [0.9, 0.43588989],
            "Studio e ambiente tranquillo": [0.9, 0.43588989],
        }
    )
    app.dependency_overrides[get_embedding_provider] = lambda: fake
    try:
        yield TestClient(app)
    finally:
        app.dependency_overrides.clear()


def test_identical_answers_and_gender_variants_return_max_score(
    client_with_fake_embeddings: TestClient,
) -> None:
    payload = {
        "domande": QP01_DOMANDE,
        "risposteHost": [
            {"idDomanda": "D-01", "valore": "Non fumatrice"},
            {"idDomanda": "D-02", "valore": "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00"},
            {"idDomanda": "D-03", "valore": "Disponibile a condividere gli spazi comuni"},
            {"idDomanda": "D-04", "valore": "Host testo identico"},
            {"idDomanda": "D-05", "valore": "Host testo identico"},
        ],
        "risposteGuest": [
            {"idDomanda": "D-01", "valore": "Non fumatore"},
            {"idDomanda": "D-02", "valore": "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00"},
            {"idDomanda": "D-03", "valore": "Disponibile a condividere gli spazi comuni"},
            {"idDomanda": "D-04", "valore": "Guest testo identico"},
            {"idDomanda": "D-05", "valore": "Guest testo identico"},
        ],
    }

    response = client_with_fake_embeddings.post("/api/v1/compatibility", json=payload)
    assert response.status_code == 200
    body = response.json()
    assert body["structuredScore"] == 1.0
    assert body["semanticScore"] == 1.0
    assert body["score"] == 1.0


def test_weighted_60_40_formula_and_qp01_ranking(
    client_with_fake_embeddings: TestClient,
) -> None:
    payload = {
        "domande": [
            QP01_DOMANDE[0],
            QP01_DOMANDE[1],
            QP01_DOMANDE[2],
            QP01_DOMANDE[3],
        ],
        "risposteHost": [
            {"idDomanda": "D-01", "valore": "Fumatrice solo all’esterno"},
            {"idDomanda": "D-02", "valore": "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00"},
            {"idDomanda": "D-03", "valore": "Disponibile a condividere gli spazi comuni"},
            {"idDomanda": "D-04", "valore": "Host ortogonale"},
        ],
        "risposteGuest": [
            {"idDomanda": "D-01", "valore": "Fumatore solo all'esterno"},
            {"idDomanda": "D-02", "valore": "Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00"},
            {"idDomanda": "D-03", "valore": "Preferisce un uso limitato degli spazi comuni"},
            {"idDomanda": "D-04", "valore": "Guest medio"},
        ],
    }

    response = client_with_fake_embeddings.post("/api/v1/compatibility", json=payload)
    assert response.status_code == 200
    body = response.json()
    # 1 matching structured answer out of 3 equal-weight questions -> structuredScore = 1/3
    # cosine([0, 1], [0.6, 0.8]) = 0.8 -> semanticScore = 0.8
    # score = 0.6 * (1/3) + 0.4 * 0.8 = 0.2 + 0.32 = 0.52
    assert body["structuredScore"] == pytest.approx(0.3333, abs=1e-4)
    assert body["semanticScore"] == pytest.approx(0.8, abs=1e-4)
    assert body["score"] == pytest.approx(0.52, abs=1e-4)


def test_partial_data_uses_available_block_only(
    client_with_fake_embeddings: TestClient,
) -> None:
    structured_only = {
        "domande": QP01_DOMANDE,
        "risposteHost": [
            {"idDomanda": "D-01", "valore": "Non fumatore"},
            {"idDomanda": "D-02", "valore": "Nessuna preferenza sugli orari"},
        ],
        "risposteGuest": [
            {"idDomanda": "D-01", "valore": "Non fumatrice"},
            {"idDomanda": "D-02", "valore": "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00"},
        ],
    }
    resp_struct = client_with_fake_embeddings.post("/api/v1/compatibility", json=structured_only)
    assert resp_struct.status_code == 200
    assert resp_struct.json() == {
        "score": 0.5,
        "structuredScore": 0.5,
        "semanticScore": None,
    }

    semantic_only = {
        "domande": QP01_DOMANDE,
        "risposteHost": [
            {"idDomanda": "D-04", "valore": "Casa silenziosa e cene"},
        ],
        "risposteGuest": [
            {"idDomanda": "D-04", "valore": "Studio e ambiente tranquillo"},
        ],
    }
    resp_sem = client_with_fake_embeddings.post("/api/v1/compatibility", json=semantic_only)
    assert resp_sem.status_code == 200
    assert resp_sem.json() == {
        "score": 1.0,
        "structuredScore": None,
        "semanticScore": 1.0,
    }


@pytest.mark.parametrize(
    "payload",
    [
        {"domande": [], "risposteHost": [], "risposteGuest": []},
        {
            "domande": [{"idDomanda": "D-01", "testo": "Fumo", "opzioni": ["A", "B"], "peso": 0}],
            "risposteHost": [{"idDomanda": "D-01", "valore": "A"}],
            "risposteGuest": [{"idDomanda": "D-01", "valore": "A"}],
        },
        {
            "domande": [{"idDomanda": "D-01", "testo": "Fumo", "opzioni": ["Non fumatore", "Fumatore"]}],
            "risposteHost": [{"idDomanda": "D-01", "valore": "Opzione inesistente"}],
            "risposteGuest": [{"idDomanda": "D-01", "valore": "Non fumatore"}],
        },
        {
            "domande": [{"idDomanda": "D-01", "testo": "Fumo", "opzioni": ["Non fumatore", "Fumatore"]}],
            "risposteHost": [{"idDomanda": "D-01", "valore": "Non fumatore"}],
            "risposteGuest": [],
        },
        {
            "domande": [
                {"idDomanda": "D-01", "testo": "A", "opzioni": ["X"]},
                {"idDomanda": "D-01", "testo": "B", "opzioni": ["Y"]},
            ],
            "risposteHost": [{"idDomanda": "D-01", "valore": "X"}],
            "risposteGuest": [{"idDomanda": "D-01", "valore": "X"}],
        },
        {
            "domande": [
                {"idDomanda": "D-01", "opzioni": ["Non fumatore", "Fumatore"]},
            ],
            "risposteHost": [{"idDomanda": "D-01", "valore": "Non fumatore"}],
            "risposteGuest": [{"idDomanda": "D-01", "valore": "Non fumatore"}],
        },
        {
            "domande": [
                {"idDomanda": "D-01", "testo": "Fumo", "opzioni": ["Non fumatore", "Fumatore"]},
            ],
            "risposteHost": [
                {"idDomanda": "D-01", "valore": "Non fumatore"},
                {"idDomanda": "D-999", "valore": "Valore estraneo"},
            ],
            "risposteGuest": [{"idDomanda": "D-01", "valore": "Non fumatore"}],
        },
        {
            "domande": [
                {"idDomanda": "D-01", "testo": "Fumo", "opzioni": ["Non fumatore", "Fumatore"]},
                {"idDomanda": "D-02", "testo": "Orari", "opzioni": ["Dopo le 22:00", "Dopo le 24:00"]},
            ],
            "risposteHost": [
                {"idDomanda": "D-01", "valore": "Non fumatore"},
                {"idDomanda": "D-02", "valore": "Opzione non valida"},
            ],
            "risposteGuest": [
                {"idDomanda": "D-01", "valore": "Non fumatore"},
            ],
        },
        {
            "domande": [
                {"idDomanda": "D-01", "testo": "Fumo", "opzioni": ["Non fumatore", "Fumatore"]},
                {"idDomanda": "D-02", "testo": "Orari", "opzioni": ["Dopo le 22:00", "Dopo le 24:00"]},
            ],
            "risposteHost": [
                {"idDomanda": "D-01", "valore": "Non fumatore"},
            ],
            "risposteGuest": [
                {"idDomanda": "D-01", "valore": "Non fumatore"},
                {"idDomanda": "D-02", "valore": "Opzione non valida"},
            ],
        },
    ],
)
def test_invalid_payloads_return_422(
    client_with_fake_embeddings: TestClient,
    payload: dict,
) -> None:
    response = client_with_fake_embeddings.post("/api/v1/compatibility", json=payload)
    assert response.status_code == 422


def test_empty_string_testo_is_accepted(
    client_with_fake_embeddings: TestClient,
) -> None:
    payload = {
        "domande": [{"idDomanda": "D-01", "testo": "", "opzioni": ["Non fumatore", "Fumatore"]}],
        "risposteHost": [{"idDomanda": "D-01", "valore": "Non fumatore"}],
        "risposteGuest": [{"idDomanda": "D-01", "valore": "Non fumatore"}],
    }
    response = client_with_fake_embeddings.post("/api/v1/compatibility", json=payload)
    assert response.status_code == 200
    assert response.json()["score"] == 1.0


def test_gender_equivalence_applies_only_to_d01(
    client_with_fake_embeddings: TestClient,
) -> None:
    payload = {
        "domande": [
            {"idDomanda": "D-99", "testo": "Altra domanda", "opzioni": ["Fumatore", "Fumatrice"]},
        ],
        "risposteHost": [{"idDomanda": "D-99", "valore": "Fumatore"}],
        "risposteGuest": [{"idDomanda": "D-99", "valore": "Fumatrice"}],
    }
    response = client_with_fake_embeddings.post("/api/v1/compatibility", json=payload)
    assert response.status_code == 200
    assert response.json()["structuredScore"] == 0.0
    assert response.json()["score"] == 0.0
