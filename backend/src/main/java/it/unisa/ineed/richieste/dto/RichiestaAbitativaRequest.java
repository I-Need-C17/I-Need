package it.unisa.ineed.richieste.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RichiestaAbitativaRequest(
        @NotBlank(message = "Selezionare un'area geografica.") String areaId,
        @NotNull(message = "Inserire la data di inizio.") LocalDate dataInizio,
        @NotNull(message = "Inserire la data di fine.") LocalDate dataFine) {
}
