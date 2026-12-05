package it.unisa.ineed.proposte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;

import it.unisa.ineed.abitazione.AlloggioService;
import it.unisa.ineed.matching.MatchingService;
import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.EsitoRisposta;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoAlloggio;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.PropostaAbbinamentoRepository;
import it.unisa.ineed.persistence.repository.RispostaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;
import it.unisa.ineed.richieste.RichiestaAbitativaService;

@ExtendWith(MockitoExtension.class)
class PropostaAbbinamentoServiceTest {

    private static final String CODICE_RICHIESTA = "RA-2027-0001";
    private static final String ID_HOST = "U-HOST-01";
    private static final LocalDate INIZIO = LocalDate.of(2027, 2, 1);
    private static final LocalDate FINE = LocalDate.of(2027, 6, 30);

    @Mock
    private UtenteRegistratoRepository utenteRegistratoRepository;
    @Mock
    private RispostaRepository rispostaRepository;
    @Mock
    private PropostaAbbinamentoRepository propostaAbbinamentoRepository;
    @Mock
    private ConvivenzaRepository convivenzaRepository;
    @Mock
    private AlloggioService alloggioService;
    @Mock
    private MatchingService matchingService;
    @Mock
    private RichiestaAbitativaService richiestaAbitativaService;

    private PropostaAbbinamentoService service;
    private UtenteRegistrato host;
    private UtenteRegistrato guest;
    private UtenteRegistrato operator;
    private RichiestaAbitativa richiesta;
    private Alloggio alloggio;
    private AreaGeografica area;

    @BeforeEach
    void setUp() {
        service = new PropostaAbbinamentoService(
                utenteRegistratoRepository,
                rispostaRepository,
                propostaAbbinamentoRepository,
                convivenzaRepository,
                alloggioService,
                matchingService,
                richiestaAbitativaService,
                new ObjectMapper());
        area = area();
        host = utente(ID_HOST, Ruolo.HOST);
        guest = utente("U-GUEST-01", Ruolo.GUEST);
        operator = utente("U-OP-01", Ruolo.OPERATOR);
        richiesta = new RichiestaAbitativa(guest, area, INIZIO, FINE);
        richiesta.setCodice(CODICE_RICHIESTA);
        richiesta.setStato(StatoRichiesta.ATTIVA);
        alloggio = new Alloggio();
        alloggio.setHost(host);
        alloggio.setAreaGeografica(area);
        alloggio.setStato(StatoAlloggio.DISPONIBILE);
        alloggio.setDataInizioDisponibilita(INIZIO);
        alloggio.setDataFineDisponibilita(FINE);
        impostaAutenticazione(operator);
    }

    @AfterEach
    void pulisciSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void avviaPropostaRifiutaLAccessoSenzaAutenticazione() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> service.avviaProposta(CODICE_RICHIESTA, ID_HOST, operator))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void avviaPropostaRifiutaUnRuoloDiversoDaOperator() {
        impostaAutenticazione(utente("U-GUEST-AUTH", Ruolo.GUEST));

        assertThatThrownBy(() -> service.avviaProposta(CODICE_RICHIESTA, ID_HOST, operator))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void registraPropostaRifiutaLAccessoSenzaAutenticazione() {
        SecurityContextHolder.clearContext();
        PropostaAbbinamento proposta = new PropostaAbbinamento(host, richiesta, operator);

        assertThatThrownBy(() -> service.registraProposta(proposta))
                .isInstanceOf(AccessDeniedException.class);
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void registraPropostaRifiutaUnRuoloDiversoDaOperator() {
        impostaAutenticazione(utente("U-GUEST-AUTH", Ruolo.GUEST));
        PropostaAbbinamento proposta = new PropostaAbbinamento(host, richiesta, operator);

        assertThatThrownBy(() -> service.registraProposta(proposta))
                .isInstanceOf(AccessDeniedException.class);
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void verificaDisponibilitaPartiDelegaIControlliDiEntrambeLeParti() {
        when(matchingService.verificaAssenzaImpegni(host, INIZIO, FINE)).thenReturn(true);
        when(matchingService.verificaAssenzaImpegni(guest, INIZIO, FINE)).thenReturn(true);

        assertThat(service.verificaDisponibilitaParti(host, guest, INIZIO, FINE)).isTrue();
        verify(matchingService).verificaAssenzaImpegni(host, INIZIO, FINE);
        verify(matchingService).verificaAssenzaImpegni(guest, INIZIO, FINE);
        assertThat(service.verificaDisponibilitaParti(host, guest, FINE, INIZIO)).isFalse();
    }

    @Test
    void individuaHostRestituisceHostValidoEOttiene404SeAssente() {
        when(utenteRegistratoRepository.findById(ID_HOST)).thenReturn(Optional.of(host));
        when(utenteRegistratoRepository.findById("U-HOST-404")).thenReturn(Optional.empty());

        assertThat(service.individuaHost(ID_HOST)).isSameAs(host);
        assertThatThrownBy(() -> service.individuaHost("U-HOST-404"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void getDettagliGeneraliEsponeSoloLeRisposteAlleDomandeChiuse() {
        host.setNome("Emanuele");
        host.setCognome("Russo");
        host.setEmail("emanuele.russo@example.test");
        alloggio.setCodice("AL-2027-0001");
        alloggio.setIndirizzo("Via Ripa 25");
        alloggio.setTipologia("Stanza singola");
        List<Risposta> risposte = risposteHost();
        host.setRisposte(risposte);
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio);
        lenient().when(rispostaRepository.findByConvivente(host)).thenReturn(risposte);

        DettaglioHostDTO dettaglio = service.getDettagliGenerali(host);

        assertThat(dettaglio.idHost()).isEqualTo(ID_HOST);
        assertThat(dettaglio.alloggio().codice()).isEqualTo("AL-2027-0001");
        assertThat(dettaglio.preferenze())
                .extracting(PreferenzaHostDTO::idDomanda)
                .containsExactly("D-01", "D-02", "D-03");
    }

    @Test
    void getDettagliGeneraliIncludeNuoveDomandeChiuseSenzaWhitelistStatica() {
        host.setNome("Emanuele");
        host.setCognome("Russo");
        host.setEmail("emanuele.russo@example.test");
        alloggio.setCodice("AL-2027-0001");
        alloggio.setIndirizzo("Via Ripa 25");
        alloggio.setTipologia("Stanza singola");

        Domanda domandaChiusaExtra = new Domanda();
        domandaChiusaExtra.setIdDomanda("D-06");
        domandaChiusaExtra.setTesto("Accetta animali domestici");
        domandaChiusaExtra.setOpzioni("[\"Sì\", \"No\"]");
        Risposta rispostaChiusaExtra = new Risposta();
        rispostaChiusaExtra.setDomanda(domandaChiusaExtra);
        rispostaChiusaExtra.setConvivente(host);
        rispostaChiusaExtra.setValore("Sì");

        Domanda domandaApertaExtra = new Domanda();
        domandaApertaExtra.setIdDomanda("D-07");
        domandaApertaExtra.setTesto("Altre note");
        domandaApertaExtra.setOpzioni("[]");
        Risposta rispostaApertaExtra = new Risposta();
        rispostaApertaExtra.setDomanda(domandaApertaExtra);
        rispostaApertaExtra.setConvivente(host);
        rispostaApertaExtra.setValore("Nota libera");

        Domanda domandaSenzaId = new Domanda();
        domandaSenzaId.setTesto("Senza codice");
        domandaSenzaId.setOpzioni("[\"Sì\"]");
        Risposta rispostaSenzaId = new Risposta();
        rispostaSenzaId.setDomanda(domandaSenzaId);
        rispostaSenzaId.setConvivente(host);
        rispostaSenzaId.setValore("Sì");

        List<Risposta> risposte = new ArrayList<>(risposteHost());
        risposte.add(rispostaChiusaExtra);
        risposte.add(rispostaApertaExtra);
        risposte.add(rispostaSenzaId);
        host.setRisposte(risposte);
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio);
        when(rispostaRepository.findByConvivente(host)).thenReturn(risposte);

        DettaglioHostDTO dettaglio = service.getDettagliGenerali(host);

        assertThat(dettaglio.preferenze())
                .extracting(PreferenzaHostDTO::idDomanda)
                .containsExactly("D-01", "D-02", "D-03", "D-06");
    }

    @Test
    void recuperaDettaglioHostVerificaIdoneitaStrutturaleMaNonLaDisponibilitaSopravvenuta() {
        configuraHostERichiesta();
        when(matchingService.corrisponde(area, area)).thenReturn(true);
        when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(true);
        List<Risposta> risposte = risposteHost();
        host.setRisposte(risposte);
        lenient().when(rispostaRepository.findByConvivente(host)).thenReturn(risposte);

        DettaglioHostDTO dettaglio = service.recuperaDettaglioHostIdoneo(CODICE_RICHIESTA, ID_HOST);

        assertThat(dettaglio.idHost()).isEqualTo(ID_HOST);
        verify(matchingService, never()).verificaAssenzaImpegni(
                any(UtenteRegistrato.class), any(LocalDate.class), any(LocalDate.class));
    }

    @Test
    void avviaPropostaRifiutaUnHostConAreaNonCompatibile() {
        configuraHostERichiesta();
        when(matchingService.corrisponde(area, area)).thenReturn(false);

        assertThatThrownBy(() -> service.avviaProposta(CODICE_RICHIESTA, ID_HOST, operator))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("Host");
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void TC_GM_1_1_avviaPropostaRifiutaUnaRichiestaNonAttiva() {
        richiesta.setStato(StatoRichiesta.ANNULLATA);
        configuraRichiesta();

        assertThatThrownBy(() -> service.avviaProposta(CODICE_RICHIESTA, ID_HOST, operator))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void recuperaDettaglioRifiutaHostCheNonCopreIlPeriodoRichiesto() {
        configuraHostERichiesta();
        when(matchingService.corrisponde(area, area)).thenReturn(true);
        when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(false);

        assertThatThrownBy(() -> service.recuperaDettaglioHostIdoneo(CODICE_RICHIESTA, ID_HOST))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void TC_GM_1_9_registraPropostaConStatiInizialiEConservaRichiestaAttiva() {
        configuraAvvioValido();
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));

        PropostaAbbinamento proposta = service.avviaProposta(CODICE_RICHIESTA, ID_HOST, operator);

        assertThat(proposta.getCodice()).matches("PA-\\d{4}-\\d{4}");
        assertThat(proposta.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
        assertThat(proposta.getEsitoHost()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(proposta.getEsitoGuest()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(proposta.getHost()).isSameAs(host);
        assertThat(proposta.getRichiesta()).isSameAs(richiesta);
        assertThat(proposta.getOperator()).isSameAs(operator);
        assertThat(richiesta.getStato()).isEqualTo(StatoRichiesta.ATTIVA);
    }

    @Test
    void TC_GM_1_4_rifiutaLInvioSeLHostNonEPiuDisponibile() {
        configuraHostERichiesta();
        when(matchingService.corrisponde(area, area)).thenReturn(true);
        when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(true);

        when(matchingService.verificaAssenzaImpegni(host, INIZIO, FINE)).thenReturn(false);
        assertThatThrownBy(() -> service.avviaProposta(CODICE_RICHIESTA, ID_HOST, operator))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("Host");
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void TC_GM_1_5_rifiutaLInvioSeIlGuestHaGiaUnaPropostaPendente() {
        configuraHostERichiesta();
        when(matchingService.corrisponde(area, area)).thenReturn(true);
        when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(true);

        when(matchingService.verificaAssenzaImpegni(host, INIZIO, FINE)).thenReturn(true);
        when(matchingService.verificaAssenzaImpegni(guest, INIZIO, FINE)).thenReturn(false);
        assertThatThrownBy(() -> service.avviaProposta(CODICE_RICHIESTA, ID_HOST, operator))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT))
                .hasMessageContaining("Guest");
        verify(propostaAbbinamentoRepository, never()).saveAndFlush(any(PropostaAbbinamento.class));
    }

    @Test
    void TC_GM_1_7_registraPropostaRestituisceFalseSuErroreDiPersistenza() {
        PropostaAbbinamento proposta = new PropostaAbbinamento(host, richiesta, operator);
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        assertThat(service.registraProposta(proposta)).isFalse();
        verify(propostaAbbinamentoRepository).saveAndFlush(proposta);
    }

    @Test
    void registraPropostaInizializzaUnaPropostaPrivaDiCodiceEStati() {
        PropostaAbbinamento proposta = new PropostaAbbinamento(host, richiesta, operator);
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));

        assertThat(service.registraProposta(proposta)).isTrue();

        assertThat(proposta.getCodice()).matches("PA-\\d{4}-\\d{4}");
        assertThat(proposta.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
        assertThat(proposta.getEsitoHost()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(proposta.getEsitoGuest()).isEqualTo(EsitoRisposta.IN_ATTESA);
    }

    @Test
    void TC_GM_1_7_avviaPropostaConverteIlFallimentoDelSalvataggioInErroreTecnico() {
        configuraAvvioValido();
        when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        assertThatThrownBy(() -> service.avviaProposta(CODICE_RICHIESTA, ID_HOST, operator))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                        .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));
    }

    private void configuraAvvioValido() {
        configuraHostERichiesta();
        when(matchingService.corrisponde(area, area)).thenReturn(true);
        when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(true);
        when(matchingService.verificaAssenzaImpegni(host, INIZIO, FINE)).thenReturn(true);
        when(matchingService.verificaAssenzaImpegni(guest, INIZIO, FINE)).thenReturn(true);
    }

    private void configuraHostERichiesta() {
        configuraRichiesta();
        when(utenteRegistratoRepository.findById(ID_HOST)).thenReturn(Optional.of(host));
        lenient().when(utenteRegistratoRepository.findByIdForUpdate(ID_HOST)).thenReturn(Optional.of(host));
        lenient().when(utenteRegistratoRepository.findByIdForUpdate(guest.getIdUtente()))
                .thenReturn(Optional.of(guest));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio);
    }

    private void configuraRichiesta() {
        when(richiestaAbitativaService.recuperaRichiesta(CODICE_RICHIESTA)).thenReturn(richiesta);
    }

    private List<Risposta> risposteHost() {
        List<Risposta> risposte = new ArrayList<>();
        for (int indice = 1; indice <= 5; indice++) {
            Domanda domanda = new Domanda();
            domanda.setIdDomanda("D-0" + indice);
            domanda.setTesto("Domanda " + indice);
            domanda.setOpzioni(indice <= 3 ? "[\"Risposta\"]" : "[]");
            Risposta risposta = new Risposta();
            risposta.setDomanda(domanda);
            risposta.setConvivente(host);
            risposta.setValore("Valore " + indice);
            risposte.add(risposta);
        }
        return risposte;
    }

    private static AreaGeografica area() {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta("Milano");
        area.setZona("Navigli");
        return area;
    }

    private static UtenteRegistrato utente(String id, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(id);
        utente.setRuolo(ruolo);
        return utente;
    }

    private static void impostaAutenticazione(UtenteRegistrato utente) {
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        utente,
                        "token",
                        List.of(new SimpleGrantedAuthority("ROLE_" + utente.getRuolo().name()))));
        SecurityContextHolder.setContext(securityContext);
    }
}
