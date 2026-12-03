package it.unisa.ineed.dataset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import it.unisa.ineed.dataset.CaricatoreDataset.ScriptSetup;
import it.unisa.ineed.dataset.CaricatoreDataset.SuiteTest;
import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.EsitoRisposta;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AlloggioRepository;
import it.unisa.ineed.persistence.repository.AreaGeograficaRepository;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.PropostaAbbinamentoRepository;
import it.unisa.ineed.persistence.repository.RichiestaAbitativaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;

/**
 * Verifica dei dataset di test e dimostrativo (issue #40) su PostgreSQL 15:
 * popolamento, integrità, ripristino delle condizioni iniziali e conformità
 * alle precondizioni delle suite della TCS v1.0.1 (§2.5 e schede TC_*).
 * Abilitato, come DatabaseIntegrationTest, quando INEED_DB_TESTS=true.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@EnabledIfEnvironmentVariable(named = "INEED_DB_TESTS", matches = "true")
class DatasetIntegrationTest {

    private static final List<String> TABELLE = List.of(
            "area_geografica", "utente_registrato", "questionario_preferenze", "domanda", "risposta",
            "alloggio", "richiesta_abitativa", "proposta_abbinamento", "convivenza");

    /** Host con alloggio compatibile con la richiesta (stessa area, periodo coperto) e senza impegni (RF_GM_1, RF_GM_3). */
    private static final String HOST_IDONEI = """
            select a.host_id
              from alloggio a
              join richiesta_abitativa r on r.area_geografica_id = a.area_geografica_id
             where r.codice = ?
               and a.stato = 'DISPONIBILE'
               and a.data_inizio_disponibilita <= r.data_inizio_permanenza
               and a.data_fine_disponibilita >= r.data_fine_permanenza
               and not exists (select 1 from proposta_abbinamento p
                                where p.host_id = a.host_id and p.stato = 'IN_ATTESA_RISPOSTA')
               and not exists (select 1 from convivenza c
                                where c.host_id = a.host_id and c.stato = 'ATTIVA')
             order by a.host_id
            """;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UtenteRegistratoRepository utenteRegistratoRepository;

    @Autowired
    private AreaGeograficaRepository areaGeograficaRepository;

    @Autowired
    private AlloggioRepository alloggioRepository;

    @Autowired
    private RichiestaAbitativaRepository richiestaAbitativaRepository;

    @Autowired
    private PropostaAbbinamentoRepository propostaAbbinamentoRepository;

    @Autowired
    private ConvivenzaRepository convivenzaRepository;

    private CaricatoreDataset caricatore;

    @BeforeEach
    void preparaCaricatore() {
        caricatore = new CaricatoreDataset(dataSource);
    }

    @AfterEach
    void lasciaDatabaseVuoto() {
        caricatore.svuota();
    }

    // -------------------------------------------------------------------------
    // Popolamento e integrità del dataset di test (tutte le suite)
    // -------------------------------------------------------------------------

    @ParameterizedTest
    @EnumSource(SuiteTest.class)
    void ogniSuiteContieneUtentiDeiTreRuoliEQuestionariPrecompilati(SuiteTest suite) {
        caricatore.ripristinaSuite(suite);

        assertThat(conta("select count(*) from utente_registrato where ruolo = 'GUEST'")).isEqualTo(6);
        assertThat(conta("select count(*) from utente_registrato where ruolo = 'HOST'")).isEqualTo(5);
        assertThat(conta("select count(*) from utente_registrato where ruolo = 'OPERATOR'")).isEqualTo(2);
        assertThat(conta("select count(*) from area_geografica")).isEqualTo(3);
        assertThat(conta("select count(*) from questionario_preferenze")).isEqualTo(1);
        assertThat(conta("select count(*) from domanda where questionario_id = 'QP-01'")).isEqualTo(5);
        assertThat(conta("select count(*) from risposta")).isEqualTo(55);

        // Ogni Host e Guest risponde a tutte e cinque le domande, gli Operator a nessuna.
        assertThat(jdbcTemplate.queryForList("""
                select u.id_utente from utente_registrato u
                 where u.ruolo in ('HOST', 'GUEST')
                   and (select count(distinct r.domanda_id) from risposta r where r.convivente_id = u.id_utente) <> 5
                """, String.class)).isEmpty();
        assertThat(conta("""
                select count(*) from risposta r join utente_registrato u on u.id_utente = r.convivente_id
                 where u.ruolo = 'OPERATOR'
                """)).isZero();
    }

    @ParameterizedTest
    @EnumSource(SuiteTest.class)
    void ogniSuiteRispettaIVincoliDelModello(SuiteTest suite) {
        caricatore.ripristinaSuite(suite);

        // Risposte chiuse tra le opzioni ammesse della domanda.
        assertThat(conta("""
                select count(*) from risposta r join domanda d on d.id_domanda = r.domanda_id
                 where jsonb_array_length(d.opzioni) > 0 and not d.opzioni @> to_jsonb(r.valore)
                """)).isZero();
        // Ruoli coerenti con le estremità delle associazioni (SDD §3.4.2).
        assertThat(conta("""
                select count(*) from alloggio a join utente_registrato u on u.id_utente = a.host_id
                 where u.ruolo <> 'HOST'
                """)).isZero();
        assertThat(conta("""
                select count(*) from richiesta_abitativa r join utente_registrato u on u.id_utente = r.guest_id
                 where u.ruolo <> 'GUEST'
                """)).isZero();
        assertThat(conta("""
                select count(*) from proposta_abbinamento p
                  join utente_registrato h on h.id_utente = p.host_id
                  join utente_registrato o on o.id_utente = p.operator_id
                 where h.ruolo <> 'HOST' or o.ruolo <> 'OPERATOR'
                """)).isZero();
        // Periodi validi.
        assertThat(conta("select count(*) from alloggio where data_fine_disponibilita < data_inizio_disponibilita")).isZero();
        assertThat(conta("select count(*) from richiesta_abitativa where data_fine_permanenza < data_inizio_permanenza")).isZero();
        assertThat(conta("select count(*) from convivenza where data_fine_prevista < data_inizio")).isZero();
        // Stato della proposta coerente con gli esiti delle parti (statechart SCD_GM_PropostaAbbinamento).
        assertThat(conta("""
                select count(*) from proposta_abbinamento
                 where (stato = 'ACCETTATA' and (esito_host <> 'ACCETTATA' or esito_guest <> 'ACCETTATA'))
                    or (stato = 'RIFIUTATA' and esito_host <> 'RIFIUTATA' and esito_guest <> 'RIFIUTATA')
                    or (stato = 'IN_ATTESA_RISPOSTA' and (esito_host = 'RIFIUTATA' or esito_guest = 'RIFIUTATA'
                        or (esito_host = 'ACCETTATA' and esito_guest = 'ACCETTATA')))
                """)).isZero();
        // Ogni convivenza nasce da una proposta accettata delle stesse parti, sull'alloggio dell'Host.
        assertThat(conta("""
                select count(*) from convivenza c
                  join proposta_abbinamento p on p.codice = c.proposta_id
                  join richiesta_abitativa r on r.codice = p.richiesta_id
                  join alloggio a on a.codice = c.alloggio_id
                 where p.stato <> 'ACCETTATA' or p.host_id <> c.host_id or r.guest_id <> c.guest_id
                    or a.host_id <> c.host_id or r.stato <> 'ABBINATA'
                """)).isZero();
        // Proposte e convivenze nel periodo e nell'area dell'alloggio dell'Host (RF_GM_1, TCS §2.5).
        assertThat(conta("""
                select count(*) from proposta_abbinamento p
                  join richiesta_abitativa r on r.codice = p.richiesta_id
                  left join alloggio a on a.host_id = p.host_id
                 where a.codice is null
                    or a.area_geografica_id <> r.area_geografica_id
                    or a.data_inizio_disponibilita > r.data_inizio_permanenza
                    or a.data_fine_disponibilita < r.data_fine_permanenza
                """)).isZero();
        assertThat(conta("""
                select count(*) from convivenza c join alloggio a on a.codice = c.alloggio_id
                 where c.data_inizio < a.data_inizio_disponibilita or c.data_fine_prevista > a.data_fine_disponibilita
                """)).isZero();
        // Al più una richiesta attiva per Guest (RF_GR_1).
        assertThat(conta("""
                select count(*) from (select guest_id from richiesta_abitativa where stato = 'ATTIVA'
                                       group by guest_id having count(*) > 1) t
                """)).isZero();
    }

    @Test
    void accountDiTestAccessibiliConPasswordDocumentataEEmailFittizie() {
        caricatore.ripristinaSuite(SuiteTest.TC_GR_1);

        List<UtenteRegistrato> utenti = utenteRegistratoRepository.findAll();
        assertThat(utenti).hasSize(13);
        assertThat(utenti).allSatisfy(u -> {
            assertThat(passwordEncoder.matches(CaricatoreDataset.PASSWORD_TEST, u.getPassword())).isTrue();
            assertThat(u.getEmail()).endsWith("@test.ineed.example");
        });
        assertThat(utenti).extracting(UtenteRegistrato::getEmail).doesNotHaveDuplicates();
        assertThat(utenteRegistratoRepository.findByEmail("marco.rossi@test.ineed.example"))
                .get().extracting(UtenteRegistrato::getIdUtente).isEqualTo("U-GUEST-01");
    }

    // -------------------------------------------------------------------------
    // Precondizioni delle suite TCS
    // -------------------------------------------------------------------------

    @Test
    void suiteTcGr1RispettaLePrecondizioni() {
        caricatore.ripristinaSuite(SuiteTest.TC_GR_1);

        UtenteRegistrato marco = utente("U-GUEST-01");
        UtenteRegistrato luca = utente("U-GUEST-02");
        UtenteRegistrato andrea = utente("U-GUEST-04");

        // SG1: Marco senza richieste, proposte pendenti o convivenze; RA-2027-0001 assente.
        assertThat(richiestaAbitativaRepository.findById("RA-2027-0001")).isEmpty();
        assertThat(richiestaAbitativaRepository.findByGuest(marco)).isEmpty();
        assertThat(propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(marco, StatoProposta.IN_ATTESA_RISPOSTA)).isFalse();
        assertThat(convivenzaRepository.existsByGuestAndStato(marco, StatoConvivenza.ATTIVA)).isFalse();
        // TC_GR_1.1: Luca con richiesta attiva oggetto della proposta pendente PA-2027-0005.
        assertThat(richiestaAbitativaRepository.existsByGuestAndStato(luca, StatoRichiesta.ATTIVA)).isTrue();
        assertThat(propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(luca, StatoProposta.IN_ATTESA_RISPOSTA)).isTrue();
        // TC_GR_1.2: Andrea in convivenza attiva, richiesta abbinata.
        assertThat(convivenzaRepository.existsByGuestAndStato(andrea, StatoConvivenza.ATTIVA)).isTrue();
        assertThat(richiesta("RA-2027-0010").getStato()).isEqualTo(StatoRichiesta.ABBINATA);
        // Area dello scenario SC_GR_1.
        assertThat(areaGeograficaRepository.findByCittaAndZona("Milano", "Navigli")).isPresent();
    }

    @Test
    void suiteTcGa1RispettaLePrecondizioni() {
        caricatore.ripristinaSuite(SuiteTest.TC_GA_1);

        assertThat(alloggioRepository.findById("AL-2027-0001")).isEmpty();
        assertThat(alloggioRepository.findByHost(utente("U-HOST-01"))).isEmpty();
        assertThat(alloggioRepository.findByHost(utente("U-HOST-02"))).isPresent();
        assertThat(areaGeograficaRepository.findByCittaAndZona("Milano", "Navigli")).isPresent();
        assertThat(richiesta("RA-2027-0001").getStato()).isEqualTo(StatoRichiesta.ATTIVA);
    }

    @Test
    void suiteTcGm1RispettaLePrecondizioni() {
        caricatore.ripristinaSuite(SuiteTest.TC_GM_1);

        assertThat(richiestaAbitativaRepository.findByStato(StatoRichiesta.ATTIVA))
                .extracting(RichiestaAbitativa::getCodice)
                .containsExactlyInAnyOrder("RA-2027-0001", "RA-2027-0003", "RA-2027-0004", "RA-2027-0006");
        // SR2 (TC_GM_1.1): richiesta di Andrea abbinata.
        assertThat(richiesta("RA-2027-0010").getStato()).isEqualTo(StatoRichiesta.ABBINATA);
        // HI1 (TC_GM_1.2): nessun alloggio nella zona Isola.
        assertThat(conta("""
                select count(*) from alloggio a join area_geografica g on g.id_area = a.area_geografica_id
                 where g.zona = 'Isola'
                """)).isZero();
        // HI2 (TC_GM_1.3): alloggi compatibili con RA-2027-0006, ma Host tutti impegnati.
        assertThat(hostIdonei("RA-2027-0006")).isEmpty();
        assertThat(conta("""
                select count(*) from alloggio a join richiesta_abitativa r on r.area_geografica_id = a.area_geografica_id
                 where r.codice = 'RA-2027-0006'
                   and a.data_inizio_disponibilita <= r.data_inizio_permanenza
                   and a.data_fine_disponibilita >= r.data_fine_permanenza
                """)).isEqualTo(2);
        // HI4 (SC_GM_1): Emanuele Russo e Paolo Ferri idonei, Marta Verdi esclusa per CV-2027-0001.
        assertThat(hostIdonei("RA-2027-0001")).containsExactly("U-HOST-01", "U-HOST-05");
        assertThat(convivenzaRepository.existsByHostAndStato(utente("U-HOST-03"), StatoConvivenza.ATTIVA)).isTrue();
        assertThat(propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(utente("U-GUEST-01"),
                StatoProposta.IN_ATTESA_RISPOSTA)).isFalse();
    }

    @Test
    void setupHi3LasciaEmanueleRussoUnicoHostIdoneo() {
        caricatore.ripristinaSuite(SuiteTest.TC_GM_1);
        caricatore.eseguiSetup(ScriptSetup.HI3);

        assertThat(alloggioRepository.findById("AL-2027-0005")).get()
                .extracting(a -> a.getDataFineDisponibilita()).isEqualTo(LocalDate.of(2027, 5, 31));
        assertThat(hostIdonei("RA-2027-0001")).containsExactly("U-HOST-01");
    }

    @Test
    void setupIp2ImpegnaEmanueleRussoInUnAltraProposta() {
        caricatore.ripristinaSuite(SuiteTest.TC_GM_1);
        caricatore.eseguiSetup(ScriptSetup.IP2);

        PropostaAbbinamento pa9 = proposta("PA-2027-0009");
        assertThat(pa9.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
        assertThat(pa9.getHost().getIdUtente()).isEqualTo("U-HOST-01");
        assertThat(pa9.getRichiesta().getCodice()).isEqualTo("RA-2027-0006");
        assertThat(richiesta("RA-2027-0006").getAreaGeografica().getZona()).isEqualTo("Navigli");
        assertThat(propostaAbbinamentoRepository.existsByHostAndStato(utente("U-HOST-01"),
                StatoProposta.IN_ATTESA_RISPOSTA)).isTrue();
        assertThat(hostIdonei("RA-2027-0001")).containsExactly("U-HOST-05");
    }

    @Test
    void setupIp3RendeMarcoRossiDestinatarioDiUnaPropostaPendente() {
        caricatore.ripristinaSuite(SuiteTest.TC_GM_1);
        caricatore.eseguiSetup(ScriptSetup.IP3);

        PropostaAbbinamento pa10 = proposta("PA-2027-0010");
        assertThat(pa10.getHost().getIdUtente()).isEqualTo("U-HOST-05");
        assertThat(pa10.getRichiesta().getCodice()).isEqualTo("RA-2027-0001");
        assertThat(propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(utente("U-GUEST-01"),
                StatoProposta.IN_ATTESA_RISPOSTA)).isTrue();
        assertThat(propostaAbbinamentoRepository.existsByHostAndStato(utente("U-HOST-01"),
                StatoProposta.IN_ATTESA_RISPOSTA)).isFalse();
    }

    @Test
    void suiteTcGm2RispettaLePrecondizioni() {
        caricatore.ripristinaSuite(SuiteTest.TC_GM_2);

        PropostaAbbinamento pa5 = proposta("PA-2027-0005");
        assertThat(pa5.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
        assertThat(pa5.getEsitoHost()).isEqualTo(EsitoRisposta.ACCETTATA);
        assertThat(pa5.getEsitoGuest()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(pa5.getHost().getIdUtente()).isEqualTo("U-HOST-02");
        assertThat(pa5.getRichiesta().getCodice()).isEqualTo("RA-2027-0004");

        PropostaAbbinamento pa6 = proposta("PA-2027-0006");
        assertThat(pa6.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
        assertThat(pa6.getEsitoHost()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(pa6.getEsitoGuest()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(pa6.getRichiesta().getCodice()).isEqualTo("RA-2027-0001");

        PropostaAbbinamento pa2 = proposta("PA-2027-0002");
        assertThat(pa2.getStato()).isEqualTo(StatoProposta.RIFIUTATA);
        assertThat(pa2.getEsitoHost()).isEqualTo(EsitoRisposta.RIFIUTATA);
        assertThat(pa2.getEsitoGuest()).isEqualTo(EsitoRisposta.IN_ATTESA);

        assertThat(richiesta("RA-2027-0004").getStato()).isEqualTo(StatoRichiesta.ATTIVA);
        assertThat(richiesta("RA-2027-0001").getStato()).isEqualTo(StatoRichiesta.ATTIVA);
        assertThat(propostaAbbinamentoRepository.findByHostOrRichiestaGuest(utente("U-HOST-01"), utente("U-GUEST-01")))
                .extracting(PropostaAbbinamento::getCodice).containsExactly("PA-2027-0006");
        // Risposte chiuse mostrate nei dettagli (ordine D-01, D-02, D-03): Giulia Bianchi a Luca
        // (TC_GM_2.9, SC_GM_3), Emanuele Russo a Marco Rossi (TC_GM_2.7) e a Luigi (TC_GM_1.10),
        // Marco Rossi a Emanuele Russo (TC_GM_2.4).
        assertThat(risposteChiuse("U-HOST-02")).containsExactly(
                "Non fumatrice",
                "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00",
                "Disponibile a condividere gli spazi comuni");
        assertThat(risposteChiuse("U-HOST-01")).containsExactly(
                "Non fumatore",
                "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00",
                "Disponibile a condividere gli spazi comuni");
        assertThat(risposteChiuse("U-GUEST-01")).containsExactly(
                "Non fumatore",
                "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00",
                "Disponibile a condividere gli spazi comuni");
        // Risposte a testo libero inviate al Modulo AI reale (TC_GM_1.10): presenti e non vuote.
        assertThat(conta("""
                select count(*) from risposta
                 where convivente_id in ('U-GUEST-01', 'U-HOST-01', 'U-HOST-05') and domanda_id in ('D-04', 'D-05')
                   and length(trim(valore)) > 0
                """)).isEqualTo(6);
    }

    @Test
    void suiteTcGc1RispettaLePrecondizioni() {
        caricatore.ripristinaSuite(SuiteTest.TC_GC_1);

        assertThat(codici(convivenzaRepository.findByFiltri(null, null, null, null, null, null, null)))
                .containsExactlyInAnyOrder("CV-2027-0001", "CV-2027-0002", "CV-2026-0001");
        assertThat(codici(convivenzaRepository.findByFiltri(StatoConvivenza.ATTIVA, null, null, null, null, null, null)))
                .containsExactlyInAnyOrder("CV-2027-0001", "CV-2027-0002");
        assertThat(codici(convivenzaRepository.findByFiltri(StatoConvivenza.CONCLUSA, null, null, null, null, null, null)))
                .containsExactly("CV-2026-0001");
        // SC_GC_2 / RS2: convivenze concluse iniziate a febbraio 2027 -> elenco vuoto.
        assertThat(convivenzaRepository.findByFiltri(StatoConvivenza.CONCLUSA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 28), null, null, null, null)).isEmpty();
        // TC_GC_1.3 / PI2: intervallo di inizio senza filtro di stato.
        assertThat(codici(convivenzaRepository.findByFiltri(null,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 28), null, null, null, null)))
                .containsExactly("CV-2027-0001");
        assertThat(codici(convivenzaRepository.findByFiltri(StatoConvivenza.ATTIVA,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 28), null, null, null, null)))
                .containsExactly("CV-2027-0001");
        // Proposte da cui sono nate le convivenze (TCS §2.5).
        assertThat(jdbcTemplate.queryForList(
                "select codice || '<-' || proposta_id from convivenza order by codice", String.class))
                .containsExactly("CV-2026-0001<-PA-2026-0001", "CV-2027-0001<-PA-2027-0001", "CV-2027-0002<-PA-2027-0003");
        assertThat(richiesta("RA-2026-0001").getStato()).isEqualTo(StatoRichiesta.ABBINATA);
        // Filtro per Host Marta Verdi.
        assertThat(codici(convivenzaRepository.findByFiltri(null, null, null, null, null, "Marta Verdi", null)))
                .containsExactly("CV-2027-0001");
    }

    // -------------------------------------------------------------------------
    // Riproducibilità e ripristino delle condizioni iniziali
    // -------------------------------------------------------------------------

    @ParameterizedTest
    @EnumSource(SuiteTest.class)
    void ripristinoRiportaLaSuiteAllaCondizioneIniziale(SuiteTest suite) {
        caricatore.ripristinaSuite(suite);
        Map<String, String> iniziale = impronta();

        // Modifiche tipiche dei test case: risposta a una proposta, nuova richiesta, alloggio cancellato.
        jdbcTemplate.update("""
                update proposta_abbinamento set stato = 'ACCETTATA', esito_guest = 'ACCETTATA'
                 where codice = 'PA-2027-0005'
                """);
        jdbcTemplate.update("""
                insert into richiesta_abitativa (codice, data_inizio_permanenza, data_fine_permanenza, stato, guest_id, area_geografica_id)
                values ('RA-2027-0099', '2027-02-01', '2027-03-31', 'ATTIVA', 'U-GUEST-01', 'AG-MI-ISOLA')
                """);
        jdbcTemplate.update("delete from alloggio where codice = 'AL-2027-0005'");
        assertThat(impronta()).isNotEqualTo(iniziale);

        caricatore.ripristinaSuite(suite);
        assertThat(impronta()).isEqualTo(iniziale);
    }

    @Test
    void ripristinoNonDipendeDallaSuiteCaricataPrima() {
        caricatore.ripristinaSuite(SuiteTest.TC_GR_1);
        Map<String, String> grDaVuoto = impronta();

        caricatore.ripristinaSuite(SuiteTest.TC_GM_2);
        caricatore.eseguiSetup(ScriptSetup.IP2);
        caricatore.ripristinaSuite(SuiteTest.TC_GR_1);

        assertThat(impronta()).isEqualTo(grDaVuoto);
    }

    @Test
    void scriptNonValidoNonLasciaPopolamentiParziali() {
        caricatore.ripristinaSuite(SuiteTest.TC_GM_2);
        Map<String, String> iniziale = impronta();

        assertThatThrownBy(() -> caricatore.esegui(
                CaricatoreDataset.PERCORSO_TEST + "00_reset.sql",
                CaricatoreDataset.PERCORSO_TEST + "script_inesistente.sql"))
                .isInstanceOf(RuntimeException.class);

        assertThat(impronta()).isEqualTo(iniziale);
    }

    // -------------------------------------------------------------------------
    // Dataset dimostrativo e separazione dai dati di test
    // -------------------------------------------------------------------------

    @Test
    void datasetDimostrativoCompletoESeparatoDaiDatiDiTest() {
        caricatore.caricaDatasetDimostrativo();
        try {
            assertThat(conta("select count(*) from utente_registrato where ruolo = 'OPERATOR'")).isEqualTo(1);
            assertThat(conta("select count(*) from utente_registrato where ruolo = 'HOST'")).isEqualTo(5);
            assertThat(conta("select count(*) from utente_registrato where ruolo = 'GUEST'")).isEqualTo(5);
            assertThat(conta("select count(*) from risposta")).isEqualTo(50);
            assertThat(conta("""
                    select count(*) from risposta r join domanda d on d.id_domanda = r.domanda_id
                     where jsonb_array_length(d.opzioni) > 0 and not d.opzioni @> to_jsonb(r.valore)
                    """)).isZero();
            assertThat(conta("""
                    select count(*) from proposta_abbinamento p
                      join richiesta_abitativa r on r.codice = p.richiesta_id
                      left join alloggio a on a.host_id = p.host_id
                     where a.codice is null
                        or a.area_geografica_id <> r.area_geografica_id
                        or a.data_inizio_disponibilita > r.data_inizio_permanenza
                        or a.data_fine_disponibilita < r.data_fine_permanenza
                    """)).isZero();
            assertThat(conta("""
                    select count(*) from convivenza c join alloggio a on a.codice = c.alloggio_id
                     where c.data_inizio < a.data_inizio_disponibilita or c.data_fine_prevista > a.data_fine_disponibilita
                    """)).isZero();
            assertThat(utenteRegistratoRepository.findAll()).allSatisfy(u -> {
                assertThat(u.getIdUtente()).startsWith("U-DEMO-");
                assertThat(u.getEmail()).endsWith("@demo.ineed.example");
                assertThat(passwordEncoder.matches(CaricatoreDataset.PASSWORD_DEMO, u.getPassword())).isTrue();
            });

            // Situazioni pronte per i cinque casi d'uso.
            assertThat(richiestaAbitativaRepository.findByGuest(utente("U-DEMO-GUEST-05"))).isEmpty();
            assertThat(alloggioRepository.findByHost(utente("U-DEMO-HOST-05"))).isEmpty();
            assertThat(hostIdonei("RA-2027-0101")).containsExactly("U-DEMO-HOST-01", "U-DEMO-HOST-02");
            assertThat(hostIdonei("RA-2027-0104")).isEmpty();
            assertThat(proposta("PA-2027-0101").getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
            assertThat(codici(convivenzaRepository.findByFiltri(StatoConvivenza.ATTIVA, null, null, null, null, null, null)))
                    .containsExactly("CV-2027-0101");
            assertThat(codici(convivenzaRepository.findByFiltri(StatoConvivenza.CONCLUSA, null, null, null, null, null, null)))
                    .containsExactly("CV-2026-0101");
        } finally {
            // Rimozione esplicita: svuota() rifiuta i database con dati dimostrativi.
            caricatore.rimuoviDatasetDimostrativo();
        }
    }

    @Test
    void operazioniSulDatasetDiTestNonCancellanoIDatiDimostrativi() {
        caricatore.caricaDatasetDimostrativo();
        try {
            Map<String, String> conDemo = impronta();

            assertThatThrownBy(() -> caricatore.ripristinaSuite(SuiteTest.TC_GR_1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("U-DEMO");
            assertThatThrownBy(caricatore::svuota).isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> caricatore.eseguiSetup(ScriptSetup.HI3)).isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> caricatore.esegui(CaricatoreDataset.PERCORSO_TEST + "00_reset.sql"))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(impronta()).isEqualTo(conDemo);
            assertThat(conta("select count(*) from utente_registrato where id_utente like 'U-DEMO-%'")).isEqualTo(11);
        } finally {
            caricatore.rimuoviDatasetDimostrativo();
        }

        assertThat(conta("select count(*) from utente_registrato")).isZero();
        caricatore.ripristinaSuite(SuiteTest.TC_GR_1);
        assertThat(conta("select count(*) from utente_registrato")).isEqualTo(13);
    }

    @Test
    void datasetDiTestNonContieneDatiDimostrativi() {
        caricatore.ripristinaSuite(SuiteTest.TC_GM_2);

        assertThat(conta("""
                select count(*) from utente_registrato
                 where id_utente like 'U-DEMO-%' or email like '%@demo.ineed.example'
                """)).isZero();
    }

    // -------------------------------------------------------------------------
    // Supporto
    // -------------------------------------------------------------------------

    private long conta(String sql) {
        Long risultato = jdbcTemplate.queryForObject(sql, Long.class);
        return risultato == null ? 0L : risultato;
    }

    private List<String> risposteChiuse(String idUtente) {
        return jdbcTemplate.queryForList("""
                select valore from risposta where convivente_id = ? and domanda_id in ('D-01', 'D-02', 'D-03')
                 order by domanda_id
                """, String.class, idUtente);
    }

    private List<String> hostIdonei(String codiceRichiesta) {
        return jdbcTemplate.queryForList(HOST_IDONEI, String.class, codiceRichiesta);
    }

    /** Impronta MD5 del contenuto di ogni tabella, indipendente dall'ordine fisico delle righe. */
    private Map<String, String> impronta() {
        Map<String, String> impronta = new LinkedHashMap<>();
        for (String tabella : TABELLE) {
            impronta.put(tabella, jdbcTemplate.queryForObject(
                    "select coalesce(md5(string_agg(t::text, '|' order by t::text)), '-') from " + tabella + " t",
                    String.class));
        }
        return impronta;
    }

    private UtenteRegistrato utente(String idUtente) {
        return utenteRegistratoRepository.findById(idUtente).orElseThrow();
    }

    private RichiestaAbitativa richiesta(String codice) {
        return richiestaAbitativaRepository.findById(codice).orElseThrow();
    }

    private PropostaAbbinamento proposta(String codice) {
        return propostaAbbinamentoRepository.findById(codice).orElseThrow();
    }

    private static List<String> codici(List<Convivenza> convivenze) {
        return convivenze.stream().map(Convivenza::getCodice).toList();
    }
}
