package it.unisa.ineed.richieste.dto;

import java.time.LocalDate;

import it.unisa.ineed.persistence.entity.RichiestaAbitativa;

public record RichiestaAbitativaResponse(
        String codice,
        AreaDTO area,
        LocalDate dataInizio,
        LocalDate dataFine,
        String stato) {

    public static RichiestaAbitativaResponse da(RichiestaAbitativa richiesta) {
        return new RichiestaAbitativaResponse(
                richiesta.getCodice(),
                AreaDTO.da(richiesta.getAreaGeografica()),
                richiesta.getDataInizioPermanenza(),
                richiesta.getDataFinePermanenza(),
                richiesta.getStato().name());
    }
}
