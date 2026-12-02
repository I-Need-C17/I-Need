package it.unisa.ineed.proposte;

import it.unisa.ineed.persistence.entity.PropostaAbbinamento;

public record PropostaAbbinamentoDTO(
        String codice,
        String codiceRichiesta,
        String idHost,
        String nomeHost,
        String cognomeHost,
        String idGuest,
        String nomeGuest,
        String cognomeGuest,
        String idOperator,
        String stato,
        String esitoHost,
        String esitoGuest) {

    public static PropostaAbbinamentoDTO da(PropostaAbbinamento proposta) {
        var host = proposta.getHost();
        var guest = proposta.getRichiesta().getGuest();
        return new PropostaAbbinamentoDTO(proposta.getCodice(),
                proposta.getRichiesta().getCodice(), host.getIdUtente(), host.getNome(),
                host.getCognome(), guest.getIdUtente(), guest.getNome(), guest.getCognome(),
                proposta.getOperator().getIdUtente(), proposta.getStato().name(),
                proposta.getEsitoHost().name(), proposta.getEsitoGuest().name());
    }
}
