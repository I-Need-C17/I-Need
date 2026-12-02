package it.unisa.ineed.matching;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.ineed.abitazione.AlloggioService;
import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.QuestionarioPreferenze;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoAlloggio;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.DomandaRepository;
import it.unisa.ineed.persistence.repository.PropostaAbbinamentoRepository;
import it.unisa.ineed.persistence.repository.QuestionarioPreferenzeRepository;
import it.unisa.ineed.persistence.repository.RispostaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;

/** Façade del sottosistema Gestione matching. */
@Service
@Transactional(readOnly = true)
public class MatchingService {

    private final UtenteRegistratoRepository utenteRegistratoRepository;
    private final QuestionarioPreferenzeRepository questionarioPreferenzeRepository;
    private final DomandaRepository domandaRepository;
    private final RispostaRepository rispostaRepository;
    private final PropostaAbbinamentoRepository propostaAbbinamentoRepository;
    private final ConvivenzaRepository convivenzaRepository;
    private final AlloggioService alloggioService;
    private final ModuloAIClient moduloAIClient;

    public MatchingService(UtenteRegistratoRepository utenteRegistratoRepository,
            QuestionarioPreferenzeRepository questionarioPreferenzeRepository,
            DomandaRepository domandaRepository, RispostaRepository rispostaRepository,
            PropostaAbbinamentoRepository propostaAbbinamentoRepository,
            ConvivenzaRepository convivenzaRepository, AlloggioService alloggioService,
            ModuloAIClient moduloAIClient) {
        this.utenteRegistratoRepository = Objects.requireNonNull(utenteRegistratoRepository);
        this.questionarioPreferenzeRepository = Objects.requireNonNull(questionarioPreferenzeRepository);
        this.domandaRepository = Objects.requireNonNull(domandaRepository);
        this.rispostaRepository = Objects.requireNonNull(rispostaRepository);
        this.propostaAbbinamentoRepository = Objects.requireNonNull(propostaAbbinamentoRepository);
        this.convivenzaRepository = Objects.requireNonNull(convivenzaRepository);
        this.alloggioService = Objects.requireNonNull(alloggioService);
        this.moduloAIClient = Objects.requireNonNull(moduloAIClient);
    }

    public Map<UtenteRegistrato, Double> avviaRicercaHost(RichiestaAbitativa richiesta) {
        richiediOperatorAutenticato();
        if (richiesta == null || richiesta.getStato() != StatoRichiesta.ATTIVA) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "La richiesta abitativa non è ATTIVA.");
        }

        List<UtenteRegistrato> hostIdonei = new ArrayList<>();
        for (UtenteRegistrato host : recuperaTuttiGliHost().stream()
                .sorted(Comparator.comparing(UtenteRegistrato::getIdUtente))
                .toList()) {
            Alloggio alloggio = alloggioService.recuperaAlloggio(host);
            if (alloggio != null && corrisponde(richiesta.getAreaGeografica(),
                            alloggio.getAreaGeografica())
                    && alloggio.getStato() == StatoAlloggio.DISPONIBILE
                    && Boolean.TRUE.equals(alloggioService.coprePeriodo(alloggio,
                            richiesta.getDataInizioPermanenza(), richiesta.getDataFinePermanenza()))
                    && verificaAssenzaImpegni(host, richiesta.getDataInizioPermanenza(),
                            richiesta.getDataFinePermanenza())) {
                aggiungiIdoneo(hostIdonei, host);
            }
        }
        if (hostIdonei.isEmpty()) {
            return Map.of();
        }

        QuestionarioPreferenze questionario = questionarioPreferenzeRepository.findById("QP-01")
                .orElseThrow(() -> new IllegalStateException("Questionario delle preferenze QP-01 non trovato."));
        List<Domanda> domande = domandaRepository.findByQuestionario(questionario).stream()
                .sorted(Comparator.comparing(Domanda::getIdDomanda))
                .toList();
        List<Risposta> risposteGuest = rispostaRepository.findByConvivente(richiesta.getGuest());
        Map<UtenteRegistrato, Double> graduatoria = new LinkedHashMap<>();
        for (UtenteRegistrato host : hostIdonei) {
            Double punteggio = calcolaCompatibilita(
                    domande, rispostaRepository.findByConvivente(host), risposteGuest);
            if (punteggio == null || !Double.isFinite(punteggio) || punteggio < 0.0 || punteggio > 1.0) {
                throw new ModuloAIException("Punteggio di compatibilità non valido ricevuto dal Modulo AI.");
            }
            assegnaPunteggio(graduatoria, host, punteggio);
        }
        return ordinaPerPunteggioDecrescente(graduatoria);
    }

    public List<UtenteRegistrato> recuperaTuttiGliHost() {
        return utenteRegistratoRepository.findByRuolo(Ruolo.HOST);
    }

    public Boolean corrisponde(AreaGeografica areaRichiesta, AreaGeografica areaAlloggio) {
        if (areaRichiesta == null || areaAlloggio == null) {
            return false;
        }
        if (areaRichiesta.getIdArea() != null && areaRichiesta.getIdArea().equals(areaAlloggio.getIdArea())) {
            return true;
        }
        return areaRichiesta.getCitta() != null && !areaRichiesta.getCitta().isBlank()
                && areaRichiesta.getZona() != null && !areaRichiesta.getZona().isBlank()
                && areaAlloggio.getCitta() != null && !areaAlloggio.getCitta().isBlank()
                && areaAlloggio.getZona() != null && !areaAlloggio.getZona().isBlank()
                && Objects.equals(areaRichiesta.getCitta(), areaAlloggio.getCitta())
                && Objects.equals(areaRichiesta.getZona(), areaAlloggio.getZona());
    }

    public Boolean verificaAssenzaImpegni(UtenteRegistrato utente, LocalDate dataInizio, LocalDate dataFine) {
        if (utente == null || dataInizio == null || dataFine == null || dataFine.isBefore(dataInizio)) {
            return false;
        }
        if (utente.getRuolo() == Ruolo.HOST) {
            return !propostaAbbinamentoRepository.existsByHostAndStato(
                    utente, StatoProposta.IN_ATTESA_RISPOSTA)
                    && !convivenzaRepository.existsByHostAndStato(
                            utente, StatoConvivenza.ATTIVA);
        }
        if (utente.getRuolo() == Ruolo.GUEST) {
            return !propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(
                    utente, StatoProposta.IN_ATTESA_RISPOSTA)
                    && !convivenzaRepository.existsByGuestAndStato(
                            utente, StatoConvivenza.ATTIVA);
        }
        return false;
    }

    public Alloggio recuperaAlloggioHost(UtenteRegistrato host) {
        richiediOperatorAutenticato();
        return host == null ? null : alloggioService.recuperaAlloggio(host);
    }

    public void aggiungiIdoneo(List<UtenteRegistrato> hostIdonei, UtenteRegistrato host) {
        hostIdonei.add(host);
    }

    public Double calcolaCompatibilita(List<Domanda> elencoDomande, List<Risposta> risposteHost,
            List<Risposta> risposteGuest) {
        return moduloAIClient.calcolaCompatibilita(elencoDomande, risposteHost, risposteGuest);
    }

    public void assegnaPunteggio(Map<UtenteRegistrato, Double> graduatoria,
            UtenteRegistrato host, Double punteggio) {
        graduatoria.put(host, punteggio);
    }

    public Map<UtenteRegistrato, Double> ordinaPerPunteggioDecrescente(
            Map<UtenteRegistrato, Double> graduatoria) {
        Map<UtenteRegistrato, Double> ordinata = new LinkedHashMap<>();
        graduatoria.entrySet().stream()
                .sorted(Map.Entry.<UtenteRegistrato, Double>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(entry -> entry.getKey().getIdUtente()))
                .forEach(entry -> ordinata.put(entry.getKey(), entry.getValue()));
        return ordinata;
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
