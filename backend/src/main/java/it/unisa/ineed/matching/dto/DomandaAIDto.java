package it.unisa.ineed.matching.dto;

import java.util.List;

/**
 * DTO JSON per una domanda del questionario inviata al Modulo AI.
 */
public record DomandaAIDto(
        String idDomanda,
        String testo,
        List<String> opzioni,
        Double peso) {
}
