package it.unisa.ineed.proposte;

public record EsitoRispostaDTO(
        String statoProposta,
        String esito,
        String statoRichiesta,
        ConvivenzaAttivataDTO convivenza) {
}
