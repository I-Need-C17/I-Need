package it.unisa.ineed.convivenza;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.repository.AlloggioRepository;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;

@Service
@Transactional(readOnly = true)
public class ConvivenzaService {

    private static final String MESSAGGIO_PERIODO_INIZIO_NON_VALIDO =
            "Periodo di inizio non valido: la data «al» non può precedere la data «dal».";
    private static final String MESSAGGIO_PERIODO_FINE_NON_VALIDO =
            "Periodo di fine non valido: la data «al» non può precedere la data «dal».";

    private final UtenteRegistratoRepository utenteRegistratoRepository;
    private final AlloggioRepository alloggioRepository;
    private final ConvivenzaRepository convivenzaRepository;

    public ConvivenzaService(
            UtenteRegistratoRepository utenteRegistratoRepository,
            AlloggioRepository alloggioRepository,
            ConvivenzaRepository convivenzaRepository) {
        this.utenteRegistratoRepository = Objects.requireNonNull(utenteRegistratoRepository);
        this.alloggioRepository = Objects.requireNonNull(alloggioRepository);
        this.convivenzaRepository = Objects.requireNonNull(convivenzaRepository);
    }

    public List<Convivenza> recuperaConvivenze() {
        return convivenzaRepository.findByFiltri(null, null, null, null, null, null, null);
    }

    public Boolean verificaCriteri(
            StatoConvivenza stato,
            LocalDate inizioDa,
            LocalDate inizioA,
            LocalDate fineDa,
            LocalDate fineA,
            String nominativoHost,
            String nominativoGuest) {
        boolean periodoInizioValido = inizioDa == null || inizioA == null || !inizioA.isBefore(inizioDa);
        boolean periodoFineValido = fineDa == null || fineA == null || !fineA.isBefore(fineDa);
        return periodoInizioValido && periodoFineValido;
    }

    public List<Convivenza> filtraConvivenze(
            StatoConvivenza stato,
            LocalDate inizioDa,
            LocalDate inizioA,
            LocalDate fineDa,
            LocalDate fineA,
            String nominativoHost,
            String nominativoGuest) {
        if (!verificaCriteri(stato, inizioDa, inizioA, fineDa, fineA, nominativoHost, nominativoGuest)) {
            throw new CriteriConvivenzaNonValidiException(messaggioCriteriNonValidi(inizioDa, inizioA, fineDa, fineA));
        }
        return convivenzaRepository.findByFiltri(
                stato,
                inizioDa,
                inizioA,
                fineDa,
                fineA,
                normalizzaNominativo(nominativoHost),
                normalizzaNominativo(nominativoGuest));
    }

    public Convivenza recuperaDettaglio(String codice) {
        return convivenzaRepository.findById(codice)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Convivenza non trovata."));
    }

    private static String messaggioCriteriNonValidi(
            LocalDate inizioDa,
            LocalDate inizioA,
            LocalDate fineDa,
            LocalDate fineA) {
        StringBuilder messaggio = new StringBuilder();
        if (inizioDa != null && inizioA != null && inizioA.isBefore(inizioDa)) {
            messaggio.append(MESSAGGIO_PERIODO_INIZIO_NON_VALIDO);
        }
        if (fineDa != null && fineA != null && fineA.isBefore(fineDa)) {
            if (messaggio.length() > 0) {
                messaggio.append(' ');
            }
            messaggio.append(MESSAGGIO_PERIODO_FINE_NON_VALIDO);
        }
        return messaggio.toString();
    }

    private static String normalizzaNominativo(String nominativo) {
        if (nominativo == null || nominativo.isBlank()) {
            return null;
        }
        return nominativo.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
