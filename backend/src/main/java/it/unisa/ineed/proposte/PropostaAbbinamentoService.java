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
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.unisa.ineed.abitazione.AlloggioService;
import it.unisa.ineed.matching.MatchingService;
import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.Convivenza;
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
        List<PreferenzaHostDTO> preferenze = preferenzeVisibili(host);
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

    public List<PropostaAbbinamento> recuperaProposteRicevute(UtenteRegistrato convivente) {
        richiediConvivente(convivente);
        return propostaAbbinamentoRepository
                .findByHostOrRichiestaGuest(convivente, convivente).stream()
                .sorted(Comparator.comparing(PropostaAbbinamento::getCodice).reversed())
                .toList();
    }

    public PropostaAbbinamento individuaProposta(UtenteRegistrato convivente, String idProposta) {
        richiediConvivente(convivente);
        if (idProposta == null || idProposta.isBlank() || !idProposta.matches("PA-[0-9]{4}-[0-9]{4}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Codice proposta non valido.");
        }
        PropostaAbbinamento proposta = propostaAbbinamentoRepository.findById(idProposta)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proposta non trovata."));
        if (!eDestinatario(proposta, convivente)) {
            throw new AccessDeniedException("La proposta appartiene a un altro Convivente.");
        }
        return proposta;
    }

    public DettaglioPropostaDTO componiDettaglio(PropostaAbbinamento proposta) {
        UtenteRegistrato autenticato = conviventeAutenticato();
        PropostaAbbinamento persistita = individuaProposta(autenticato, proposta.getCodice());
        UtenteRegistrato host = persistita.getHost();
        UtenteRegistrato guest = persistita.getRichiesta().getGuest();
        UtenteRegistrato controparte = autenticato.getRuolo() == Ruolo.HOST ? guest : host;
        Alloggio alloggio = alloggioService.recuperaAlloggio(host);
        if (alloggio == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "L'alloggio della proposta non è disponibile.");
        }
        List<PreferenzaHostDTO> preferenze = preferenzeVisibili(controparte);
        ControparteDTO datiControparte = new ControparteDTO(controparte.getIdUtente(),
                controparte.getNome(), controparte.getCognome(), controparte.getRuolo().name());
        return new DettaglioPropostaDTO(PropostaAbbinamentoDTO.da(persistita),
                AlloggioSintesiDTO.da(alloggio), datiControparte,
                persistita.getRichiesta().getDataInizioPermanenza(),
                persistita.getRichiesta().getDataFinePermanenza(),
                preferenze, verificaPuoRispondere(persistita, autenticato));
    }

    public RiepilogoConvivenzaDTO componiRiepilogoConvivenza(PropostaAbbinamento proposta) {
        Objects.requireNonNull(proposta, "proposta");
        Convivenza convivenza = convivenzaRepository.findByProposta(proposta)
                .orElseThrow(() -> new IllegalStateException(
                        "Convivenza attivata non trovata per la proposta " + proposta.getCodice() + "."));
        return RiepilogoConvivenzaDTO.da(convivenza);
    }

    public Boolean verificaPuoRispondere(PropostaAbbinamento proposta, UtenteRegistrato convivente) {
        if (proposta == null || convivente == null
                || proposta.getStato() != StatoProposta.IN_ATTESA_RISPOSTA
                || !eDestinatario(proposta, convivente)) {
            return Boolean.FALSE;
        }
        EsitoRisposta esito = convivente.getRuolo() == Ruolo.HOST
                ? proposta.getEsitoHost() : proposta.getEsitoGuest();
        return Boolean.valueOf(esito == EsitoRisposta.IN_ATTESA);
    }

    @Transactional
    public Boolean accetta(PropostaAbbinamento proposta, UtenteRegistrato convivente) {
        richiediConvivente(convivente);
        if (!verificaPuoRispondere(proposta, convivente)) {
            return Boolean.FALSE;
        }
        try {
            PropostaAbbinamento persistita = propostaAbbinamentoRepository.findById(proposta.getCodice())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Proposta non trovata."));
            if (!verificaPuoRispondere(persistita, convivente)) {
                return Boolean.FALSE;
            }
            if (convivente.getRuolo() == Ruolo.HOST) {
                persistita.setEsitoHost(EsitoRisposta.ACCETTATA);
            } else {
                persistita.setEsitoGuest(EsitoRisposta.ACCETTATA);
            }
            propostaAbbinamentoRepository.saveAndFlush(persistita);
            if (!accettataDaEntrambi(persistita)) {
                return Boolean.TRUE;
            }
            persistita.setStato(StatoProposta.ACCETTATA);
            RichiestaAbitativa richiesta = persistita.getRichiesta();
            richiestaAbitativaService.segnaAbbinata(richiesta);
            propostaAbbinamentoRepository.saveAndFlush(persistita);
            avviaConvivenza(persistita);
            return Boolean.TRUE;
        } catch (DataAccessException errorePersistenza) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return Boolean.FALSE;
        }
    }

    @Transactional
    public void rifiuta(PropostaAbbinamento proposta, UtenteRegistrato convivente) {
        richiediConvivente(convivente);
        if (!verificaPuoRispondere(proposta, convivente)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La proposta non consente nuove risposte.");
        }
        try {
            PropostaAbbinamento persistita = propostaAbbinamentoRepository.findById(proposta.getCodice())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Proposta non trovata."));
            if (!verificaPuoRispondere(persistita, convivente)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La proposta non consente nuove risposte.");
            }
            if (convivente.getRuolo() == Ruolo.HOST) {
                persistita.setEsitoHost(EsitoRisposta.RIFIUTATA);
            } else {
                persistita.setEsitoGuest(EsitoRisposta.RIFIUTATA);
            }
            persistita.setStato(StatoProposta.RIFIUTATA);
            propostaAbbinamentoRepository.saveAndFlush(persistita);
        } catch (DataAccessException errorePersistenza) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Errore tecnico: impossibile registrare il rifiuto. Riprova più tardi.",
                    errorePersistenza);
        }
    }

    public Boolean accettataDaEntrambi(PropostaAbbinamento proposta) {
        return Boolean.valueOf(proposta != null
                && proposta.getEsitoHost() == EsitoRisposta.ACCETTATA
                && proposta.getEsitoGuest() == EsitoRisposta.ACCETTATA);
    }

    @Transactional
    public Convivenza avviaConvivenza(PropostaAbbinamento proposta) {
        Objects.requireNonNull(proposta, "proposta");
        if (!accettataDaEntrambi(proposta) || proposta.getStato() != StatoProposta.ACCETTATA) {
            throw new IllegalStateException("La convivenza può essere attivata solo dopo due accettazioni.");
        }
        var esistente = convivenzaRepository.findByProposta(proposta);
        if (esistente.isPresent()) {
            return esistente.get();
        }
        Convivenza convivenza = new Convivenza(proposta, StatoConvivenza.ATTIVA);
        convivenza.setCodice(generaCodiceConvivenza());
        convivenza.setDataInizio(proposta.getRichiesta().getDataInizioPermanenza());
        convivenza.setDataFinePrevista(proposta.getRichiesta().getDataFinePermanenza());
        convivenza.setHost(proposta.getHost());
        convivenza.setGuest(proposta.getRichiesta().getGuest());
        convivenza.setAlloggio(alloggioService.recuperaAlloggio(proposta.getHost()));
        if (convivenza.getAlloggio() == null) {
            throw new IllegalStateException("Alloggio non disponibile per la convivenza.");
        }
        return convivenzaRepository.saveAndFlush(convivenza);
    }

    private List<PreferenzaHostDTO> preferenzeVisibili(UtenteRegistrato convivente) {
        return rispostaRepository.findByConvivente(convivente).stream()
                .filter(risposta -> risposta != null && risposta.getDomanda() != null
                        && DOMANDE_PREFERENZE_VISIBILI.contains(risposta.getDomanda().getIdDomanda())
                        && rispostaChiusa(risposta.getDomanda()))
                .sorted(Comparator.comparing(risposta -> risposta.getDomanda().getIdDomanda()))
                .map(risposta -> new PreferenzaHostDTO(risposta.getDomanda().getIdDomanda(),
                        risposta.getDomanda().getTesto(), risposta.getValore()))
                .toList();
    }

    private boolean eDestinatario(PropostaAbbinamento proposta, UtenteRegistrato convivente) {
        if (proposta == null || convivente == null) {
            return false;
        }
        if (convivente.getRuolo() == Ruolo.HOST) {
            return proposta.getHost() != null
                    && Objects.equals(proposta.getHost().getIdUtente(), convivente.getIdUtente());
        }
        if (convivente.getRuolo() == Ruolo.GUEST) {
            return proposta.getRichiesta() != null && proposta.getRichiesta().getGuest() != null
                    && Objects.equals(proposta.getRichiesta().getGuest().getIdUtente(),
                            convivente.getIdUtente());
        }
        return false;
    }

    private void richiediConvivente(UtenteRegistrato convivente) {
        UtenteRegistrato autenticato = conviventeAutenticato();
        if (convivente == null || (convivente.getRuolo() != Ruolo.HOST
                && convivente.getRuolo() != Ruolo.GUEST)
                || !Objects.equals(convivente.getIdUtente(), autenticato.getIdUtente())) {
            throw new AccessDeniedException("L'operazione è riservata al destinatario della proposta.");
        }
    }

    private UtenteRegistrato conviventeAutenticato() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (authentication == null || !authentication.isAuthenticated()
                || !(principal instanceof UtenteRegistrato convivente)
                || (convivente.getRuolo() != Ruolo.HOST && convivente.getRuolo() != Ruolo.GUEST)) {
            throw new AccessDeniedException("L'operazione è riservata a Host o Guest.");
        }
        return convivente;
    }

    private String generaCodiceConvivenza() {
        String prefisso = "CV-" + Year.now().getValue() + "-";
        for (int progressivo = 1; progressivo <= 9999; progressivo++) {
            String codice = String.format(Locale.ROOT, "%s%04d", prefisso, progressivo);
            if (!convivenzaRepository.existsById(codice)) {
                return codice;
            }
        }
        throw new IllegalStateException("Progressivo convivenze esaurito per l'anno corrente.");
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
