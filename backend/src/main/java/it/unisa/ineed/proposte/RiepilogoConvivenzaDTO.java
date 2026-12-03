package it.unisa.ineed.proposte;

import java.time.LocalDate;

import it.unisa.ineed.persistence.entity.Convivenza;

public record RiepilogoConvivenzaDTO(
        String codice,
        String stato,
        LocalDate dataInizio,
        LocalDate dataFinePrevista) {

    public static RiepilogoConvivenzaDTO da(Convivenza convivenza) {
        return new RiepilogoConvivenzaDTO(convivenza.getCodice(), convivenza.getStato().name(),
                convivenza.getDataInizio(), convivenza.getDataFinePrevista());
    }
}
