package it.unisa.ineed.matching;

import java.time.LocalDate;

import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

public record HostGraduatoriaDTO(
        String idHost,
        String nome,
        String cognome,
        String codiceAlloggio,
        String citta,
        String zona,
        String indirizzo,
        String tipologia,
        LocalDate dataInizioDisponibilita,
        LocalDate dataFineDisponibilita,
        Double punteggio) {

    public static HostGraduatoriaDTO da(UtenteRegistrato host, Alloggio alloggio, Double punteggio) {
        if (alloggio == null) {
            return new HostGraduatoriaDTO(host.getIdUtente(), host.getNome(), host.getCognome(),
                    null, null, null, null, null, null, null, punteggio);
        }
        return new HostGraduatoriaDTO(host.getIdUtente(), host.getNome(), host.getCognome(),
                alloggio.getCodice(), alloggio.getAreaGeografica().getCitta(),
                alloggio.getAreaGeografica().getZona(), alloggio.getIndirizzo(),
                alloggio.getTipologia(), alloggio.getDataInizioDisponibilita(),
                alloggio.getDataFineDisponibilita(), punteggio);
    }
}
