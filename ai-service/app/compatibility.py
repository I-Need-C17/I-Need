"""Logica di calcolo della compatibilità tra risposte di Host e Guest."""
from __future__ import annotations

import math
import re

import numpy as np
from sklearn.metrics.pairwise import cosine_similarity

from app.embeddings import EmbeddingProvider
from app.schemas import CompatibilityRequest, CompatibilityResponse, DomandaDTO, RispostaDTO

STRUCTURED_WEIGHT = 0.60
SEMANTIC_WEIGHT = 0.40
NORM_EPSILON = 1e-12
GENDER_NORMALIZED_QUESTION_ID = "D-01"


def normalize_closed_value(value: str, question_id: str | None = None) -> str:
    """Normalizza testo, apostrofi e, per D-01, le varianti maschile/femminile."""
    cleaned = value.replace("\u2019", "'").replace("\u2018", "'")
    cleaned = " ".join(cleaned.split()).lower()
    if question_id == GENDER_NORMALIZED_QUESTION_ID:
        return re.sub(r"\bfumatrice\b", "fumatore", cleaned)
    return cleaned


def _clamp_unit(value: float) -> float:
    return max(0.0, min(1.0, float(value)))


def _index_answers(
    answers: list[RispostaDTO],
    valid_question_ids: set[str],
    party: str,
) -> dict[str, str]:
    indexed: dict[str, str] = {}
    for answer in answers:
        if answer.idDomanda not in valid_question_ids:
            raise ValueError(f"Risposta riferita a domanda inesistente: {answer.idDomanda} ({party})")
        if answer.idDomanda in indexed:
            raise ValueError(f"Risposta duplicata per la domanda {answer.idDomanda} ({party})")
        indexed[answer.idDomanda] = answer.valore.strip()
    return indexed


def _validate_closed_answer(
    raw_value: str,
    canonical_options: list[str],
    party: str,
    question_id: str,
) -> str | None:
    if not raw_value:
        return None
    normalized = normalize_closed_value(raw_value, question_id)
    if normalized not in canonical_options:
        raise ValueError(
            f"Risposta {party} '{raw_value}' non ammessa per la domanda {question_id}"
        )
    return normalized


def _compute_structured_score(
    questions: list[DomandaDTO],
    host_answers: dict[str, str],
    guest_answers: dict[str, str],
) -> float | None:
    host_vec: list[float] = []
    guest_vec: list[float] = []

    for question in questions:
        if not question.opzioni:
            continue

        canonical_options = list(dict.fromkeys(
            normalize_closed_value(opt, question.idDomanda)
            for opt in question.opzioni
            if opt.strip()
        ))
        if not canonical_options:
            raise ValueError(f"Nessuna opzione valida definita per la domanda {question.idDomanda}")

        host_norm = _validate_closed_answer(
            host_answers.get(question.idDomanda, ""),
            canonical_options,
            "Host",
            question.idDomanda,
        )
        guest_norm = _validate_closed_answer(
            guest_answers.get(question.idDomanda, ""),
            canonical_options,
            "Guest",
            question.idDomanda,
        )
        if host_norm is None or guest_norm is None:
            continue

        scale = math.sqrt(question.peso)
        host_idx = canonical_options.index(host_norm)
        guest_idx = canonical_options.index(guest_norm)

        host_block = [0.0] * len(canonical_options)
        guest_block = [0.0] * len(canonical_options)
        host_block[host_idx] = scale
        guest_block[guest_idx] = scale
        host_vec.extend(host_block)
        guest_vec.extend(guest_block)

    if not host_vec:
        return None

    similarity = float(cosine_similarity([host_vec], [guest_vec])[0][0])
    return _clamp_unit(similarity)


def _compute_semantic_score(
    questions: list[DomandaDTO],
    host_answers: dict[str, str],
    guest_answers: dict[str, str],
    embedding_provider: EmbeddingProvider,
) -> float | None:
    pairs: list[tuple[float, str, str]] = []
    for question in questions:
        if question.opzioni:
            continue
        host_raw = host_answers.get(question.idDomanda, "")
        guest_raw = guest_answers.get(question.idDomanda, "")
        if host_raw and guest_raw:
            pairs.append((question.peso, host_raw, guest_raw))

    if not pairs:
        return None

    host_texts = [pair[1] for pair in pairs]
    guest_texts = [pair[2] for pair in pairs]
    encoded = np.asarray(embedding_provider.encode(host_texts + guest_texts), dtype=float)

    n_pairs = len(pairs)
    host_embs = encoded[:n_pairs]
    guest_embs = encoded[n_pairs:]

    weighted_sum = 0.0
    total_weight = 0.0
    for index, (weight, _, _) in enumerate(pairs):
        h_vec = host_embs[index]
        g_vec = guest_embs[index]
        if float(np.linalg.norm(h_vec)) <= NORM_EPSILON or float(np.linalg.norm(g_vec)) <= NORM_EPSILON:
            pair_sim = 0.0
        else:
            pair_sim = _clamp_unit(float(cosine_similarity([h_vec], [g_vec])[0][0]))
        weighted_sum += weight * pair_sim
        total_weight += weight

    return _clamp_unit(weighted_sum / total_weight)


def compute_compatibility(
    request: CompatibilityRequest,
    embedding_provider: EmbeddingProvider,
) -> CompatibilityResponse:
    """Calcola la compatibilità combinando coseno pesato strutturato (60%) ed embedding (40%)."""
    seen_ids: set[str] = set()
    for question in request.domande:
        if question.idDomanda in seen_ids:
            raise ValueError(f"Domanda duplicata: {question.idDomanda}")
        seen_ids.add(question.idDomanda)

    host_answers = _index_answers(request.risposteHost, seen_ids, "Host")
    guest_answers = _index_answers(request.risposteGuest, seen_ids, "Guest")

    structured_score = _compute_structured_score(request.domande, host_answers, guest_answers)
    semantic_score = _compute_semantic_score(
        request.domande, host_answers, guest_answers, embedding_provider
    )

    if structured_score is None and semantic_score is None:
        raise ValueError("Nessuna coppia di risposte confrontabili tra Host e Guest")

    if structured_score is not None and semantic_score is not None:
        final_score = STRUCTURED_WEIGHT * structured_score + SEMANTIC_WEIGHT * semantic_score
    elif structured_score is not None:
        final_score = structured_score
    else:
        assert semantic_score is not None
        final_score = semantic_score

    return CompatibilityResponse(
        score=round(_clamp_unit(final_score), 4),
        structuredScore=round(structured_score, 4) if structured_score is not None else None,
        semanticScore=round(semantic_score, 4) if semantic_score is not None else None,
    )
