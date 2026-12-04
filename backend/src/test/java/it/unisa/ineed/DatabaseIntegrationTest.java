package it.unisa.ineed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.ineed.abitazione.AlloggioService;
import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.EsitoRisposta;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.QuestionarioPreferenze;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoAlloggio;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AlloggioRepository;
import it.unisa.ineed.persistence.repository.AreaGeograficaRepository;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.DomandaRepository;
import it.unisa.ineed.persistence.repository.PropostaAbbinamentoRepository;
import it.unisa.ineed.persistence.repository.QuestionarioPreferenzeRepository;
import it.unisa.ineed.persistence.repository.RichiestaAbitativaRepository;
import it.unisa.ineed.persistence.repository.RispostaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;
import it.unisa.ineed.proposte.PropostaAbbinamentoService;
import it.unisa.ineed.richieste.RichiestaAbitativaService;

/**
 * Test di integrazione con PostgreSQL 15 (Test Plan §6.3, Fase 1),
 * abilitato quando INEED_DB_TESTS=true.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@EnabledIfEnvironmentVariable(named = "INEED_DB_TESTS", matches = "true")
class DatabaseIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private AreaGeograficaRepository areaGeograficaRepository;

    @Autowired
    private UtenteRegistratoRepository utenteRegistratoRepository;

    @Autowired
    private AlloggioRepository alloggioRepository;

    @Autowired
    private RichiestaAbitativaRepository richiestaAbitativaRepository;

    @Autowired
    private QuestionarioPreferenzeRepository questionarioPreferenzeRepository;

    @Autowired
    private DomandaRepository domandaRepository;

    @Autowired
    private RispostaRepository rispostaRepository;

    @Autowired
    private PropostaAbbinamentoRepository propostaAbbinamentoRepository;

    @MockitoSpyBean
    private ConvivenzaRepository convivenzaRepository;

    @Autowired
    private RichiestaAbitativaService richiestaAbitativaService;

    @Autowired
    private AlloggioService alloggioService;

    @Autowired
    private PropostaAbbinamentoService propostaAbbinamentoService;

    @BeforeEach
    void cleanDatabase() {
        SecurityContextHolder.clearContext();
        convivenzaRepository.deleteAllInBatch();
        propostaAbbinamentoRepository.deleteAllInBatch();
        richiestaAbitativaRepository.deleteAllInBatch();
        alloggioRepository.deleteAllInBatch();
        rispostaRepository.deleteAllInBatch();
        domandaRepository.deleteAllInBatch();
        questionarioPreferenzeRepository.deleteAllInBatch();
        utenteRegistratoRepository.deleteAllInBatch();
        areaGeograficaRepository.deleteAllInBatch();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void databaseConnectionIsHealthy() {
        Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        assertThat(result).isEqualTo(1);
    }

    @Test
    void TC_GM_1_9_persistenzaPostgresCreaPropostaSenzaCambiareStatoRichiesta() {
        AreaGeografica area = creaArea("AREA-GM-01", "Milano", "Navigli");
        UtenteRegistrato host = creaUtente(
                "U-HOST-GM-01", "Emanuele", "Russo", "emanuele.gm@example.test", Ruolo.HOST);
        UtenteRegistrato guest = creaUtente(
                "U-GUEST-GM-01", "Marco", "Rossi", "marco.gm@example.test", Ruolo.GUEST);
        UtenteRegistrato operator = creaUtente(
                "U-OP-GM-01", "Luigi", "Bianchi", "luigi.gm@example.test", Ruolo.OPERATOR);
        creaAlloggio("AL-GM-01", host, area, "Via Ripa 25", "Stanza singola",
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        RichiestaAbitativa richiesta = creaRichiesta("RA-2027-0001", guest, area, StatoRichiesta.ATTIVA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));

        autentica(operator);
        PropostaAbbinamento proposta = propostaAbbinamentoService.avviaProposta(
                richiesta.getCodice(), host.getIdUtente(), operator);
        PropostaAbbinamento persistita = propostaAbbinamentoRepository.findById(proposta.getCodice()).orElseThrow();

        assertThat(proposta.getCodice()).matches("PA-\\d{4}-\\d{4}");
        assertThat(persistita.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
        assertThat(proposta.getEsitoHost()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(proposta.getEsitoGuest()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(richiestaAbitativaRepository.findById(richiesta.getCodice()).orElseThrow().getStato())
                .isEqualTo(StatoRichiesta.ATTIVA);
    }

    @Test
    void TC_GM_2_3_rollbackPostgresRipristinaPropostaRichiestaENessunaConvivenza() {
        AreaGeografica area = creaArea("AREA-GM-ROLLBACK", "Milano", "Città Studi");
        UtenteRegistrato host = creaUtente(
                "U-HOST-GM-ROLLBACK", "Giulia", "Bianchi", "giulia.rollback@example.test", Ruolo.HOST);
        UtenteRegistrato guest = creaUtente(
                "U-GUEST-GM-ROLLBACK", "Luca", "Rossi", "luca.rollback@example.test", Ruolo.GUEST);
        UtenteRegistrato operator = creaUtente(
                "U-OP-GM-ROLLBACK", "Luigi", "Verdi", "luigi.rollback@example.test", Ruolo.OPERATOR);
        creaAlloggio("AL-GM-ROLLBACK", host, area, "Via Giovanni Pacini 14",
                "Stanza singola in appartamento condiviso", LocalDate.of(2027, 2, 1),
                LocalDate.of(2027, 6, 30));
        RichiestaAbitativa richiesta = creaRichiesta(
                "RA-2027-0098", guest, area, StatoRichiesta.ATTIVA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        PropostaAbbinamento proposta = creaProposta(
                "PA-2027-0098", host, richiesta, operator, StatoProposta.IN_ATTESA_RISPOSTA,
                EsitoRisposta.ACCETTATA, EsitoRisposta.IN_ATTESA);
        autentica(guest);
        AtomicBoolean convivenzaPersistitaPrimaDellErrore = new AtomicBoolean(false);
        doAnswer(invocazione -> {
            Convivenza convivenza = invocazione.getArgument(0);
            entityManager.persist(convivenza);
            entityManager.flush();
            assertThat(entityManager.createQuery("select count(c) from Convivenza c", Long.class)
                    .getSingleResult()).isEqualTo(1L);
            convivenzaPersistitaPrimaDellErrore.set(true);
            throw new DataAccessResourceFailureException("errore simulato dopo il flush della convivenza");
        }).when(convivenzaRepository).saveAndFlush(any(Convivenza.class));

        assertThat(propostaAbbinamentoService.accetta(proposta, guest)).isFalse();
        assertThat(convivenzaPersistitaPrimaDellErrore).isTrue();

        EntityManager verificaPersistenza = entityManagerFactory.createEntityManager();
        try {
            verificaPersistenza.getTransaction().begin();
            PropostaAbbinamento persistita = verificaPersistenza.find(
                    PropostaAbbinamento.class, proposta.getCodice());
            RichiestaAbitativa richiestaPersistita = verificaPersistenza.find(
                    RichiestaAbitativa.class, richiesta.getCodice());

            assertThat(persistita).isNotNull();
            assertThat(persistita.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
            assertThat(persistita.getEsitoHost()).isEqualTo(EsitoRisposta.ACCETTATA);
            assertThat(persistita.getEsitoGuest()).isEqualTo(EsitoRisposta.IN_ATTESA);
            assertThat(richiestaPersistita).isNotNull();
            assertThat(richiestaPersistita.getStato()).isEqualTo(StatoRichiesta.ATTIVA);
            assertThat(verificaPersistenza.createQuery("select count(c) from Convivenza c", Long.class)
                    .getSingleResult()).isZero();
            verificaPersistenza.getTransaction().commit();
        } finally {
            if (verificaPersistenza.getTransaction().isActive()) {
                verificaPersistenza.getTransaction().rollback();
            }
            verificaPersistenza.close();
        }
    }

    @Test
    void TC_GM_2_9_doppiaAccettazionePersisteConvivenzaStatoPropostaERichiestaAbbinata() {
        AreaGeografica area = creaArea("AREA-GM-DOPPIA", "Milano", "Città Studi");
        UtenteRegistrato host = creaUtente(
                "U-HOST-GM-DOPPIA", "Giulia", "Bianchi", "giulia.doppia@example.test", Ruolo.HOST);
        UtenteRegistrato guest = creaUtente(
                "U-GUEST-GM-DOPPIA", "Luca", "Rossi", "luca.doppia@example.test", Ruolo.GUEST);
        UtenteRegistrato operator = creaUtente(
                "U-OP-GM-DOPPIA", "Luigi", "Verdi", "luigi.doppia@example.test", Ruolo.OPERATOR);
        creaAlloggio("AL-GM-DOPPIA", host, area, "Via Giovanni Pacini 14",
                "Stanza singola in appartamento condiviso", LocalDate.of(2027, 2, 1),
                LocalDate.of(2027, 6, 30));
        RichiestaAbitativa richiesta = creaRichiesta(
                "RA-2027-0099", guest, area, StatoRichiesta.ATTIVA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        PropostaAbbinamento proposta = creaProposta(
                "PA-2027-0099", host, richiesta, operator, StatoProposta.IN_ATTESA_RISPOSTA,
                EsitoRisposta.ACCETTATA, EsitoRisposta.IN_ATTESA);

        autentica(guest);
        assertThat(propostaAbbinamentoService.accetta(proposta, guest)).isTrue();

        PropostaAbbinamento propostaPersistita =
                propostaAbbinamentoRepository.findById(proposta.getCodice()).orElseThrow();
        RichiestaAbitativa richiestaPersistita =
                richiestaAbitativaRepository.findById(richiesta.getCodice()).orElseThrow();
        Convivenza convivenzaPersistita =
                convivenzaRepository.findByProposta(propostaPersistita).orElseThrow();

        assertThat(propostaPersistita.getStato()).isEqualTo(StatoProposta.ACCETTATA);
        assertThat(propostaPersistita.getEsitoHost()).isEqualTo(EsitoRisposta.ACCETTATA);
        assertThat(propostaPersistita.getEsitoGuest()).isEqualTo(EsitoRisposta.ACCETTATA);
        assertThat(richiestaPersistita.getStato()).isEqualTo(StatoRichiesta.ABBINATA);
        assertThat(convivenzaPersistita.getStato()).isEqualTo(StatoConvivenza.ATTIVA);
        assertThat(convivenzaPersistita.getProposta().getCodice()).isEqualTo(proposta.getCodice());
        assertThat(convivenzaRepository.findByProposta(propostaPersistita)).isPresent();
        assertThat(convivenzaRepository.count()).isEqualTo(1);

        assertThat(propostaAbbinamentoRepository.count()).isEqualTo(1);
        assertThat(richiestaAbitativaRepository.count()).isEqualTo(1);
    }

    @Test
    void registraPropostaPostgresPersisteLaPropostaConStatiIniziali() {
        AreaGeografica area = creaArea("AREA-GM-02", "Milano", "Navigli");
        UtenteRegistrato host = creaUtente(
                "U-HOST-GM-02", "Emanuele", "Russo", "emanuele.gm2@example.test", Ruolo.HOST);
        UtenteRegistrato guest = creaUtente(
                "U-GUEST-GM-02", "Marco", "Rossi", "marco.gm2@example.test", Ruolo.GUEST);
        UtenteRegistrato operator = creaUtente(
                "U-OP-GM-02", "Luigi", "Bianchi", "luigi.gm2@example.test", Ruolo.OPERATOR);
        RichiestaAbitativa richiesta = creaRichiesta("RA-2027-0002", guest, area, StatoRichiesta.ATTIVA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        PropostaAbbinamento proposta = new PropostaAbbinamento(host, richiesta, operator);

        autentica(operator);
        assertThat(propostaAbbinamentoService.registraProposta(proposta)).isTrue();

        PropostaAbbinamento persistita = propostaAbbinamentoRepository.findById(proposta.getCodice()).orElseThrow();
        assertThat(proposta.getCodice()).matches("PA-\\d{4}-\\d{4}");
        assertThat(persistita.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
        assertThat(persistita.getEsitoHost()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(persistita.getEsitoGuest()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(propostaAbbinamentoRepository.count()).isEqualTo(1);
    }

    @Test
    void TC_GM_1_7_registraPropostaRitornaFalseSenzaRecordParzialeSuVincoloPostgres() {
        UtenteRegistrato operator = creaUtente(
                "U-OP-GM-03", "Luigi", "Bianchi", "luigi.gm3@example.test", Ruolo.OPERATOR);
        autentica(operator);
        long propostePrima = propostaAbbinamentoRepository.count();

        assertThat(propostaAbbinamentoService.registraProposta(
                new PropostaAbbinamento(null, null, operator))).isFalse();

        assertThat(propostaAbbinamentoRepository.count()).isEqualTo(propostePrima);
    }

    @Test
    void avviaPropostaConcorrenteConHostCondivisoConsenteUnSoloInvio() throws Exception {
        AreaGeografica area = creaArea("AREA-GM-RACE", "Milano", "Navigli");
        UtenteRegistrato host = creaUtente(
                "U-HOST-GM-RACE", "Emanuele", "Russo", "emanuele.race@example.test", Ruolo.HOST);
        UtenteRegistrato guestUno = creaUtente(
                "U-GUEST-GM-RACE-1", "Marco", "Rossi", "marco.race1@example.test", Ruolo.GUEST);
        UtenteRegistrato guestDue = creaUtente(
                "U-GUEST-GM-RACE-2", "Paolo", "Ferri", "paolo.race2@example.test", Ruolo.GUEST);
        UtenteRegistrato operator = creaUtente(
                "U-OP-GM-RACE", "Luigi", "Bianchi", "luigi.race@example.test", Ruolo.OPERATOR);
        creaAlloggio("AL-GM-RACE", host, area, "Via Ripa 25", "Stanza singola",
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        RichiestaAbitativa richiestaUno = creaRichiesta(
                "RA-2027-RACE-01", guestUno, area, StatoRichiesta.ATTIVA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        RichiestaAbitativa richiestaDue = creaRichiesta(
                "RA-2027-RACE-02", guestDue, area, StatoRichiesta.ATTIVA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch pronte = new CountDownLatch(2);
        CountDownLatch avvia = new CountDownLatch(1);
        try {
            Future<PropostaAbbinamento> prima = executor.submit(
                    () -> avviaPropostaInParallelo(richiestaUno, host, operator, pronte, avvia));
            Future<PropostaAbbinamento> seconda = executor.submit(
                    () -> avviaPropostaInParallelo(richiestaDue, host, operator, pronte, avvia));

            assertThat(pronte.await(10, TimeUnit.SECONDS)).isTrue();
            avvia.countDown();

            List<PropostaAbbinamento> riuscite = new ArrayList<>();
            List<ResponseStatusException> conflitti = new ArrayList<>();
            for (Future<PropostaAbbinamento> risultato : List.of(prima, seconda)) {
                try {
                    riuscite.add(risultato.get(20, TimeUnit.SECONDS));
                } catch (ExecutionException eccezione) {
                    assertThat(eccezione.getCause()).isInstanceOf(ResponseStatusException.class);
                    ResponseStatusException conflitto = (ResponseStatusException) eccezione.getCause();
                    assertThat(conflitto.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    conflitti.add(conflitto);
                }
            }

            assertThat(riuscite).hasSize(1);
            assertThat(conflitti).hasSize(1);
            assertThat(propostaAbbinamentoRepository.findAll())
                    .extracting(PropostaAbbinamento::getStato)
                    .containsExactly(StatoProposta.IN_ATTESA_RISPOSTA);
        } finally {
            avvia.countDown();
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void persistsAndReadsAllDomainEntities() {
        AreaGeografica area = creaArea("AREA-MI-NAV", "Milano", "Navigli");
        UtenteRegistrato host = creaUtente("HOST-1", "Marta", "Verdi", "marta.verdi@example.test", Ruolo.HOST);
        UtenteRegistrato guest = creaUtente("GUEST-1", "Andrea", "Neri", "andrea.neri@example.test", Ruolo.GUEST);
        UtenteRegistrato operator = creaUtente("OP-1", "Luigi", "Bianchi", "luigi.operator@example.test", Ruolo.OPERATOR);

        Alloggio alloggio = creaAlloggio("ALL-1", host, area, "Via Tortona 10", "Stanza singola",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31));
        RichiestaAbitativa richiesta = creaRichiesta("REQ-1", guest, area, StatoRichiesta.ABBINATA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 7, 31));

        QuestionarioPreferenze questionario = new QuestionarioPreferenze();
        questionario.setIdQuestionario("Q-1");
        questionarioPreferenzeRepository.saveAndFlush(questionario);

        Domanda domanda = new Domanda();
        domanda.setIdDomanda("DOM-1");
        domanda.setTesto("Orario preferito di rientro?");
        domanda.setOpzioni("[\"Entro le 22\",\"Flessibile\"]");
        domanda.setQuestionario(questionario);
        domandaRepository.saveAndFlush(domanda);

        Risposta risposta = new Risposta();
        risposta.setIdRisposta("RISP-1");
        risposta.setValore("Entro le 22");
        risposta.setConvivente(guest);
        risposta.setDomanda(domanda);
        rispostaRepository.saveAndFlush(risposta);

        PropostaAbbinamento proposta = creaProposta("PA-2027-0001", host, richiesta, operator,
                StatoProposta.ACCETTATA, EsitoRisposta.ACCETTATA, EsitoRisposta.ACCETTATA);
        Convivenza convivenza = creaConvivenza("CV-2027-0001", proposta, host, guest, alloggio,
                StatoConvivenza.ATTIVA, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 7, 31));

        Convivenza loadedConvivenza = convivenzaRepository.findById(convivenza.getCodice()).orElseThrow();
        assertThat(loadedConvivenza.getStato()).isEqualTo(StatoConvivenza.ATTIVA);
        assertThat(loadedConvivenza.getHost().getIdUtente()).isEqualTo("HOST-1");
        assertThat(loadedConvivenza.getGuest().getIdUtente()).isEqualTo("GUEST-1");
        assertThat(loadedConvivenza.getAlloggio().getCodice()).isEqualTo("ALL-1");
        assertThat(loadedConvivenza.getProposta().getCodice()).isEqualTo("PA-2027-0001");

        Domanda loadedDomanda = domandaRepository.findById("DOM-1").orElseThrow();
        assertThat(loadedDomanda.getOpzioni()).contains("Entro le 22");
        assertThat(rispostaRepository.findById("RISP-1")).isPresent();
    }

    @Test
    void enforcesMandatoryAssociationsAndUniquenessConstraints() {
        AreaGeografica area = creaArea("AREA-MI-ISO", "Milano", "Isola");
        UtenteRegistrato host = creaUtente("HOST-2", "Giulia", "Bianchi", "giulia.bianchi@example.test", Ruolo.HOST);
        UtenteRegistrato guest = creaUtente("GUEST-2", "Luca", "Rossi", "luca.rossi@example.test", Ruolo.GUEST);
        UtenteRegistrato operator = creaUtente("OP-2", "Jean", "Claude", "jean.operator@example.test", Ruolo.OPERATOR);

        Alloggio missingHost = new Alloggio();
        missingHost.setCodice("ALL-NO-HOST");
        missingHost.setAreaGeografica(area);
        missingHost.setStato(StatoAlloggio.DISPONIBILE);
        assertThatThrownBy(() -> alloggioRepository.saveAndFlush(missingHost))
                .isInstanceOf(DataIntegrityViolationException.class);

        Alloggio missingArea = new Alloggio();
        missingArea.setCodice("ALL-NO-AREA");
        missingArea.setHost(host);
        missingArea.setStato(StatoAlloggio.DISPONIBILE);
        assertThatThrownBy(() -> alloggioRepository.saveAndFlush(missingArea))
                .isInstanceOf(DataIntegrityViolationException.class);

        Alloggio validAlloggio = creaAlloggio("ALL-2", host, area, "Via Borsieri 5", "Monolocale",
                LocalDate.of(2027, 1, 10), LocalDate.of(2027, 11, 30));

        Alloggio duplicateHostAlloggio = new Alloggio();
        duplicateHostAlloggio.setCodice("ALL-2-DUP");
        duplicateHostAlloggio.setHost(host);
        duplicateHostAlloggio.setAreaGeografica(area);
        duplicateHostAlloggio.setStato(StatoAlloggio.DISPONIBILE);
        assertThatThrownBy(() -> alloggioRepository.saveAndFlush(duplicateHostAlloggio))
                .isInstanceOf(DataIntegrityViolationException.class);

        RichiestaAbitativa missingGuest = new RichiestaAbitativa();
        missingGuest.setCodice("REQ-NO-GUEST");
        missingGuest.setAreaGeografica(area);
        missingGuest.setStato(StatoRichiesta.ATTIVA);
        assertThatThrownBy(() -> richiestaAbitativaRepository.saveAndFlush(missingGuest))
                .isInstanceOf(DataIntegrityViolationException.class);

        RichiestaAbitativa validRichiesta = creaRichiesta("REQ-2", guest, area, StatoRichiesta.ABBINATA,
                LocalDate.of(2027, 3, 1), LocalDate.of(2027, 8, 31));
        PropostaAbbinamento proposta = creaProposta("PA-2027-0005", host, validRichiesta, operator,
                StatoProposta.ACCETTATA, EsitoRisposta.ACCETTATA, EsitoRisposta.ACCETTATA);

        Convivenza missingProposta = new Convivenza();
        missingProposta.setCodice("CV-NO-PROP");
        missingProposta.setHost(host);
        missingProposta.setGuest(guest);
        missingProposta.setAlloggio(validAlloggio);
        missingProposta.setStato(StatoConvivenza.ATTIVA);
        assertThatThrownBy(() -> convivenzaRepository.saveAndFlush(missingProposta))
                .isInstanceOf(DataIntegrityViolationException.class);

        creaConvivenza("CV-2027-0002", proposta, host, guest, validAlloggio,
                StatoConvivenza.ATTIVA, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 8, 31));

        Convivenza duplicateProposta = new Convivenza();
        duplicateProposta.setCodice("CV-2027-DUP");
        duplicateProposta.setProposta(proposta);
        duplicateProposta.setHost(host);
        duplicateProposta.setGuest(guest);
        duplicateProposta.setAlloggio(validAlloggio);
        duplicateProposta.setStato(StatoConvivenza.ATTIVA);
        assertThatThrownBy(() -> convivenzaRepository.saveAndFlush(duplicateProposta))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findByCittaAndZonaReturnsMatchingAreaOrEmpty() {
        creaArea("AREA-MI-CS", "Milano", "Città Studi");

        assertThat(areaGeograficaRepository.findByCittaAndZona("Milano", "Città Studi"))
                .isPresent()
                .get()
                .extracting(AreaGeografica::getIdArea)
                .isEqualTo("AREA-MI-CS");

        assertThat(areaGeograficaRepository.findByCittaAndZona("Milano", "Brera")).isEmpty();
    }

    @Test
    void creaRichiestaUsaIlProgressivoMassimoPersistitoPerAnno() {
        int anno = Year.now().getValue();
        AreaGeografica area = creaArea("AREA-MI-NAV", "Milano", "Navigli");
        UtenteRegistrato guest = creaUtente(
                "GUEST-UC-GR-1", "Marco", "Rossi", "marco.rossi@example.test", Ruolo.GUEST);
        creaRichiesta(
                "RA-" + anno + "-0007",
                guest,
                area,
                StatoRichiesta.ABBINATA,
                LocalDate.now().plusMonths(2),
                LocalDate.now().plusMonths(4));

        QuestionarioPreferenze questionario = new QuestionarioPreferenze();
        questionario.setIdQuestionario("QP-01");
        questionarioPreferenzeRepository.saveAndFlush(questionario);
        for (int indice = 1; indice <= 5; indice++) {
            Domanda domanda = new Domanda();
            domanda.setIdDomanda("D-GR-" + indice);
            domanda.setTesto("Domanda di test " + indice);
            domanda.setOpzioni("[]");
            domanda.setQuestionario(questionario);
            domandaRepository.saveAndFlush(domanda);

            Risposta risposta = new Risposta();
            risposta.setIdRisposta("R-GR-" + indice);
            risposta.setValore("Risposta " + indice);
            risposta.setConvivente(guest);
            risposta.setDomanda(domanda);
            rispostaRepository.saveAndFlush(risposta);
        }

        LocalDate inizio = LocalDate.now().plusMonths(2);
        LocalDate fine = LocalDate.now().plusMonths(4);
        RichiestaAbitativa creata = richiestaAbitativaService.creaRichiesta(guest, area, inizio, fine);

        assertThat(creata.getCodice()).isEqualTo("RA-" + anno + "-0008");
        assertThat(creata.getStato()).isEqualTo(StatoRichiesta.ATTIVA);
        assertThat(richiestaAbitativaRepository.findById(creata.getCodice()))
                .isPresent()
                .get()
                .extracting(RichiestaAbitativa::getCodice)
                .isEqualTo(creata.getCodice());
    }

    @Test
    void existsByGuestAndStatoChecksGuestAndState() {
        AreaGeografica area = creaArea("AREA-MI-NAV", "Milano", "Navigli");
        UtenteRegistrato guestConRichiesta = creaUtente("GUEST-3", "Sara", "Conti", "sara@example.test", Ruolo.GUEST);
        UtenteRegistrato altroGuest = creaUtente("GUEST-4", "Elena", "Moretti", "elena@example.test", Ruolo.GUEST);

        creaRichiesta("REQ-3", guestConRichiesta, area, StatoRichiesta.ATTIVA,
                LocalDate.of(2027, 4, 1), LocalDate.of(2027, 9, 30));

        assertThat(richiestaAbitativaRepository.existsByGuestAndStato(guestConRichiesta, StatoRichiesta.ATTIVA))
                .isTrue();
        assertThat(richiestaAbitativaRepository.existsByGuestAndStato(guestConRichiesta, StatoRichiesta.ABBINATA))
                .isFalse();
        assertThat(richiestaAbitativaRepository.existsByGuestAndStato(altroGuest, StatoRichiesta.ATTIVA))
                .isFalse();
    }

    @Test
    void findByHostReturnsHostAlloggioOrEmpty() {
        AreaGeografica area = creaArea("AREA-MI-NAV", "Milano", "Navigli");
        UtenteRegistrato hostConAlloggio = creaUtente("HOST-3", "Paolo", "Ferri", "paolo@example.test", Ruolo.HOST);
        UtenteRegistrato hostSenzaAlloggio = creaUtente("HOST-4", "Emanuele", "Russo", "emanuele@example.test", Ruolo.HOST);

        creaAlloggio("ALL-3", hostConAlloggio, area, "Alzaia Naviglio Grande 20", "Bilocale",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31));

        assertThat(alloggioRepository.findByHost(hostConAlloggio))
                .isPresent()
                .get()
                .extracting(Alloggio::getCodice)
                .isEqualTo("ALL-3");

        assertThat(alloggioRepository.findByHost(hostSenzaAlloggio)).isEmpty();
    }

    @Test
    void alloggioServicePersistsAndRecoversRegistrationWithNextFreeCode() {
        int anno = Year.now().getValue();
        AreaGeografica area = creaArea("AREA-MI-NAV", "Milano", "Navigli");
        UtenteRegistrato altroHost = creaUtente(
                "HOST-GA-EXISTING", "Marta", "Verdi", "marta.ga@example.test", Ruolo.HOST);
        UtenteRegistrato host = creaUtente(
                "HOST-GA-NEW", "Emanuele", "Russo", "emanuele.ga@example.test", Ruolo.HOST);
        creaAlloggio("AL-" + anno + "-0001", altroHost, area, "Via Tortona 10",
                "Stanza singola in appartamento condiviso",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31));
        LocalDate inizio = LocalDate.now().plusMonths(2);
        LocalDate fine = inizio.plusMonths(4);

        Alloggio creato = alloggioService.creaAlloggio(
                host, area.getIdArea(), "Via Ripa di Porta Ticinese 25",
                "Stanza singola in appartamento condiviso", inizio, fine);

        assertThat(creato.getCodice()).isEqualTo("AL-" + anno + "-0002");
        assertThat(creato.getStato()).isEqualTo(StatoAlloggio.DISPONIBILE);
        assertThat(alloggioRepository.findById(creato.getCodice()))
                .isPresent()
                .get()
                .extracting(Alloggio::getCodice)
                .isEqualTo(creato.getCodice());
        assertThat(alloggioRepository.findByHost(host))
                .isPresent()
                .get()
                .extracting(Alloggio::getCodice)
                .isEqualTo(creato.getCodice());

        Alloggio recuperato = alloggioService.recuperaAlloggio(host);
        assertThat(recuperato.getAreaGeografica().getIdArea()).isEqualTo(area.getIdArea());
        assertThat(recuperato.getIndirizzo()).isEqualTo("Via Ripa di Porta Ticinese 25");
        assertThat(recuperato.getTipologia()).isEqualTo("Stanza singola in appartamento condiviso");
        assertThat(recuperato.getDataInizioDisponibilita()).isEqualTo(inizio);
        assertThat(recuperato.getDataFineDisponibilita()).isEqualTo(fine);
    }

    @Test
    void registraAlloggioPersistsAndAssociatesHost() {
        AreaGeografica area = creaArea("AREA-MI-NAV", "Milano", "Navigli");
        UtenteRegistrato host = creaUtente(
                "HOST-GA-REGISTRATION", "Emanuele", "Russo", "emanuele.registration@example.test", Ruolo.HOST);
        Alloggio alloggio = new Alloggio();
        alloggio.setHost(host);
        alloggio.setAreaGeografica(area);
        alloggio.setIndirizzo("Via Ripa di Porta Ticinese 25");
        alloggio.setTipologia("Stanza singola in appartamento condiviso");
        alloggio.setDataInizioDisponibilita(LocalDate.of(2027, 2, 1));
        alloggio.setDataFineDisponibilita(LocalDate.of(2027, 6, 30));

        assertThat(alloggioService.registraAlloggio(alloggio)).isTrue();

        assertThat(alloggio.getCodice()).matches("AL-\\d{4}-\\d{4}");
        assertThat(alloggio.getStato()).isEqualTo(StatoAlloggio.DISPONIBILE);
        assertThat(host.getAlloggio()).isNotNull();
        assertThat(host.getAlloggio().getCodice()).isEqualTo(alloggio.getCodice());
        assertThat(host.getAlloggio().getStato()).isEqualTo(StatoAlloggio.DISPONIBILE);
        assertThat(alloggioRepository.findById(alloggio.getCodice())).isPresent();
        assertThat(alloggioRepository.findByHost(host))
                .isPresent()
                .get()
                .extracting(Alloggio::getCodice)
                .isEqualTo(alloggio.getCodice());
    }

    @Test
    void registraAlloggioRestituisceFalseSuViolazioneVincoloDbSenzaPersistenzaNeAssociazione() {
        AreaGeografica area = creaArea("AREA-MI-NAV", "Milano", "Navigli");
        UtenteRegistrato hostNonPersistito = new UtenteRegistrato();
        hostNonPersistito.setIdUtente("HOST-GA-MISSING");
        hostNonPersistito.setRuolo(Ruolo.HOST);
        Alloggio alloggio = new Alloggio();
        alloggio.setHost(hostNonPersistito);
        alloggio.setAreaGeografica(area);
        alloggio.setIndirizzo("Via Ripa di Porta Ticinese 25");
        alloggio.setTipologia("Stanza singola in appartamento condiviso");
        alloggio.setDataInizioDisponibilita(LocalDate.of(2027, 2, 1));
        alloggio.setDataFineDisponibilita(LocalDate.of(2027, 6, 30));

        assertThat(alloggioService.registraAlloggio(alloggio)).isFalse();

        assertThat(hostNonPersistito.getAlloggio()).isNull();
        assertThat(alloggioRepository.findAll()).isEmpty();
    }

    @Test
    void findByFiltriFiltersConvivenzeOnPostgresql() {
        AreaGeografica area = creaArea("AREA-MI-NAV", "Milano", "Navigli");
        UtenteRegistrato host1 = creaUtente("HOST-F1", "Marta", "Verdi", "marta.f1@example.test", Ruolo.HOST);
        UtenteRegistrato host2 = creaUtente("HOST-F2", "Chiara", "Galli", "chiara.f2@example.test", Ruolo.HOST);
        UtenteRegistrato guest1 = creaUtente("GUEST-F1", "Andrea", "Neri", "andrea.f1@example.test", Ruolo.GUEST);
        UtenteRegistrato guest2 = creaUtente("GUEST-F2", "Davide", "Moretti", "davide.f2@example.test", Ruolo.GUEST);
        UtenteRegistrato host3 = creaUtente("HOST-F3", "Chiara", "Galli", "chiara.f3@example.test", Ruolo.HOST);
        UtenteRegistrato guest3 = creaUtente("GUEST-F3", "Davide", "Moretti", "davide.f3@example.test", Ruolo.GUEST);
        UtenteRegistrato operator = creaUtente("OP-F1", "Luigi", "Operator", "luigi.f1@example.test", Ruolo.OPERATOR);

        Alloggio alloggio1 = creaAlloggio("ALL-F1", host1, area, "Via Savona 1", "Stanza",
                LocalDate.of(2026, 1, 1), LocalDate.of(2027, 12, 31));
        Alloggio alloggio2 = creaAlloggio("ALL-F2", host2, area, "Via Solari 2", "Stanza",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31));
        Alloggio alloggio3 = creaAlloggio("ALL-F3", host3, area, "Via Solari 3", "Stanza",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31));

        RichiestaAbitativa req1 = creaRichiesta("REQ-F1", guest1, area, StatoRichiesta.ABBINATA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        RichiestaAbitativa req2 = creaRichiesta("REQ-F2", guest2, area, StatoRichiesta.ABBINATA,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 9, 30));
        RichiestaAbitativa req3 = creaRichiesta("REQ-F3", guest3, area, StatoRichiesta.ABBINATA,
                LocalDate.of(2027, 4, 1), LocalDate.of(2027, 9, 30));

        PropostaAbbinamento prop1 = creaProposta("PA-F1", host1, req1, operator,
                StatoProposta.ACCETTATA, EsitoRisposta.ACCETTATA, EsitoRisposta.ACCETTATA);
        PropostaAbbinamento prop2 = creaProposta("PA-F2", host2, req2, operator,
                StatoProposta.ACCETTATA, EsitoRisposta.ACCETTATA, EsitoRisposta.ACCETTATA);
        PropostaAbbinamento prop3 = creaProposta("PA-F3", host3, req3, operator,
                StatoProposta.ACCETTATA, EsitoRisposta.ACCETTATA, EsitoRisposta.ACCETTATA);

        creaConvivenza("CV-2027-F1", prop1, host1, guest1, alloggio1,
                StatoConvivenza.ATTIVA, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        creaConvivenza("CV-2026-F2", prop2, host2, guest2, alloggio2,
                StatoConvivenza.CONCLUSA, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 9, 30));
        creaConvivenza("CV-2027-F3", prop3, host3, guest3, alloggio3,
                StatoConvivenza.ATTIVA, LocalDate.of(2027, 4, 1), LocalDate.of(2027, 9, 30));

        List<Convivenza> tutte = convivenzaRepository.findByFiltri(null, null, null, null, null, null, null);
        assertThat(tutte).extracting(Convivenza::getCodice)
                .containsExactlyInAnyOrder("CV-2027-F1", "CV-2026-F2", "CV-2027-F3");

        List<Convivenza> soloAttive = convivenzaRepository.findByFiltri(
                StatoConvivenza.ATTIVA, null, null, null, null, null, null);
        assertThat(soloAttive).extracting(Convivenza::getCodice)
                .containsExactly("CV-2027-F3", "CV-2027-F1");

        List<Convivenza> perPeriodoEHost = convivenzaRepository.findByFiltri(
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 12, 31),
                "Chiara Galli",
                "Davide Moretti");
        assertThat(perPeriodoEHost).extracting(Convivenza::getCodice)
                .containsExactly("CV-2026-F2");

        assertThat(convivenzaRepository.findByFiltri(
                        null, null, null, null, null, "cHiArA gAlLi", null))
                .extracting(Convivenza::getCodice)
                .containsExactlyInAnyOrder("CV-2026-F2", "CV-2027-F3");
        assertThat(convivenzaRepository.findByFiltri(
                        null, null, null, null, null, null, "dAvIdE mOrEtTi"))
                .extracting(Convivenza::getCodice)
                .containsExactlyInAnyOrder("CV-2026-F2", "CV-2027-F3");
        assertThat(convivenzaRepository.findByFiltri(
                        null, null, null, null, null, "Nominativo inesistente", null))
                .isEmpty();
    }

    private AreaGeografica creaArea(String id, String citta, String zona) {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea(id);
        area.setCitta(citta);
        area.setZona(zona);
        return areaGeograficaRepository.saveAndFlush(area);
    }

    private UtenteRegistrato creaUtente(String id, String nome, String cognome, String email, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(id);
        utente.setNome(nome);
        utente.setCognome(cognome);
        utente.setEmail(email);
        utente.setPassword("hashed-password");
        utente.setDataNascita(LocalDate.of(1995, 5, 15));
        utente.setRuolo(ruolo);
        return utenteRegistratoRepository.saveAndFlush(utente);
    }

    private Alloggio creaAlloggio(String codice, UtenteRegistrato host, AreaGeografica area, String indirizzo,
            String tipologia, LocalDate inizio, LocalDate fine) {
        Alloggio alloggio = new Alloggio();
        alloggio.setCodice(codice);
        alloggio.setHost(host);
        alloggio.setAreaGeografica(area);
        alloggio.setIndirizzo(indirizzo);
        alloggio.setTipologia(tipologia);
        alloggio.setDataInizioDisponibilita(inizio);
        alloggio.setDataFineDisponibilita(fine);
        alloggio.setStato(StatoAlloggio.DISPONIBILE);
        return alloggioRepository.saveAndFlush(alloggio);
    }

    private RichiestaAbitativa creaRichiesta(String codice, UtenteRegistrato guest, AreaGeografica area,
            StatoRichiesta stato, LocalDate inizio, LocalDate fine) {
        RichiestaAbitativa richiesta = new RichiestaAbitativa(guest, area, inizio, fine);
        richiesta.setCodice(codice);
        richiesta.setStato(stato);
        return richiestaAbitativaRepository.saveAndFlush(richiesta);
    }

    private PropostaAbbinamento creaProposta(String codice, UtenteRegistrato host, RichiestaAbitativa richiesta,
            UtenteRegistrato operator, StatoProposta stato, EsitoRisposta esitoHost, EsitoRisposta esitoGuest) {
        PropostaAbbinamento proposta = new PropostaAbbinamento(host, richiesta, operator);
        proposta.setCodice(codice);
        proposta.setStato(stato);
        proposta.setEsitoHost(esitoHost);
        proposta.setEsitoGuest(esitoGuest);
        return propostaAbbinamentoRepository.saveAndFlush(proposta);
    }

    private Convivenza creaConvivenza(String codice, PropostaAbbinamento proposta, UtenteRegistrato host,
            UtenteRegistrato guest, Alloggio alloggio, StatoConvivenza stato, LocalDate inizio, LocalDate fine) {
        Convivenza convivenza = new Convivenza(proposta, stato);
        convivenza.setCodice(codice);
        convivenza.setHost(host);
        convivenza.setGuest(guest);
        convivenza.setAlloggio(alloggio);
        convivenza.setDataInizio(inizio);
        convivenza.setDataFinePrevista(fine);
        return convivenzaRepository.saveAndFlush(convivenza);
    }

    private PropostaAbbinamento avviaPropostaInParallelo(
            RichiestaAbitativa richiesta,
            UtenteRegistrato host,
            UtenteRegistrato operator,
            CountDownLatch pronte,
            CountDownLatch avvia) throws InterruptedException {
        SecurityContextHolder.clearContext();
        pronte.countDown();
        if (!avvia.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Avvio concorrente non ricevuto");
        }
        try {
            autentica(operator);
            return propostaAbbinamentoService.avviaProposta(
                    richiesta.getCodice(), host.getIdUtente(), operator);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static void autentica(UtenteRegistrato operator) {
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        operator,
                        "token",
                        List.of(new SimpleGrantedAuthority("ROLE_OPERATOR"))));
        SecurityContextHolder.setContext(securityContext);
    }
}
