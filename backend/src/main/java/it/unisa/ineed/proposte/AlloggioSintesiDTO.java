package it.unisa.ineed.proposte;

import java.time.LocalDate;

import it.unisa.ineed.persistence.entity.Alloggio;

public record AlloggioSintesiDTO(
        String codice,
        String indirizzo,
        String tipologia,
        String idArea,
        String citta,
        String zona,
        LocalDate dataInizioDisponibilita,
        LocalDate dataFineDisponibilita,
        String stato) {

    public static AlloggioSintesiDTO da(Alloggio alloggio) {
        return new AlloggioSintesiDTO(alloggio.getCodice(), alloggio.getIndirizzo(),
                alloggio.getTipologia(), alloggio.getAreaGeografica().getIdArea(),
                alloggio.getAreaGeografica().getCitta(), alloggio.getAreaGeografica().getZona(),
                alloggio.getDataInizioDisponibilita(), alloggio.getDataFineDisponibilita(),
                alloggio.getStato().name());
    }
}
