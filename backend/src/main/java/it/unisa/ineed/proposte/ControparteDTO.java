package it.unisa.ineed.proposte;

import java.time.LocalDate;

public record ControparteDTO(
        String idConvivente,
        String nome,
        String cognome,
        String email,
        LocalDate dataNascita,
        String ruolo) {
}
