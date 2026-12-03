package it.unisa.ineed.proposte;

import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

/** Control REST di UC_GM_2: coordina esclusivamente la façade PropostaAbbinamentoService. */
@RestController
@RequestMapping("/api/v1/matching")
@PreAuthorize("hasAnyRole('HOST', 'GUEST')")
public class RispostaPropostaAbbinamentoControl {

    private final PropostaAbbinamentoService propostaAbbinamentoService;

    public RispostaPropostaAbbinamentoControl(PropostaAbbinamentoService propostaAbbinamentoService) {
        this.propostaAbbinamentoService = Objects.requireNonNull(propostaAbbinamentoService);
    }

    @GetMapping("/proposte/ricevute")
    public List<PropostaAbbinamentoDTO> recuperaProposteRicevute(
            @AuthenticationPrincipal UtenteRegistrato convivente) {
        return propostaAbbinamentoService.recuperaProposteRicevute(convivente)
                .stream()
                .map(PropostaAbbinamentoDTO::da)
                .toList();
    }

    @GetMapping("/proposte/{codice}")
    public DettaglioPropostaDTO dettaglioProposta(
            @PathVariable String codice,
            @AuthenticationPrincipal UtenteRegistrato convivente) {
        PropostaAbbinamento proposta = propostaAbbinamentoService.individuaProposta(convivente, codice);
        return propostaAbbinamentoService.componiDettaglio(proposta);
    }

    @PostMapping("/proposte/{codice}/accetta")
    public EsitoRispostaDTO accetta(
            @PathVariable String codice,
            @AuthenticationPrincipal UtenteRegistrato convivente) {
        PropostaAbbinamento proposta = propostaAbbinamentoService.individuaProposta(convivente, codice);
        if (!propostaAbbinamentoService.verificaPuoRispondere(proposta, convivente)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La proposta non consente nuove risposte.");
        }
        Boolean esito = propostaAbbinamentoService.accetta(proposta, convivente);
        if (!Boolean.TRUE.equals(esito)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Errore tecnico: impossibile registrare l'accettazione. Riprova più tardi.");
        }
        // componiDettaglio ri-legge la proposta dal DB: riflette lo stato aggiornato
        DettaglioPropostaDTO dettaglio = propostaAbbinamentoService.componiDettaglio(proposta);
        boolean convivenzaAttivata = dettaglio.proposta().stato().equals(StatoProposta.ACCETTATA.name());
        RiepilogoConvivenzaDTO riepilogo = convivenzaAttivata
                ? propostaAbbinamentoService.componiRiepilogoConvivenza(proposta)
                : null;
        return new EsitoRispostaDTO(convivenzaAttivata, dettaglio, riepilogo);
    }

    @PostMapping("/proposte/{codice}/rifiuta")
    public EsitoRispostaDTO rifiuta(
            @PathVariable String codice,
            @AuthenticationPrincipal UtenteRegistrato convivente) {
        PropostaAbbinamento proposta = propostaAbbinamentoService.individuaProposta(convivente, codice);
        propostaAbbinamentoService.rifiuta(proposta, convivente);
        // componiDettaglio ri-legge la proposta dal DB: riflette lo stato RIFIUTATA
        DettaglioPropostaDTO dettaglio = propostaAbbinamentoService.componiDettaglio(proposta);
        return new EsitoRispostaDTO(false, dettaglio, null);
    }
}
