package it.unisa.ineed.convivenza;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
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
    private static final String MESSAGGIO_ERRORE_TECNICO =
            "Si è verificato un errore tecnico: impossibile completare l'operazione. Riprova più tardi.";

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
        richiediOperatorAutenticato();
        try {
            return convivenzaRepository.findByFiltri(null, null, null, null, null, null, null);
        } catch (DataAccessException errorePersistenza) {
            throw erroreTecnicoRepository(errorePersistenza);
        }
    }

    public Boolean verificaCriteri(
            StatoConvivenza stato,
            LocalDate inizioDa,
            LocalDate inizioA,
            LocalDate fineDa,
            LocalDate fineA,
            String nominativoHost,
            String nominativoGuest) {
        richiediOperatorAutenticato();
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
        richiediOperatorAutenticato();
        if (!verificaCriteri(stato, inizioDa, inizioA, fineDa, fineA, nominativoHost, nominativoGuest)) {
            throw new CriteriConvivenzaNonValidiException(messaggioCriteriNonValidi(inizioDa, inizioA, fineDa, fineA));
        }
        try {
            return convivenzaRepository.findByFiltri(
                    stato,
                    inizioDa,
                    inizioA,
                    fineDa,
                    fineA,
                    normalizzaNominativo(nominativoHost),
                    normalizzaNominativo(nominativoGuest));
        } catch (DataAccessException errorePersistenza) {
            throw erroreTecnicoRepository(errorePersistenza);
        }
    }

    /**
     * Recupera il dettaglio di una convivenza (UC_GC_1, passo 4). Host, Guest e alloggio
     * sono ottenuti tramite i rispettivi repository, non navigando le associazioni
     * dell'entity; se uno di essi non è disponibile il dettaglio non viene restituito
     * incompleto ma segnalato come errore tecnico.
     */
    public Convivenza recuperaDettaglio(String codice) {
        richiediOperatorAutenticato();
        try {
            Convivenza convivenza = convivenzaRepository.findById(codice)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Convivenza non trovata."));
            convivenza.setHost(recuperaUtente(convivenza.getHost()));
            convivenza.setGuest(recuperaUtente(convivenza.getGuest()));
            convivenza.setAlloggio(recuperaAlloggio(convivenza.getAlloggio()));
            return convivenza;
        } catch (DataAccessException errorePersistenza) {
            throw erroreTecnicoRepository(errorePersistenza);
        }
    }

    private UtenteRegistrato recuperaUtente(UtenteRegistrato riferimento) {
        if (riferimento == null || riferimento.getIdUtente() == null) {
            throw datiCollegatiNonDisponibili();
        }
        return utenteRegistratoRepository.findById(riferimento.getIdUtente())
                .orElseThrow(ConvivenzaService::datiCollegatiNonDisponibili);
    }

    private Alloggio recuperaAlloggio(Alloggio riferimento) {
        if (riferimento == null || riferimento.getCodice() == null) {
            throw datiCollegatiNonDisponibili();
        }
        return alloggioRepository.findById(riferimento.getCodice())
                .orElseThrow(ConvivenzaService::datiCollegatiNonDisponibili);
    }

    private static ResponseStatusException datiCollegatiNonDisponibili() {
        return new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, MESSAGGIO_ERRORE_TECNICO);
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
        return nominativo.trim().replaceAll("\\s+", " ");
    }

    private static ResponseStatusException erroreTecnicoRepository(DataAccessException errorePersistenza) {
        return new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR, MESSAGGIO_ERRORE_TECNICO, errorePersistenza);
    }

    private void richiediOperatorAutenticato() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (authentication == null || !authentication.isAuthenticated()
                || !(principal instanceof UtenteRegistrato utente)
                || utente.getRuolo() != Ruolo.OPERATOR) {
            throw new AccessDeniedException("L'operazione è riservata all'Operator.");
        }
    }
}
