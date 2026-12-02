package it.unisa.ineed.matching;

import java.time.LocalDate;

import it.unisa.ineed.persistence.entity.RichiestaAbitativa;

public record RichiestaAttivaOperatorDTO(
        String codice,
        String idGuest,
        String nomeGuest,
        String cognomeGuest,
        String idArea,
        String citta,
        String zona,
        LocalDate dataInizioPermanenza,
        LocalDate dataFinePermanenza,
        String stato) {

    public static RichiestaAttivaOperatorDTO da(RichiestaAbitativa richiesta) {
        return new RichiestaAttivaOperatorDTO(richiesta.getCodice(),
                richiesta.getGuest().getIdUtente(), richiesta.getGuest().getNome(),
                richiesta.getGuest().getCognome(), richiesta.getAreaGeografica().getIdArea(),
                richiesta.getAreaGeografica().getCitta(), richiesta.getAreaGeografica().getZona(),
                richiesta.getDataInizioPermanenza(), richiesta.getDataFinePermanenza(),
                richiesta.getStato().name());
    }
}
