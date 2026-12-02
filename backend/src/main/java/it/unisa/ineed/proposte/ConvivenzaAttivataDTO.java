package it.unisa.ineed.proposte;

import java.time.LocalDate;

import it.unisa.ineed.persistence.entity.Convivenza;

public record ConvivenzaAttivataDTO(
        String codice,
        String stato,
        LocalDate dataInizio,
        LocalDate dataFinePrevista,
        String codiceProposta) {

    public static ConvivenzaAttivataDTO da(Convivenza convivenza) {
        return new ConvivenzaAttivataDTO(convivenza.getCodice(), convivenza.getStato().name(),
                convivenza.getDataInizio(), convivenza.getDataFinePrevista(),
                convivenza.getProposta().getCodice());
    }
}
