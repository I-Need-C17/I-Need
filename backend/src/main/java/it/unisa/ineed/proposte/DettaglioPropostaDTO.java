package it.unisa.ineed.proposte;

import java.time.LocalDate;
import java.util.List;

public record DettaglioPropostaDTO(
        PropostaAbbinamentoDTO proposta,
        AlloggioSintesiDTO alloggio,
        ControparteDTO controparte,
        LocalDate dataInizio,
        LocalDate dataFine,
        List<PreferenzaHostDTO> preferenze,
        boolean puoRispondere) {
}
