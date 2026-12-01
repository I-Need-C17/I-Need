package it.unisa.ineed.matching.dto;

/**
 * Payload JSON della risposta restituita dall'endpoint POST /api/v1/compatibility.
 */
public record CompatibilityResponseDto(
        Double score,
        Double structuredScore,
        Double semanticScore) {
}
