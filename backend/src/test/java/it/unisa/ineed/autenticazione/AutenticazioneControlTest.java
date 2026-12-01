package it.unisa.ineed.autenticazione;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasKey;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import it.unisa.ineed.config.GestoreEccezioniApi;
import it.unisa.ineed.config.GestoreRisposteSicurezza;
import it.unisa.ineed.config.SecurityConfig;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

/**
 * Test del livello Control (Test Plan §6.3, fase 5) di AutenticazioneControl con
 * MockMvc: login, logout e utente corrente, richieste non autenticate e token
 * non validi. AutenticazioneService è sostituito da un mock.
 */
@WebMvcTest(AutenticazioneControl.class)
@Import(SecurityConfig.class)
class AutenticazioneControlTest {

    private static final String EMAIL = "marco.rossi@test.ineed.example";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AutenticazioneService autenticazioneService;

    @Test
    void loginConCredenzialiCorretteRestituisceTokenEUtente() throws Exception {
        when(autenticazioneService.login(EMAIL, "Test.Ineed2027")).thenReturn("token-marco");
        when(autenticazioneService.getUtenteAutenticato("token-marco")).thenReturn(marco());

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + EMAIL + "\",\"password\":\"Test.Ineed2027\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-marco"))
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.utente.idUtente").value("U-GUEST-01"))
                .andExpect(jsonPath("$.utente.nome").value("Marco"))
                .andExpect(jsonPath("$.utente.ruolo").value("GUEST"))
                .andExpect(jsonPath("$.utente", not(hasKey("password"))));
    }

    @Test
    void loginConCredenzialiErrateRisponde401ConMessaggio() throws Exception {
        when(autenticazioneService.login(EMAIL, "Sbagliata1"))
                .thenThrow(new BadCredentialsException(AutenticazioneService.CREDENZIALI_NON_VALIDE));

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + EMAIL + "\",\"password\":\"Sbagliata1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.stato").value(401))
                .andExpect(jsonPath("$.messaggio").value(AutenticazioneService.CREDENZIALI_NON_VALIDE))
                .andExpect(jsonPath("$.percorso").value("/api/v1/auth/login"));
    }

    @Test
    void loginSenzaPasswordRisponde400SenzaInvocareIlService() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + EMAIL + "\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messaggio").value("Inserire la password."));
        verify(autenticazioneService, never()).login(anyString(), anyString());
    }

    @Test
    void loginConCorpoNonValidoRisponde400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{non json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messaggio").value(GestoreEccezioniApi.MESSAGGIO_RICHIESTA_NON_VALIDA));
    }

    @Test
    void utenteCorrenteSenzaTokenRisponde401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/utente"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.stato").value(401))
                .andExpect(jsonPath("$.messaggio").value(GestoreRisposteSicurezza.MESSAGGIO_NON_AUTENTICATO));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bearer token-non-valido", "Basic bWFyY286cHc=", "Bearer ", "token-marco"})
    void utenteCorrenteConTokenNonValidoRisponde401(String authorization) throws Exception {
        mockMvc.perform(get("/api/v1/auth/utente").header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void utenteCorrenteConTokenValidoRestituisceIDatiPersistiti() throws Exception {
        when(autenticazioneService.getUtenteAutenticato("token-marco")).thenReturn(marco());

        mockMvc.perform(get("/api/v1/auth/utente").header(HttpHeaders.AUTHORIZATION, "Bearer token-marco"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUtente").value("U-GUEST-01"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.ruolo").value("GUEST"))
                .andExpect(jsonPath("$", not(hasKey("password"))));
    }

    @Test
    void logoutRevocaIlTokenERisponde204() throws Exception {
        when(autenticazioneService.getUtenteAutenticato("token-marco")).thenReturn(marco());

        mockMvc.perform(post("/api/v1/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer token-marco"))
                .andExpect(status().isNoContent());
        verify(autenticazioneService).logout("token-marco");
    }

    @Test
    void logoutSenzaTokenRisponde401SenzaInvocareIlService() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isUnauthorized());
        verify(autenticazioneService, never()).logout(anyString());
    }

    static UtenteRegistrato marco() {
        return utente("U-GUEST-01", "Marco", "Rossi", EMAIL, Ruolo.GUEST);
    }

    static UtenteRegistrato utente(String id, String nome, String cognome, String email, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(id);
        utente.setNome(nome);
        utente.setCognome(cognome);
        utente.setEmail(email);
        utente.setPassword("$2a$10$hash-non-esposto");
        utente.setRuolo(ruolo);
        return utente;
    }
}
