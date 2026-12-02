package it.unisa.ineed.abitazione;

import java.time.LocalDate;

import it.unisa.ineed.persistence.entity.Alloggio;

public record AlloggioDTO(
        String codice,
        String indirizzo,
        String tipologia,
        LocalDate dataInizioDisponibilita,
        LocalDate dataFineDisponibilita,
        String stato,
        String idArea,
        String citta,
        String zona) {

    public static AlloggioDTO da(Alloggio alloggio) {
        return new AlloggioDTO(
                alloggio.getCodice(),
                alloggio.getIndirizzo(),
                alloggio.getTipologia(),
                alloggio.getDataInizioDisponibilita(),
                alloggio.getDataFineDisponibilita(),
                alloggio.getStato() == null ? null : alloggio.getStato().name(),
                alloggio.getAreaGeografica().getIdArea(),
                alloggio.getAreaGeografica().getCitta(),
                alloggio.getAreaGeografica().getZona());
    }
}
