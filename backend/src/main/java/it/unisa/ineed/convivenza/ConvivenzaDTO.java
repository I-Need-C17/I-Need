package it.unisa.ineed.convivenza;

import java.time.LocalDate;

import it.unisa.ineed.persistence.entity.Convivenza;

public record ConvivenzaDTO(
        String codice,
        String idHost,
        String nomeHost,
        String cognomeHost,
        String idGuest,
        String nomeGuest,
        String cognomeGuest,
        LocalDate dataInizio,
        LocalDate dataFinePrevista,
        String stato) {

    public static ConvivenzaDTO da(Convivenza convivenza) {
        return new ConvivenzaDTO(
                convivenza.getCodice(),
                convivenza.getHost().getIdUtente(),
                convivenza.getHost().getNome(),
                convivenza.getHost().getCognome(),
                convivenza.getGuest().getIdUtente(),
                convivenza.getGuest().getNome(),
                convivenza.getGuest().getCognome(),
                convivenza.getDataInizio(),
                convivenza.getDataFinePrevista(),
                convivenza.getStato().name());
    }
}
