package it.unisa.ineed.autenticazione;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import it.unisa.ineed.config.GestoreRisposteSicurezza;
import it.unisa.ineed.config.SecurityConfig;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

/**
 * Predisposizione dei controlli RNF_A_1 (Test Plan §6.3, fase 5; TCS §2.6): un
 * Control di prova dichiara i ruoli come faranno i Control dei cinque UC e
 * applica il controllo di titolarità di {@link ControlliAccesso}. Si verificano
 * 401 senza token o con token non valido, 403 per ruolo non autorizzato o
 * risorsa altrui e 200 per il ruolo previsto.
 */
@WebMvcTest(AutenticazioneControl.class)
@Import({SecurityConfig.class, ControlliAccessoTest.ControlDiProva.class})
class ControlliAccessoTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AutenticazioneService autenticazioneService;

    @BeforeEach
    void registraAccount() {
        Map<String, UtenteRegistrato> perToken = Map.of(
                "token-guest", AutenticazioneControlTest.utente("U-GUEST-01", "Marco", "Rossi", "g@x.example", Ruolo.GUEST),
                "token-host", AutenticazioneControlTest.utente("U-HOST-01", "Emanuele", "Russo", "h@x.example", Ruolo.HOST),
                "token-operator", AutenticazioneControlTest.utente("U-OP-01", "Luigi", "", "o@x.example", Ruolo.OPERATOR));
        perToken.forEach((token, utente) -> when(autenticazioneService.getUtenteAutenticato(token)).thenReturn(utente));
        when(autenticazioneService.verificaRuolo(any(), any())).thenAnswer(invocazione -> {
            UtenteRegistrato utente = invocazione.getArgument(0);
            return utente != null && utente.getRuolo() == invocazione.getArgument(1);
        });
    }

    @ParameterizedTest(name = "{0} con {1} -> {2}")
    @CsvSource({
        "guest,    token-guest,    200",
        "guest,    token-host,     403",
        "guest,    token-operator, 403",
        "host,     token-host,     200",
        "host,     token-guest,    403",
        "host,     token-operator, 403",
        "operator, token-operator, 200",
        "operator, token-guest,    403",
        "operator, token-host,     403",
        "comune,   token-guest,    200",
        "comune,   token-host,     200",
        "comune,   token-operator, 200"
    })
    void ogniRuoloAccedeSoloAlleProprieFunzionalita(String area, String token, int statoAtteso) throws Exception {
        mockMvc.perform(get("/api/v1/prova-accessi/" + area).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().is(statoAtteso));
    }

    @Test
    void accessoNonConsentitoRestituisceIlMessaggioComune() throws Exception {
        mockMvc.perform(get("/api/v1/prova-accessi/operator").header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.stato").value(403))
                .andExpect(jsonPath("$.messaggio").value(GestoreRisposteSicurezza.MESSAGGIO_ACCESSO_NEGATO));
    }

    @ParameterizedTest
    @CsvSource({"guest", "host", "operator", "comune"})
    void senzaTokenOConTokenNonValidoRisponde401(String area) throws Exception {
        mockMvc.perform(get("/api/v1/prova-accessi/" + area))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/prova-accessi/" + area).header(HttpHeaders.AUTHORIZATION, "Bearer scaduto"))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest(name = "risorsa di {0} richiesta con {1} -> {2}")
    @CsvSource({
        "U-GUEST-01, token-guest, 200",
        "U-GUEST-02, token-guest, 403",
        "U-GUEST-01, token-host,  403"
    })
    void laRisorsaEAccessibileSoloAlTitolare(String titolare, String token, int statoAtteso) throws Exception {
        mockMvc.perform(get("/api/v1/prova-accessi/risorse/" + titolare)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().is(statoAtteso));
    }

    @Test
    void controlliAccessoSuiService() {
        UtenteRegistrato guest = AutenticazioneControlTest.utente("U-GUEST-01", "M", "R", "g@x.example", Ruolo.GUEST);
        UtenteRegistrato altro = AutenticazioneControlTest.utente("U-GUEST-02", "L", "", "l@x.example", Ruolo.GUEST);
        AutenticazioneService service = mock(AutenticazioneService.class);
        when(service.verificaRuolo(guest, Ruolo.GUEST)).thenReturn(true);
        when(service.verificaRuolo(guest, Ruolo.HOST)).thenReturn(false);

        assertThatCode(() -> ControlliAccesso.richiediRuolo(service, guest, Ruolo.GUEST)).doesNotThrowAnyException();
        assertThatThrownBy(() -> ControlliAccesso.richiediRuolo(service, guest, Ruolo.HOST))
                .isInstanceOf(AccessDeniedException.class);
        assertThatCode(() -> ControlliAccesso.richiediTitolarita(guest, guest)).doesNotThrowAnyException();
        assertThatThrownBy(() -> ControlliAccesso.richiediTitolarita(guest, altro))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(ControlliAccesso.eTitolare(null, guest)).isFalse();
        assertThat(ControlliAccesso.eTitolare(guest, null)).isFalse();
    }

    /** Control di prova: stesse convenzioni previste per i Control dei cinque UC. */
    @RestController
    @RequestMapping("/api/v1/prova-accessi")
    public static class ControlDiProva {

        private final AutenticazioneService autenticazioneService;

        public ControlDiProva(AutenticazioneService autenticazioneService) {
            this.autenticazioneService = autenticazioneService;
        }

        @GetMapping("/guest")
        @PreAuthorize("hasRole('GUEST')")
        public String guest() {
            return "ok";
        }

        @GetMapping("/host")
        @PreAuthorize("hasRole('HOST')")
        public String host() {
            return "ok";
        }

        @GetMapping("/operator")
        @PreAuthorize("hasRole('OPERATOR')")
        public String operator() {
            return "ok";
        }

        @GetMapping("/comune")
        public String comune() {
            return "ok";
        }

        @GetMapping("/risorse/{idTitolare}")
        @PreAuthorize("hasRole('GUEST')")
        public String risorsa(@AuthenticationPrincipal UtenteRegistrato utente, @PathVariable String idTitolare) {
            ControlliAccesso.richiediRuolo(autenticazioneService, utente, Ruolo.GUEST);
            UtenteRegistrato titolare = new UtenteRegistrato();
            titolare.setIdUtente(idTitolare);
            ControlliAccesso.richiediTitolarita(utente, titolare);
            return "ok";
        }
    }
}
