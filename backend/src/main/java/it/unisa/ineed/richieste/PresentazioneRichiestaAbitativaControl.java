package it.unisa.ineed.richieste;

import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.richieste.dto.AreaDTO;
import it.unisa.ineed.richieste.dto.PresentabilitaDTO;
import it.unisa.ineed.richieste.dto.RichiestaAbitativaRequest;
import it.unisa.ineed.richieste.dto.RichiestaAbitativaResponse;
import jakarta.validation.Valid;

/** Control REST del caso d'uso UC_GR_1. */
@RestController
@RequestMapping("/api/v1/richieste-abitative")
@PreAuthorize("hasRole('GUEST')")
public class PresentazioneRichiestaAbitativaControl {

    private final RichiestaAbitativaService richiestaAbitativaService;

    public PresentazioneRichiestaAbitativaControl(RichiestaAbitativaService richiestaAbitativaService) {
        this.richiestaAbitativaService = Objects.requireNonNull(richiestaAbitativaService);
    }

    @GetMapping("/aree")
    public List<AreaDTO> elencaAree() {
        return richiestaAbitativaService.elencaAree().stream().map(AreaDTO::da).toList();
    }

    @GetMapping("/presentabilita")
    public PresentabilitaDTO puoPresentare(@AuthenticationPrincipal UtenteRegistrato guest) {
        String motivo = richiestaAbitativaService.motivoBloccoPresentazione(guest);
        boolean consentita = motivo == null;
        return new PresentabilitaDTO(consentita, motivo);
    }

    @GetMapping
    public List<RichiestaAbitativaResponse> recuperaRichieste(
            @AuthenticationPrincipal UtenteRegistrato guest) {
        return richiestaAbitativaService.recuperaRichieste(guest).stream()
                .map(RichiestaAbitativaResponse::da).toList();
    }

    @PostMapping
    public ResponseEntity<RichiestaAbitativaResponse> presenta(
            @AuthenticationPrincipal UtenteRegistrato guest,
            @Valid @RequestBody RichiestaAbitativaRequest payload) {
        AreaGeografica areaSelezionata = new AreaGeografica();
        areaSelezionata.setIdArea(payload.areaId());
        try {
            RichiestaAbitativa richiesta = richiestaAbitativaService.creaRichiesta(
                    guest, areaSelezionata, payload.dataInizio(), payload.dataFine());
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(RichiestaAbitativaResponse.da(richiesta));
        } catch (IllegalArgumentException errore) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, errore.getMessage());
        } catch (IllegalStateException errore) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, errore.getMessage());
        }
    }
}
