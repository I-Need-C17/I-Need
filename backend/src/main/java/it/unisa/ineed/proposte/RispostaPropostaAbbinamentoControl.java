package it.unisa.ineed.proposte;

import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

/** Control REST di UC_GM_2: consultazione e risposta alle proposte. */
@RestController
@RequestMapping("/api/v1/proposte")
@PreAuthorize("hasAnyRole('HOST', 'GUEST')")
public class RispostaPropostaAbbinamentoControl {

    private final PropostaAbbinamentoService propostaAbbinamentoService;

    public RispostaPropostaAbbinamentoControl(
            PropostaAbbinamentoService propostaAbbinamentoService) {
        this.propostaAbbinamentoService = Objects.requireNonNull(propostaAbbinamentoService);
    }

    @GetMapping
    public List<PropostaAbbinamentoDTO> recuperaProposte(
            @AuthenticationPrincipal UtenteRegistrato convivente) {
        return propostaAbbinamentoService.recuperaProposteRicevute(convivente).stream()
                .map(PropostaAbbinamentoDTO::da)
                .toList();
    }

    @GetMapping("/{codice}")
    public DettaglioPropostaDTO recuperaDettaglio(
            @PathVariable String codice,
            @AuthenticationPrincipal UtenteRegistrato convivente) {
        PropostaAbbinamento proposta =
                propostaAbbinamentoService.individuaProposta(convivente, codice);
        return propostaAbbinamentoService.componiDettaglio(proposta);
    }

    @PostMapping("/{codice}/accetta")
    public EsitoRispostaDTO accetta(
            @PathVariable String codice,
            @AuthenticationPrincipal UtenteRegistrato convivente) {
        PropostaAbbinamento proposta =
                propostaAbbinamentoService.individuaProposta(convivente, codice);
        if (!Boolean.TRUE.equals(propostaAbbinamentoService.verificaPuoRispondere(proposta, convivente))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La proposta non consente nuove risposte.");
        }
        if (!Boolean.TRUE.equals(propostaAbbinamentoService.accetta(proposta, convivente))) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Errore tecnico: impossibile registrare l'accettazione.");
        }
        PropostaAbbinamento aggiornata =
                propostaAbbinamentoService.individuaProposta(convivente, codice);
        Convivenza convivenza = aggiornata.getStato().name().equals("ACCETTATA")
                ? propostaAbbinamentoService.avviaConvivenza(aggiornata)
                : null;
        String esito = convivente.getRuolo().name().equals("HOST")
                ? aggiornata.getEsitoHost().name()
                : aggiornata.getEsitoGuest().name();
        return new EsitoRispostaDTO(aggiornata.getStato().name(),
                esito,
                aggiornata.getRichiesta().getStato().name(),
                convivenza == null ? null : ConvivenzaAttivataDTO.da(convivenza));
    }

    @PostMapping("/{codice}/rifiuta")
    public ResponseEntity<EsitoRispostaDTO> rifiuta(
            @PathVariable String codice,
            @AuthenticationPrincipal UtenteRegistrato convivente) {
        PropostaAbbinamento proposta =
                propostaAbbinamentoService.individuaProposta(convivente, codice);
        if (!Boolean.TRUE.equals(propostaAbbinamentoService.verificaPuoRispondere(proposta, convivente))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La proposta non consente nuove risposte.");
        }
        propostaAbbinamentoService.rifiuta(proposta, convivente);
        PropostaAbbinamento aggiornata =
                propostaAbbinamentoService.individuaProposta(convivente, codice);
        String esitoRisposta = convivente.getRuolo().name().equals("HOST")
                ? aggiornata.getEsitoHost().name()
                : aggiornata.getEsitoGuest().name();
        EsitoRispostaDTO esito = new EsitoRispostaDTO(
                aggiornata.getStato().name(),
                esitoRisposta,
                StatoRichiesta.ATTIVA.name(),
                null);
        return ResponseEntity.ok(esito);
    }
}
