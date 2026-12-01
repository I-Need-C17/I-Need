package it.unisa.ineed.matching.dto;

import java.util.List;

/**
 * Payload JSON della richiesta POST /api/v1/compatibility verso il Modulo AI.
 */
public record CompatibilityRequestDto(
        List<DomandaAIDto> domande,
        List<RispostaAIDto> risposteHost,
        List<RispostaAIDto> risposteGuest) {
}
