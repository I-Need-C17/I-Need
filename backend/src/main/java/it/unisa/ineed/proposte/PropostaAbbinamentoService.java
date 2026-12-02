package it.unisa.ineed.proposte;

import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.unisa.ineed.abitazione.AlloggioService;
import it.unisa.ineed.matching.MatchingService;
import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.EsitoRisposta;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.PropostaAbbinamentoRepository;
import it.unisa.ineed.persistence.repository.RispostaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;
import it.unisa.ineed.richieste.RichiestaAbitativaService;

/** Façade del sottosistema Gestione proposte. */
@Service
@Transactional(readOnly = true)
public class PropostaAbbinamentoService {

    private static final Set<String> DOMANDE_PREFERENZE_VISIBILI = Set.of("D-01", "D-02", "D-03");

    private final UtenteRegistratoRepository utenteRegistratoRepository;
    private final RispostaRepository rispostaRepository;
    private final PropostaAbbinamentoRepository propostaAbbinamentoRepository;
    private final ConvivenzaRepository convivenzaRepository;
    private final AlloggioService alloggioService;
    private final MatchingService matchingService;
    private final RichiestaAbitativaService richiestaAbitativaService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    public PropostaAbbinamentoService(UtenteRegistratoRepository utenteRegistratoRepository,
            RispostaRepository rispostaRepository,
            PropostaAbbinamentoRepository propostaAbbinamentoRepository,
            ConvivenzaRepository convivenzaRepository, AlloggioService alloggioService,
            MatchingService matchingService, RichiestaAbitativaService richiestaAbitativaService,
            ObjectMapper objectMapper) {
        this(utenteRegistratoRepository, rispostaRepository, propostaAbbinamentoRepository,
                convivenzaRepository, alloggioService, matchingService, richiestaAbitativaService,
                objectMapper, null);
    }

    @Autowired
    public PropostaAbbinamentoService(UtenteRegistratoRepository utenteRegistratoRepository,
            RispostaRepository rispostaRepository,
            PropostaAbbinamentoRepository propostaAbbinamentoRepository,
            ConvivenzaRepository convivenzaRepository, AlloggioService alloggioService,
            MatchingService matchingService, RichiestaAbitativaService richiestaAbitativaService,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {
        this.utenteRegistratoRepository = Objects.requireNonNull(utenteRegistratoRepository);
        this.rispostaRepository = Objects.requireNonNull(rispostaRepository);
        this.propostaAbbinamentoRepository = Objects.requireNonNull(propostaAbbinamentoRepository);
        this.convivenzaRepository = Objects.requireNonNull(convivenzaRepository);
        this.alloggioService = Objects.requireNonNull(alloggioService);
        this.matchingService = Objects.requireNonNull(matchingService);
        this.richiestaAbitativaService = Objects.requireNonNull(richiestaAbitativaService);
        this.objectMapper = Objects.requireNonNull(objectMapper);
        if (transactionManager == null) {
            this.transactionTemplate = null;
        } else {
            this.transactionTemplate = new TransactionTemplate(transactionManager);
            this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        }
    }

    public UtenteRegistrato individuaHost(String idHost) {
        richiediOperatorAutenticato();
        UtenteRegistrato host = idHost == null ? null : utenteRegistratoRepository.findById(idHost).orElse(null);
        if (host == null || host.getRuolo() != Ruolo.HOST) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Host non trovato.");
        }
        return host;
    }

    public DettaglioHostDTO getDettagliGenerali(UtenteRegistrato host) {
        richiediOperatorAutenticato();
        if (host == null || host.getRuolo() != Ruolo.HOST) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Host non trovato.");
        }
        Alloggio alloggio = alloggioService.recuperaAlloggio(host);
        if (alloggio == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "L'Host non è idoneo per la richiesta selezionata.");
        }
        List<PreferenzaHostDTO> preferenze = rispostaRepository.findByConvivente(host).stream()
                .filter(risposta -> risposta != null && risposta.getDomanda() != null
                        && DOMANDE_PREFERENZE_VISIBILI.contains(risposta.getDomanda().getIdDomanda())
                        && rispostaChiusa(risposta.getDomanda()))
                .sorted(Comparator.comparing(risposta -> risposta.getDomanda().getIdDomanda()))
                .map(risposta -> new PreferenzaHostDTO(risposta.getDomanda().getIdDomanda(),
                        risposta.getDomanda().getTesto(), risposta.getValore()))
                .toList();
        return new DettaglioHostDTO(host.getIdUtente(), host.getNome(), host.getCognome(),
                host.getEmail(), host.getDataNascita(), AlloggioSintesiDTO.da(alloggio), preferenze);
    }

    public DettaglioHostDTO recuperaDettaglioHostIdoneo(String codiceRichiesta, String idHost) {
        richiediOperatorAutenticato();
        RichiestaAbitativa richiesta = recuperaRichiestaAttiva(codiceRichiesta);
        UtenteRegistrato host = individuaHost(idHost);
        Alloggio alloggio = alloggioService.recuperaAlloggio(host);
        if (!idoneoStrutturalmente(richiesta, alloggio)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "L'Host non è idoneo per la richiesta selezionata.");
        }
        return getDettagliGenerali(host);
    }

    public Boolean verificaDisponibilitaParti(UtenteRegistrato host, UtenteRegistrato guest,
            LocalDate dataInizio, LocalDate dataFine) {
        richiediOperatorAutenticato();
        if (host == null || guest == null || dataInizio == null || dataFine == null
                || dataFine.isBefore(dataInizio)) {
            return false;
        }
        return Boolean.TRUE.equals(matchingService.verificaAssenzaImpegni(
                host, dataInizio, dataFine))
                && Boolean.TRUE.equals(matchingService.verificaAssenzaImpegni(
                        guest, dataInizio, dataFine));
    }

    @Transactional
    public PropostaAbbinamento avviaProposta(String codiceRichiesta, String idHost, UtenteRegistrato operator) {
        richiediOperator(operator);
        RichiestaAbitativa richiesta = recuperaRichiestaAttiva(codiceRichiesta);
        UtenteRegistrato host = individuaHost(idHost);
        Alloggio alloggio = alloggioService.recuperaAlloggio(host);
        if (!idoneoStrutturalmente(richiesta, alloggio)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "L'Host non è idoneo per la richiesta selezionata.");
        }
        UtenteRegistrato guest = richiesta.getGuest();
        List<UtenteRegistrato> parti = new ArrayList<>(List.of(host, guest));
        parti.sort(Comparator.comparing(UtenteRegistrato::getIdUtente));
        UtenteRegistrato primaParte = bloccaParte(parti.get(0).getIdUtente());
        UtenteRegistrato secondaParte = bloccaParte(parti.get(1).getIdUtente());
        host = Objects.equals(primaParte.getIdUtente(), host.getIdUtente()) ? primaParte : secondaParte;
        guest = Objects.equals(primaParte.getIdUtente(), guest.getIdUtente()) ? primaParte : secondaParte;
        if (!Boolean.TRUE.equals(matchingService.verificaAssenzaImpegni(
                host, richiesta.getDataInizioPermanenza(), richiesta.getDataFinePermanenza()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "L'Host non è più disponibile per una proposta di abbinamento.");
        }
        if (!Boolean.TRUE.equals(matchingService.verificaAssenzaImpegni(
                guest, richiesta.getDataInizioPermanenza(), richiesta.getDataFinePermanenza()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Il Guest non è più disponibile per una proposta di abbinamento.");
        }

        try {
            return persistiProposta(nuovaProposta(host, richiesta, operator));
        } catch (DataAccessException errorePersistenza) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Errore di persistenza: impossibile registrare la proposta. Riprova più tardi.",
                    errorePersistenza);
        }
    }

    private UtenteRegistrato bloccaParte(String idUtente) {
        return utenteRegistratoRepository.findByIdForUpdate(idUtente)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Parte della proposta non trovata."));
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Boolean registraProposta(PropostaAbbinamento proposta) {
        richiediOperatorAutenticato();
        Objects.requireNonNull(proposta, "proposta");
        try {
            if (transactionTemplate == null) {
                persistiProposta(proposta);
            } else {
                transactionTemplate.execute(status -> persistiProposta(proposta));
            }
            return Boolean.TRUE;
        } catch (DataAccessException errorePersistenza) {
            return Boolean.FALSE;
        }
    }

    private PropostaAbbinamento persistiProposta(PropostaAbbinamento proposta) {
        if (proposta.getCodice() == null || proposta.getCodice().isBlank()) {
            proposta.setCodice(generaCodice());
        }
        if (proposta.getStato() == null) {
            proposta.setStato(StatoProposta.IN_ATTESA_RISPOSTA);
        }
        if (proposta.getEsitoHost() == null) {
            proposta.setEsitoHost(EsitoRisposta.IN_ATTESA);
        }
        if (proposta.getEsitoGuest() == null) {
            proposta.setEsitoGuest(EsitoRisposta.IN_ATTESA);
        }
        return propostaAbbinamentoRepository.saveAndFlush(proposta);
    }

    private PropostaAbbinamento nuovaProposta(UtenteRegistrato host, RichiestaAbitativa richiesta,
            UtenteRegistrato operator) {
        PropostaAbbinamento proposta = new PropostaAbbinamento(host, richiesta, operator);
        proposta.setCodice(generaCodice());
        proposta.setStato(StatoProposta.IN_ATTESA_RISPOSTA);
        proposta.setEsitoHost(EsitoRisposta.IN_ATTESA);
        proposta.setEsitoGuest(EsitoRisposta.IN_ATTESA);
        return proposta;
    }

    private String generaCodice() {
        String prefisso = String.format(Locale.ROOT, "PA-%04d-", Year.now().getValue());
        for (int progressivo = 1; progressivo <= 9999; progressivo++) {
            String codice = String.format(Locale.ROOT, "%s%04d", prefisso, progressivo);
            if (!propostaAbbinamentoRepository.existsById(codice)) {
                return codice;
            }
        }
        throw new IllegalStateException("Progressivo proposte di abbinamento esaurito per l'anno corrente.");
    }

    private RichiestaAbitativa recuperaRichiestaAttiva(String codice) {
        RichiestaAbitativa richiesta = richiestaAbitativaService.recuperaRichiesta(codice);
        if (richiesta == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Richiesta abitativa non trovata.");
        }
        if (richiesta.getStato() != StatoRichiesta.ATTIVA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La richiesta abitativa non è più ATTIVA.");
        }
        return richiesta;
    }

    private boolean idoneoStrutturalmente(RichiestaAbitativa richiesta, Alloggio alloggio) {
        return alloggio != null
                && Boolean.TRUE.equals(matchingService.corrisponde(
                        richiesta.getAreaGeografica(), alloggio.getAreaGeografica()))
                && Boolean.TRUE.equals(alloggioService.coprePeriodo(alloggio,
                        richiesta.getDataInizioPermanenza(), richiesta.getDataFinePermanenza()));
    }

    private boolean rispostaChiusa(Domanda domanda) {
        String opzioni = domanda.getOpzioni();
        if (opzioni == null || opzioni.isBlank()) {
            return false;
        }
        try {
            JsonNode node = objectMapper.readTree(opzioni);
            return node != null && node.isArray() && !node.isEmpty();
        } catch (com.fasterxml.jackson.core.JsonProcessingException erroreJson) {
            throw new IllegalStateException("Opzioni non valide per la domanda " + domanda.getIdDomanda(),
                    erroreJson);
        }
    }

    private void richiediOperator(UtenteRegistrato operator) {
        if (operator == null || operator.getRuolo() != Ruolo.OPERATOR) {
            throw new AccessDeniedException("L'operazione è riservata all'Operator.");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (authentication == null || !authentication.isAuthenticated()
                || !(principal instanceof UtenteRegistrato autenticato)
                || autenticato.getRuolo() != Ruolo.OPERATOR
                || operator.getIdUtente() == null
                || autenticato.getIdUtente() == null
                || !Objects.equals(operator.getIdUtente(), autenticato.getIdUtente())) {
            throw new AccessDeniedException("L'operazione è riservata all'Operator.");
        }
    }

    private void richiediOperatorAutenticato() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (authentication == null || !authentication.isAuthenticated()
                || !(principal instanceof UtenteRegistrato operator)
                || operator.getRuolo() != Ruolo.OPERATOR) {
            throw new AccessDeniedException("L'operazione è riservata all'Operator.");
        }
    }
}
