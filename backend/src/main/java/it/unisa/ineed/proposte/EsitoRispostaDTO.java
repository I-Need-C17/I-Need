package it.unisa.ineed.proposte;

/** Esito restituito dal Control dopo l'accettazione o il rifiuto di una proposta. */
public record EsitoRispostaDTO(
        boolean convivenzaAttivata,
        DettaglioPropostaDTO dettaglio,
        RiepilogoConvivenzaDTO riepilogoConvivenza) {
}
