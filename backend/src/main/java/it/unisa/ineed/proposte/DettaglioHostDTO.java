package it.unisa.ineed.proposte;

import java.time.LocalDate;
import java.util.List;

public record DettaglioHostDTO(
        String idHost,
        String nome,
        String cognome,
        String email,
        LocalDate dataNascita,
        AlloggioSintesiDTO alloggio,
        List<PreferenzaHostDTO> preferenze) {
}
