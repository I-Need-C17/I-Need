package it.unisa.ineed.proposte;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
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
import org.springframework.dao.DataAccessResourceFailureException;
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
import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.EsitoRisposta;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoAlloggio;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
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
    private UtenteRegistrato guest;
    private UtenteRegistrato guestEstraneo;
    private PropostaAbbinamento proposta;

    @BeforeEach
    void configuraIdentitaAutenticata() {
        host = utente("U-HOST-01", Ruolo.HOST);
        host.setNome("Giulia");
        host.setCognome("Bianchi");

        guest = utente("U-GUEST-01", Ruolo.GUEST);
        guest.setNome("Luca");
        guest.setCognome("Rossi");
        UtenteRegistrato operator = utente("U-OP-01", Ruolo.OPERATOR);
        guestEstraneo = utente("U-GUEST-02", Ruolo.GUEST);
        when(autenticazioneService.getUtenteAutenticato("token-host")).thenReturn(host);
        when(autenticazioneService.getUtenteAutenticato("token-guest")).thenReturn(guest);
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

    @Test
    void TC_GM_2_2_propostaDefinitivaRestituisceConflittoSenzaPersistere() throws Exception {
        proposta.setStato(StatoProposta.RIFIUTATA);
        proposta.setEsitoHost(EsitoRisposta.RIFIUTATA);
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/accetta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isConflict());

        verify(propostaAbbinamentoRepository).findById("PA-2027-0005");
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void TC_GM_2_2_rispostaGiaEspressaRestituisceConflittoSenzaPersistere() throws Exception {
        proposta.setEsitoHost(EsitoRisposta.ACCETTATA);
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/accetta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isConflict());

        verify(propostaAbbinamentoRepository).findById("PA-2027-0005");
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void TC_GM_2_10_rifiutoRiuscitoRestituisceEsitoEDelegaAlServiceConIdentitaDelJwt() throws Exception {
        proposta.setEsitoHost(EsitoRisposta.ACCETTATA);
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio(host));

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/rifiuta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType("application/json")
                        .content("{\"idUtente\":\"U-HOST-01\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convivenzaAttivata").value(false))
                .andExpect(jsonPath("$.dettaglio.proposta.stato").value("RIFIUTATA"))
                .andExpect(jsonPath("$.dettaglio.proposta.esitoHost").value("ACCETTATA"))
                .andExpect(jsonPath("$.dettaglio.proposta.esitoGuest").value("RIFIUTATA"))
                .andExpect(jsonPath("$.dettaglio.puoRispondere").value(false))
                .andExpect(jsonPath("$.riepilogoConvivenza").doesNotExist());

        verify(autenticazioneService).getUtenteAutenticato("token-guest");
        verify(propostaAbbinamentoRepository).saveAndFlush(proposta);
    }

    @Test
    void TC_GM_2_1_rifiutoDiUtenteEstraneoRestituisceForbiddenSenzaPersistere() throws Exception {
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/rifiuta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest-estraneo"))
                .andExpect(status().isForbidden());

        verify(propostaAbbinamentoRepository).findById("PA-2027-0005");
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void TC_GM_2_2_rifiutoDiPropostaDefinitivaRestituisceConflictSenzaPersistere() throws Exception {
        proposta.setStato(StatoProposta.ACCETTATA);
        proposta.setEsitoHost(EsitoRisposta.ACCETTATA);
        proposta.setEsitoGuest(EsitoRisposta.ACCETTATA);
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/rifiuta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isConflict());

        verify(propostaAbbinamentoRepository).findById("PA-2027-0005");
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void TC_GM_2_4_accettazioneRiuscitaRestituisceEsitoRispostaDTO() throws Exception {
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio(host));

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/accetta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convivenzaAttivata").value(false))
                .andExpect(jsonPath("$.dettaglio.proposta.stato").value("IN_ATTESA_RISPOSTA"))
                .andExpect(jsonPath("$.dettaglio.proposta.esitoHost").value("ACCETTATA"))
                .andExpect(jsonPath("$.dettaglio.puoRispondere").value(false));

        verify(autenticazioneService).getUtenteAutenticato("token-host");
        verify(propostaAbbinamentoRepository).saveAndFlush(proposta);
    }

    @Test
    void TC_GM_2_7_guestAccettaPerPrimoSenzaAttivareLaConvivenza() throws Exception {
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio(host));

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/accetta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convivenzaAttivata").value(false))
                .andExpect(jsonPath("$.dettaglio.proposta.stato").value("IN_ATTESA_RISPOSTA"))
                .andExpect(jsonPath("$.dettaglio.proposta.esitoHost").value("IN_ATTESA"))
                .andExpect(jsonPath("$.dettaglio.proposta.esitoGuest").value("ACCETTATA"))
                .andExpect(jsonPath("$.riepilogoConvivenza").doesNotExist());

        verify(propostaAbbinamentoRepository).saveAndFlush(proposta);
        verify(convivenzaRepository, never()).saveAndFlush(any(Convivenza.class));
    }

    @Test
    void TC_GM_2_8_guestRifiutaPerPrimoEChiudeLaProposta() throws Exception {
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio(host));

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/rifiuta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convivenzaAttivata").value(false))
                .andExpect(jsonPath("$.dettaglio.proposta.stato").value("RIFIUTATA"))
                .andExpect(jsonPath("$.dettaglio.proposta.esitoHost").value("IN_ATTESA"))
                .andExpect(jsonPath("$.dettaglio.proposta.esitoGuest").value("RIFIUTATA"))
                .andExpect(jsonPath("$.dettaglio.puoRispondere").value(false));

        verify(propostaAbbinamentoRepository).saveAndFlush(proposta);
        verify(convivenzaRepository, never()).saveAndFlush(any(Convivenza.class));
    }

    @Test
    void TC_GM_2_3_erroreTecnicoNellaRegistrazioneDellaRispostaRestituisce500() throws Exception {
        proposta.setEsitoHost(EsitoRisposta.ACCETTATA);
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio(host));

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/accetta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.messaggio", containsString("Riprova")));

        verify(convivenzaRepository, never()).saveAndFlush(any(Convivenza.class));
        verify(richiestaAbitativaService, never()).segnaAbbinata(any(RichiestaAbitativa.class));
    }

    @Test
    void TC_GM_2_9_secondaAccettazioneAttivaConvivenzaERestituisceRiepilogo() throws Exception {
        proposta.setEsitoHost(EsitoRisposta.ACCETTATA);
        when(propostaAbbinamentoRepository.findById("PA-2027-0005"))
                .thenReturn(Optional.of(proposta));
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio(host));

        Convivenza convivenza = new Convivenza(proposta, StatoConvivenza.ATTIVA);
        convivenza.setCodice("CV-2027-0001");
        convivenza.setDataInizio(LocalDate.of(2027, 2, 1));
        convivenza.setDataFinePrevista(LocalDate.of(2027, 6, 30));
        convivenza.setHost(host);
        convivenza.setGuest(guest);
        convivenza.setAlloggio(alloggio(host));
        when(convivenzaRepository.findByProposta(proposta))
                .thenReturn(Optional.empty(), Optional.of(convivenza));
        when(convivenzaRepository.saveAndFlush(any(Convivenza.class)))
                .thenReturn(convivenza);

        mockMvc.perform(post("/api/v1/matching/proposte/PA-2027-0005/accetta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convivenzaAttivata").value(true))
                .andExpect(jsonPath("$.riepilogoConvivenza").isNotEmpty())
                .andExpect(jsonPath("$.riepilogoConvivenza.codice").value("CV-2027-0001"))
                .andExpect(jsonPath("$.riepilogoConvivenza.stato").value("ATTIVA"))
                .andExpect(jsonPath("$.dettaglio.proposta.stato").value("ACCETTATA"));

        verify(convivenzaRepository).saveAndFlush(any(Convivenza.class));
        verify(richiestaAbitativaService).segnaAbbinata(proposta.getRichiesta());
    }

    private static Alloggio alloggio(UtenteRegistrato host) {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-CS");
        area.setCitta("Milano");
        area.setZona("Città Studi");

        Alloggio alloggio = new Alloggio();
        alloggio.setCodice("AL-2026-0001");
        alloggio.setHost(host);
        alloggio.setAreaGeografica(area);
        alloggio.setIndirizzo("Via Giovanni Pacini 14");
        alloggio.setTipologia("Stanza singola in appartamento condiviso");
        alloggio.setDataInizioDisponibilita(LocalDate.of(2027, 1, 1));
        alloggio.setDataFineDisponibilita(LocalDate.of(2027, 7, 31));
        alloggio.setStato(StatoAlloggio.DISPONIBILE);
        return alloggio;
    }

    private static UtenteRegistrato utente(String id, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(id);
        utente.setRuolo(ruolo);
        return utente;
    }
}
