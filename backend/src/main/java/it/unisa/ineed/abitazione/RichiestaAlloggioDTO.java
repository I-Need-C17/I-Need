package it.unisa.ineed.abitazione;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RichiestaAlloggioDTO(
        @NotBlank(message = "Selezionare un'area geografica.") String idArea,
        @NotBlank(message = "Inserire l'indirizzo.") String indirizzo,
        @NotBlank(message = "Selezionare la tipologia.") String tipologia,
        @NotNull(message = "Inserire la data di inizio.") LocalDate dataInizioDisponibilita,
        @NotNull(message = "Inserire la data di fine.") LocalDate dataFineDisponibilita) {
}
