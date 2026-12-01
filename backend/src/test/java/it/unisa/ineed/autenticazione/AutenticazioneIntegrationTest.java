package it.unisa.ineed.autenticazione;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import it.unisa.ineed.dataset.CaricatoreDataset;

/**
 * Integrazione di Autenticazione con PostgreSQL e gli account del dataset di
 * test (TCS §2.5, issue #40): login di Guest, Host e Operator, identificazione
 * dai dati persistiti, logout e precondizione «utente autenticato con il ruolo
 * richiesto» delle suite TCS (§2.4). Abilitato con INEED_DB_TESTS=true.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "INEED_DB_TESTS", matches = "true")
class AutenticazioneIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private CaricatoreDataset caricatore;

    @BeforeEach
    void caricaAccountDiTest() {
        caricatore = new CaricatoreDataset(dataSource);
        caricatore.ripristinaSuite(CaricatoreDataset.SuiteTest.TC_GR_1);
    }

    @AfterEach
    void svuota() {
        caricatore.svuota();
    }

    @ParameterizedTest(name = "{0} accede come {2}")
    @CsvSource({
        "marco.rossi@test.ineed.example,    U-GUEST-01, GUEST",
        "luca@test.ineed.example,           U-GUEST-02, GUEST",
        "emanuele.russo@test.ineed.example, U-HOST-01,  HOST",
        "giulia.bianchi@test.ineed.example, U-HOST-02,  HOST",
        "luigi@test.ineed.example,          U-OP-01,    OPERATOR",
        "jean.claude@test.ineed.example,    U-OP-02,    OPERATOR"
    })
    void gliAccountDiTestAccedonoConIlProprioRuolo(String email, String idUtente, String ruolo) throws Exception {
        String token = accedi(email, CaricatoreDataset.PASSWORD_TEST);

        mockMvc.perform(get("/api/v1/auth/utente").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUtente").value(idUtente))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.ruolo").value(ruolo));
    }

    @Test
    void credenzialiErrateOAccountInesistenteSonoRifiutati() throws Exception {
        login("marco.rossi@test.ineed.example", "PasswordErrata1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.messaggio").value(AutenticazioneService.CREDENZIALI_NON_VALIDE));
        login("nessuno@test.ineed.example", CaricatoreDataset.PASSWORD_TEST)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.messaggio").value(AutenticazioneService.CREDENZIALI_NON_VALIDE));
    }

    @Test
    void dopoIlLogoutIlTokenNonEPiuAccettato() throws Exception {
        String token = accedi("luigi@test.ineed.example", CaricatoreDataset.PASSWORD_TEST);

        mockMvc.perform(post("/api/v1/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/auth/utente").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ilRuoloEDeterminatoDaiDatiPersistitiAdOgniRichiesta() throws Exception {
        String token = accedi("marco.rossi@test.ineed.example", CaricatoreDataset.PASSWORD_TEST);

        jdbcTemplate.update("update utente_registrato set ruolo = 'HOST' where id_utente = 'U-GUEST-01'");
        mockMvc.perform(get("/api/v1/auth/utente").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ruolo").value("HOST"));

        jdbcTemplate.update("delete from risposta where convivente_id = 'U-GUEST-01'");
        jdbcTemplate.update("delete from utente_registrato where id_utente = 'U-GUEST-01'");
        mockMvc.perform(get("/api/v1/auth/utente").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    private String accedi(String email, String password) throws Exception {
        String corpo = login(email, password)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(corpo, "$.token");
        assertThat(token).isNotBlank();
        return token;
    }

    private org.springframework.test.web.servlet.ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }
}
