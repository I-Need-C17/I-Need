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
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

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
    void TC_GC_1_1_criteriNonValidiRestituiscono400ConIlMessaggioSpecifico() throws Exception {
        LocalDate inizioDa = LocalDate.of(2027, 2, 28);
        LocalDate inizioA = LocalDate.of(2027, 2, 1);
        when(convivenzaService.filtraConvivenze(null, inizioDa, inizioA, null, null, null, null))
                .thenThrow(new CriteriConvivenzaNonValidiException(
                        "Periodo di inizio non valido: la data «al» non può precedere la data «dal»."));

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .queryParam("inizioDa", "2027-02-28")
                        .queryParam("inizioA", "2027-02-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messaggio").value(
                        "Periodo di inizio non valido: la data «al» non può precedere la data «dal»."));

        verify(convivenzaService).filtraConvivenze(null, inizioDa, inizioA, null, null, null, null);
    }

    @Test
    void TC_GC_1_2_erroreTecnicoRestituisce500ConIlMessaggioComune() throws Exception {
        when(convivenzaService.recuperaConvivenze()).thenThrow(new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Si è verificato un errore tecnico: impossibile completare l'operazione. Riprova più tardi."));

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.messaggio").value(
                        "Si è verificato un errore tecnico: impossibile completare l'operazione. Riprova più tardi."));

        verify(convivenzaService).recuperaConvivenze();
    }

    @Test
    void TC_GC_1_5_operatoreOttieneElencoAncheQuandoVuoto() throws Exception {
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
    void TC_GC_1_6_operatoreConsultaIlDettaglioCompleto() throws Exception {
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

    @Test
    void TC_GC_1_3_filtroPerPeriodoDiInizioDelegaIlFiltroAlService() throws Exception {
        LocalDate dal = LocalDate.of(2027, 2, 1);
        LocalDate al = LocalDate.of(2027, 2, 28);
        when(convivenzaService.filtraConvivenze(null, dal, al, null, null, null, null))
                .thenReturn(List.of(convivenzaCV0001()));

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .queryParam("inizioDa", "2027-02-01")
                        .queryParam("inizioA", "2027-02-28"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codice").value("CV-2027-0001"))
                .andExpect(jsonPath("$[0].dataInizio").value("2027-02-01"));

        verify(convivenzaService).filtraConvivenze(null, dal, al, null, null, null, null);
    }

    @Test
    void TC_GC_1_4_filtroPerNominativoHostDelegaIlNominativoAlService() throws Exception {
        when(convivenzaService.filtraConvivenze(null, null, null, null, null, "Marta Verdi", null))
                .thenReturn(List.of(convivenzaCV0001()));

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .queryParam("nominativoHost", "Marta Verdi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codice").value("CV-2027-0001"))
                .andExpect(jsonPath("$[0].nomeHost").value("Marta"))
                .andExpect(jsonPath("$[0].cognomeHost").value("Verdi"));

        verify(convivenzaService).filtraConvivenze(null, null, null, null, null, "Marta Verdi", null);
    }

    @Test
    void TC_GC_1_7_filtroPerStatoAttivaRestituisceSoloLeConvivenzeAttive() throws Exception {
        when(convivenzaService.filtraConvivenze(StatoConvivenza.ATTIVA, null, null, null, null, null, null))
                .thenReturn(List.of(convivenzaCV0001(), convivenza("CV-2027-0002", "Chiara", "Galli", "Davide",
                        "Moretti", LocalDate.of(2027, 3, 1), LocalDate.of(2027, 8, 31), StatoConvivenza.ATTIVA)));

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .queryParam("stato", "ATTIVA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].stato").value("ATTIVA"))
                .andExpect(jsonPath("$[1].codice").value("CV-2027-0002"))
                .andExpect(jsonPath("$[1].stato").value("ATTIVA"));

        verify(convivenzaService).filtraConvivenze(StatoConvivenza.ATTIVA, null, null, null, null, null, null);
    }

    @Test
    void TC_GC_1_8_filtroPerStatoConclusaEDettaglioDelloStorico() throws Exception {
        Convivenza conclusa = convivenza("CV-2026-0001", "Giulia", "Bianchi", "Sara", null,
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 8, 31), StatoConvivenza.CONCLUSA);
        when(convivenzaService.filtraConvivenze(StatoConvivenza.CONCLUSA, null, null, null, null, null, null))
                .thenReturn(List.of(conclusa));
        when(convivenzaService.recuperaDettaglio("CV-2026-0001")).thenReturn(conclusa);

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .queryParam("stato", "CONCLUSA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codice").value("CV-2026-0001"))
                .andExpect(jsonPath("$[0].stato").value("CONCLUSA"));
        mockMvc.perform(get(PERCORSO + "/CV-2026-0001")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convivenza.codice").value("CV-2026-0001"))
                .andExpect(jsonPath("$.convivenza.stato").value("CONCLUSA"));
    }

    private static Convivenza convivenzaCV0001() {
        return convivenza("CV-2027-0001", "Marta", "Verdi", "Andrea", "Neri",
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 7, 31), StatoConvivenza.ATTIVA);
    }

    private static Convivenza convivenza(String codice, String nomeHost, String cognomeHost, String nomeGuest,
            String cognomeGuest, LocalDate inizio, LocalDate fine, StatoConvivenza stato) {
        UtenteRegistrato host = utente(Ruolo.HOST);
        host.setNome(nomeHost);
        host.setCognome(cognomeHost);
        UtenteRegistrato guest = utente(Ruolo.GUEST);
        guest.setNome(nomeGuest);
        guest.setCognome(cognomeGuest);
        AreaGeografica area = new AreaGeografica();
        area.setCitta("Milano");
        area.setZona("Città Studi");
        Alloggio alloggio = new Alloggio();
        alloggio.setCodice("AL-TEST-" + codice);
        alloggio.setIndirizzo("Via di prova 1");
        alloggio.setTipologia("Stanza singola");
        alloggio.setAreaGeografica(area);
        Convivenza convivenza = new Convivenza();
        convivenza.setCodice(codice);
        convivenza.setHost(host);
        convivenza.setGuest(guest);
        convivenza.setAlloggio(alloggio);
        convivenza.setDataInizio(inizio);
        convivenza.setDataFinePrevista(fine);
        convivenza.setStato(stato);
        return convivenza;
    }

    private static UtenteRegistrato utente(Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente("U-" + ruolo.name() + "-GC-TEST");
        utente.setRuolo(ruolo);
        return utente;
    }
}
