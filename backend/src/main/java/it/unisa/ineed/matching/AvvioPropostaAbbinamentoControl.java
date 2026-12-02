package it.unisa.ineed.matching;

import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.proposte.DettaglioHostDTO;
import it.unisa.ineed.proposte.PropostaAbbinamentoDTO;
import it.unisa.ineed.proposte.PropostaAbbinamentoService;
import it.unisa.ineed.proposte.RichiestaPropostaDTO;
import it.unisa.ineed.richieste.RichiestaAbitativaService;
import jakarta.validation.Valid;

/** Control REST di UC_GM_1: coordina esclusivamente le façade dei sottosistemi. */
@RestController
@RequestMapping("/api/v1/matching")
@PreAuthorize("hasRole('OPERATOR')")
public class AvvioPropostaAbbinamentoControl {

    private final RichiestaAbitativaService richiestaAbitativaService;
    private final MatchingService matchingService;
    private final PropostaAbbinamentoService propostaAbbinamentoService;

    public AvvioPropostaAbbinamentoControl(RichiestaAbitativaService richiestaAbitativaService,
            MatchingService matchingService, PropostaAbbinamentoService propostaAbbinamentoService) {
        this.richiestaAbitativaService = Objects.requireNonNull(richiestaAbitativaService);
        this.matchingService = Objects.requireNonNull(matchingService);
        this.propostaAbbinamentoService = Objects.requireNonNull(propostaAbbinamentoService);
    }

    @GetMapping("/richieste")
    public List<RichiestaAttivaOperatorDTO> recuperaRichiesteAttive() {
        return richiestaAbitativaService.recuperaRichiesteAttive().stream()
                .map(RichiestaAttivaOperatorDTO::da)
                .toList();
    }

    @GetMapping("/richieste/{codice}/host-idonei")
    public GraduatoriaHostDTO avviaRicercaHost(@PathVariable String codice) {
        RichiestaAbitativa richiesta = recuperaRichiesta(codice);
        if (richiesta.getStato() != StatoRichiesta.ATTIVA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La richiesta abitativa non è più ATTIVA.");
        }
        var hostIdonei = matchingService.avviaRicercaHost(richiesta);
        List<HostGraduatoriaDTO> graduatoria = hostIdonei.entrySet().stream()
                .map(entry -> HostGraduatoriaDTO.da(entry.getKey(),
                        matchingService.recuperaAlloggioHost(entry.getKey()), entry.getValue()))
                .toList();
        return new GraduatoriaHostDTO(RichiestaAttivaOperatorDTO.da(richiesta), graduatoria);
    }

    @GetMapping("/richieste/{codice}/host/{idHost}")
    public DettaglioHostDTO recuperaDettaglioHost(
            @PathVariable String codice, @PathVariable String idHost) {
        return propostaAbbinamentoService.recuperaDettaglioHostIdoneo(codice, idHost);
    }

    @PostMapping("/proposte")
    public ResponseEntity<PropostaAbbinamentoDTO> avviaProposta(
            @Valid @RequestBody RichiestaPropostaDTO richiesta,
            @AuthenticationPrincipal UtenteRegistrato operator) {
        var proposta = propostaAbbinamentoService.avviaProposta(
                richiesta.codiceRichiesta(), richiesta.idHost(), operator);
        return ResponseEntity.status(HttpStatus.CREATED).body(PropostaAbbinamentoDTO.da(proposta));
    }

    private RichiestaAbitativa recuperaRichiesta(String codice) {
        RichiestaAbitativa richiesta = richiestaAbitativaService.recuperaRichiesta(codice);
        if (richiesta == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Richiesta abitativa non trovata.");
        }
        return richiesta;
    }
}
