package it.unisa.ineed.convivenza;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import it.unisa.ineed.autenticazione.AutenticazioneService;
import it.unisa.ineed.config.GestoreEccezioniApi;
import it.unisa.ineed.config.GestoreRisposteSicurezza;
import it.unisa.ineed.config.SecurityConfig;
import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

@WebMvcTest(ConsultazioneStatoConvivenzeControl.class)
@Import({SecurityConfig.class, GestoreEccezioniApi.class, GestoreRisposteSicurezza.class})
class ConsultazioneStatoConvivenzeControlTest {

    private static final String PERCORSO = "/api/v1/convivenze";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConvivenzaService convivenzaService;
    @MockitoBean
    private AutenticazioneService autenticazioneService;

    @BeforeEach
    void registraAccountDiTest() {
        when(autenticazioneService.getUtenteAutenticato("token-operator"))
                .thenReturn(utente(Ruolo.OPERATOR));
        when(autenticazioneService.getUtenteAutenticato("token-host"))
                .thenReturn(utente(Ruolo.HOST));
        when(autenticazioneService.getUtenteAutenticato("token-guest"))
                .thenReturn(utente(Ruolo.GUEST));
    }

    @Test
    void elencoEDettaglioRichiedonoAutenticazioneERuoloOperator() throws Exception {
        mockMvc.perform(get(PERCORSO)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(PERCORSO + "/CV-2027-0001")).andExpect(status().isUnauthorized());

        for (String token : List.of("token-host", "token-guest")) {
            mockMvc.perform(get(PERCORSO)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get(PERCORSO + "/CV-2027-0001")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(convivenzaService);
    }

    @Test
    void TC_GC_1_6_operatoreOttieneElencoAncheQuandoVuoto() throws Exception {
        when(convivenzaService.recuperaConvivenze()).thenReturn(List.of());

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        verify(convivenzaService).recuperaConvivenze();
    }

    @Test
    void operatorFiltraPerNominativiEPeriodoDiFine() throws Exception {
        when(convivenzaService.verificaCriteri(
                null, null, null, LocalDate.of(2027, 7, 1), LocalDate.of(2027, 8, 31),
                "Chiara Galli", "Davide Moretti")).thenReturn(true);
        when(convivenzaService.filtraConvivenze(
                null, null, null, LocalDate.of(2027, 7, 1), LocalDate.of(2027, 8, 31),
                "Chiara Galli", "Davide Moretti")).thenReturn(List.of());

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .queryParam("fineDa", "2027-07-01")
                        .queryParam("fineA", "2027-08-31")
                        .queryParam("nominativoHost", "Chiara Galli")
                        .queryParam("nominativoGuest", "Davide Moretti"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(convivenzaService).filtraConvivenze(
                null, null, null, LocalDate.of(2027, 7, 1), LocalDate.of(2027, 8, 31),
                "Chiara Galli", "Davide Moretti");
    }

    @Test
    void operatoreConsultaIlDettaglioCompleto() throws Exception {
        AreaGeografica area = new AreaGeografica();
        area.setCitta("Milano");
        area.setZona("Navigli");
        UtenteRegistrato host = utente(Ruolo.HOST);
        host.setNome("Marta");
        host.setCognome("Verdi");
        UtenteRegistrato guest = utente(Ruolo.GUEST);
        guest.setNome("Andrea");
        guest.setCognome("Neri");
        Alloggio alloggio = new Alloggio();
        alloggio.setCodice("AL-2027-0003");
        alloggio.setIndirizzo("Via Vigevano 8");
        alloggio.setTipologia("Stanza singola");
        alloggio.setAreaGeografica(area);
        Convivenza convivenza = new Convivenza();
        convivenza.setCodice("CV-2027-0001");
        convivenza.setHost(host);
        convivenza.setGuest(guest);
        convivenza.setAlloggio(alloggio);
        convivenza.setDataInizio(LocalDate.of(2027, 2, 1));
        convivenza.setDataFinePrevista(LocalDate.of(2027, 7, 31));
        convivenza.setStato(StatoConvivenza.ATTIVA);
        when(convivenzaService.recuperaDettaglio("CV-2027-0001")).thenReturn(convivenza);

        mockMvc.perform(get(PERCORSO + "/CV-2027-0001")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convivenza.codice").value("CV-2027-0001"))
                .andExpect(jsonPath("$.convivenza.nomeHost").value("Marta"))
                .andExpect(jsonPath("$.convivenza.cognomeGuest").value("Neri"))
                .andExpect(jsonPath("$.alloggio.indirizzo").value("Via Vigevano 8"))
                .andExpect(jsonPath("$.alloggio.citta").value("Milano"))
                .andExpect(jsonPath("$.alloggio.zona").value("Navigli"));
    }

    private static UtenteRegistrato utente(Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente("U-" + ruolo.name() + "-GC-TEST");
        utente.setRuolo(ruolo);
        return utente;
    }
}
