package it.unisa.ineed.abitazione;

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

import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AreaGeograficaRepository;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/abitazione")
public class RegistrazioneAlloggioControl {

    private final AlloggioService alloggioService;
    private final AreaGeograficaRepository areaGeograficaRepository;

    public RegistrazioneAlloggioControl(AlloggioService alloggioService,
            AreaGeograficaRepository areaGeograficaRepository) {
        this.alloggioService = Objects.requireNonNull(alloggioService);
        this.areaGeograficaRepository = Objects.requireNonNull(areaGeograficaRepository);
    }

    @GetMapping("/aree")
    @PreAuthorize("hasRole('HOST')")
    public List<AreaGeograficaDTO> recuperaAree() {
        return alloggioService.recuperaAree().stream().map(AreaGeograficaDTO::da).toList();
    }

    @GetMapping
    @PreAuthorize("hasRole('HOST')")
    public ResponseEntity<AlloggioDTO> recuperaAlloggio(@AuthenticationPrincipal UtenteRegistrato host) {
        Alloggio alloggio = alloggioService.recuperaAlloggio(host);
        return alloggio == null ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(AlloggioDTO.da(alloggio));
    }

    @PostMapping
    @PreAuthorize("hasRole('HOST')")
    public ResponseEntity<AlloggioDTO> registraAlloggio(
            @Valid @RequestBody RichiestaAlloggioDTO richiesta,
            @AuthenticationPrincipal UtenteRegistrato host) {
        AreaGeografica area = areaGeograficaRepository.findById(richiesta.idArea().trim())
                .orElseThrow(() -> new IllegalArgumentException("Selezionare un'area geografica valida."));

        Alloggio alloggio = new Alloggio();
        alloggio.setHost(host);
        alloggio.setAreaGeografica(area);
        alloggio.setIndirizzo(richiesta.indirizzo());
        alloggio.setTipologia(richiesta.tipologia());
        alloggio.setDataInizioDisponibilita(richiesta.dataInizioDisponibilita());
        alloggio.setDataFineDisponibilita(richiesta.dataFineDisponibilita());

        alloggioService.registraAlloggio(alloggio);
        return ResponseEntity.status(HttpStatus.CREATED).body(AlloggioDTO.da(alloggio));
    }
}
