package it.unisa.ineed.convivenza;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.StatoConvivenza;

@RestController
@RequestMapping("/api/v1/convivenze")
@PreAuthorize("hasRole('OPERATOR')")
public class ConsultazioneStatoConvivenzeControl {

    private final ConvivenzaService convivenzaService;

    public ConsultazioneStatoConvivenzeControl(ConvivenzaService convivenzaService) {
        this.convivenzaService = Objects.requireNonNull(convivenzaService);
    }

    @GetMapping
    public List<ConvivenzaDTO> recuperaConvivenze(
            @RequestParam(required = false) StatoConvivenza stato,
            @RequestParam(required = false) LocalDate inizioDa,
            @RequestParam(required = false) LocalDate inizioA,
            @RequestParam(required = false) LocalDate fineDa,
            @RequestParam(required = false) LocalDate fineA,
            @RequestParam(required = false) String nominativoHost,
            @RequestParam(required = false) String nominativoGuest) {
        List<Convivenza> convivenze = haFiltri(stato, inizioDa, inizioA, fineDa, fineA, nominativoHost,
                nominativoGuest)
                        ? convivenzaService.filtraConvivenze(stato, inizioDa, inizioA, fineDa, fineA,
                                nominativoHost, nominativoGuest)
                        : convivenzaService.recuperaConvivenze();
        return convivenze.stream().map(ConvivenzaDTO::da).toList();
    }

    @GetMapping("/{codice}")
    public DettaglioConvivenzaDTO recuperaDettaglio(@PathVariable String codice) {
        Convivenza convivenza = convivenzaService.recuperaDettaglio(codice);
        return new DettaglioConvivenzaDTO(
                ConvivenzaDTO.da(convivenza),
                AlloggioConvivenzaDTO.da(convivenza.getAlloggio()));
    }

    private static boolean haFiltri(
            StatoConvivenza stato,
            LocalDate inizioDa,
            LocalDate inizioA,
            LocalDate fineDa,
            LocalDate fineA,
            String nominativoHost,
            String nominativoGuest) {
        return stato != null || inizioDa != null || inizioA != null || fineDa != null || fineA != null
                || StringUtils.hasText(nominativoHost) || StringUtils.hasText(nominativoGuest);
    }
}
