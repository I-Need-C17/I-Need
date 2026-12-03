package it.unisa.ineed.proposte;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;

import it.unisa.ineed.abitazione.AlloggioService;
import it.unisa.ineed.autenticazione.AutenticazioneService;
import it.unisa.ineed.config.GestoreEccezioniApi;
import it.unisa.ineed.config.GestoreRisposteSicurezza;
import it.unisa.ineed.config.SecurityConfig;
import it.unisa.ineed.matching.MatchingService;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.EsitoRisposta;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.PropostaAbbinamentoRepository;
import it.unisa.ineed.persistence.repository.RispostaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;
import it.unisa.ineed.richieste.RichiestaAbitativaService;

@WebMvcTest(RispostaPropostaAbbinamentoControl.class)
@Import({
    SecurityConfig.class,
    GestoreEccezioniApi.class,
    GestoreRisposteSicurezza.class,
    PropostaAbbinamentoService.class
})
class RispostaPropostaAbbinamentoControlTest {

    private static final String PERCORSO = "/api/v1/matching/proposte/ricevute";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AutenticazioneService autenticazioneService;
    @MockitoBean
    private UtenteRegistratoRepository utenteRegistratoRepository;
    @MockitoBean
    private RispostaRepository rispostaRepository;
    @MockitoBean
    private PropostaAbbinamentoRepository propostaAbbinamentoRepository;
    @MockitoBean
    private ConvivenzaRepository convivenzaRepository;
    @MockitoBean
    private AlloggioService alloggioService;
    @MockitoBean
    private MatchingService matchingService;
    @MockitoBean
    private RichiestaAbitativaService richiestaAbitativaService;
    @MockitoBean
    private PlatformTransactionManager transactionManager;

    private UtenteRegistrato host;
    private UtenteRegistrato guestEstraneo;
    private PropostaAbbinamento proposta;

    @BeforeEach
    void configuraIdentitaAutenticata() {
        host = utente("U-HOST-01", Ruolo.HOST);
        host.setNome("Giulia");
        host.setCognome("Bianchi");

        UtenteRegistrato guest = utente("U-GUEST-01", Ruolo.GUEST);
        UtenteRegistrato operator = utente("U-OP-01", Ruolo.OPERATOR);
        guestEstraneo = utente("U-GUEST-02", Ruolo.GUEST);
        when(autenticazioneService.getUtenteAutenticato("token-host")).thenReturn(host);
        when(autenticazioneService.getUtenteAutenticato("token-operator")).thenReturn(operator);
        when(autenticazioneService.getUtenteAutenticato("token-guest-estraneo")).thenReturn(guestEstraneo);

        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-CS");
        area.setCitta("Milano");
        area.setZona("Città Studi");
        RichiestaAbitativa richiesta = new RichiestaAbitativa(
                guest, area, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        richiesta.setCodice("RA-2027-0004");
        richiesta.setStato(StatoRichiesta.ATTIVA);
        proposta = new PropostaAbbinamento(host, richiesta, operator);
        proposta.setCodice("PA-2027-0005");
        proposta.setStato(StatoProposta.IN_ATTESA_RISPOSTA);
        proposta.setEsitoHost(EsitoRisposta.IN_ATTESA);
        proposta.setEsitoGuest(EsitoRisposta.IN_ATTESA);
    }

    @Test
    void richiedeAutenticazioneEruoloHostOGuest() throws Exception {
        mockMvc.perform(get(PERCORSO))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(propostaAbbinamentoRepository);
    }

    @Test
    void TC_GM_2_1_guestEstraneoNonConsultaNeRispondeAllaProposta() throws Exception {
        when(propostaAbbinamentoRepository.findByHostOrRichiestaGuest(guestEstraneo, guestEstraneo))
                .thenReturn(List.of());
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest-estraneo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/accetta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest-estraneo"))
                .andExpect(status().isForbidden());

        verify(propostaAbbinamentoRepository).findByHostOrRichiestaGuest(guestEstraneo, guestEstraneo);
        verify(propostaAbbinamentoRepository).findById("PA-2027-0005");
    }

    @Test
    void attraversaControlEServiceUsandoUtenteRicavatoDalJwt() throws Exception {
        when(propostaAbbinamentoRepository.findByHostOrRichiestaGuest(host, host))
                .thenReturn(List.of(proposta));

        mockMvc.perform(get(PERCORSO)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codice").value("PA-2027-0005"))
                .andExpect(jsonPath("$[0].idHost").value("U-HOST-01"))
                .andExpect(jsonPath("$[0].idGuest").value("U-GUEST-01"))
                .andExpect(jsonPath("$[0].stato").value("IN_ATTESA_RISPOSTA"));

        verify(propostaAbbinamentoRepository).findByHostOrRichiestaGuest(host, host);
    }

    private static UtenteRegistrato utente(String id, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(id);
        utente.setRuolo(ruolo);
        return utente;
    }
}
