package it.unisa.ineed.matching.dto;

/**
 * DTO JSON per una risposta di Host o Guest inviata al Modulo AI.
 */
public record RispostaAIDto(
        String idDomanda,
        String valore) {
}
