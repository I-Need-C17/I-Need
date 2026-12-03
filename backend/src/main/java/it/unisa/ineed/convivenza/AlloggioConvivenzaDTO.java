package it.unisa.ineed.convivenza;

import it.unisa.ineed.persistence.entity.Alloggio;

public record AlloggioConvivenzaDTO(
        String codice,
        String indirizzo,
        String tipologia,
        String citta,
        String zona) {

    public static AlloggioConvivenzaDTO da(Alloggio alloggio) {
        return new AlloggioConvivenzaDTO(
                alloggio.getCodice(),
                alloggio.getIndirizzo(),
                alloggio.getTipologia(),
                alloggio.getAreaGeografica().getCitta(),
                alloggio.getAreaGeografica().getZona());
    }
}
