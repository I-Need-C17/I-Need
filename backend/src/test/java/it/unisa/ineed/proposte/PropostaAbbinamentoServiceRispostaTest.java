package it.unisa.ineed.proposte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.EsitoRisposta;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Risposta;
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

@ExtendWith(MockitoExtension.class)
class PropostaAbbinamentoServiceRispostaTest {

    private static final String ID_PROPOSTA = "PA-2027-0005";
    private static final String ID_RICHIESTA = "RA-2027-0004";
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
    private UtenteRegistrato altroGuest;
    private AreaGeografica area;
    private Alloggio alloggio;
    private RichiestaAbitativa richiesta;
    private PropostaAbbinamento proposta;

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

        area = new AreaGeografica();
        area.setIdArea("AREA-MI-CS");
        area.setCitta("Milano");
        area.setZona("Città Studi");

        host = utente("U-HOST-01", Ruolo.HOST);
        host.setNome("Giulia");
        host.setCognome("Bianchi");
        guest = utente("U-GUEST-01", Ruolo.GUEST);
        guest.setNome("Luca");
        guest.setCognome("Rossi");
        operator = utente("U-OP-01", Ruolo.OPERATOR);
        altroGuest = utente("U-GUEST-02", Ruolo.GUEST);

        alloggio = new Alloggio();
        alloggio.setCodice("AL-2026-0001");
        alloggio.setHost(host);
        alloggio.setAreaGeografica(area);
        alloggio.setIndirizzo("Via Giovanni Pacini 14");
        alloggio.setTipologia("Stanza singola in appartamento condiviso");
        alloggio.setDataInizioDisponibilita(INIZIO);
        alloggio.setDataFineDisponibilita(FINE);
        alloggio.setStato(StatoAlloggio.DISPONIBILE);

        richiesta = new RichiestaAbitativa(guest, area, INIZIO, FINE);
        richiesta.setCodice(ID_RICHIESTA);
        richiesta.setStato(StatoRichiesta.ATTIVA);
        proposta = nuovaProposta(StatoProposta.IN_ATTESA_RISPOSTA, EsitoRisposta.IN_ATTESA,
                EsitoRisposta.IN_ATTESA);

        lenient().when(propostaAbbinamentoRepository.save(any(PropostaAbbinamento.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        lenient().when(propostaAbbinamentoRepository.saveAndFlush(any(PropostaAbbinamento.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        lenient().when(propostaAbbinamentoRepository.findById(ID_PROPOSTA))
                .thenReturn(Optional.of(proposta));
        lenient().when(convivenzaRepository.save(any()))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        lenient().when(convivenzaRepository.saveAndFlush(any()))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        lenient().when(convivenzaRepository.findByProposta(proposta)).thenReturn(Optional.empty());
        lenient().when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio);
        autentica(guest);
    }

    @AfterEach
    void pulisciSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void TC_GM_2_1_filtraLePropostePerIlGuestAutenticatoENegaLaRispostaDiUnEstraneo() {
        autentica(altroGuest);
        when(propostaAbbinamentoRepository.findByHostOrRichiestaGuest(altroGuest, altroGuest))
                .thenReturn(List.of());

        assertThat(service.recuperaProposteRicevute(altroGuest)).isEmpty();
        assertThat(service.verificaPuoRispondere(proposta, altroGuest)).isFalse();

        verify(propostaAbbinamentoRepository).findByHostOrRichiestaGuest(altroGuest, altroGuest);
    }

    @Test
    void recuperaProposteRicevuteFiltraPerHostAutenticato() {
        autentica(host);
        when(propostaAbbinamentoRepository.findByHostOrRichiestaGuest(host, host)).thenReturn(List.of(proposta));

        assertThat(service.recuperaProposteRicevute(host)).containsExactly(proposta);

        verify(propostaAbbinamentoRepository).findByHostOrRichiestaGuest(host, host);
    }

    @Test
    void individuaPropostaRestituisceLaPropostaDelConviventeAutenticato() {
        when(propostaAbbinamentoRepository.findById(ID_PROPOSTA)).thenReturn(Optional.of(proposta));

        assertThat(service.individuaProposta(guest, ID_PROPOSTA)).isSameAs(proposta);

        verify(propostaAbbinamentoRepository).findById(ID_PROPOSTA);
    }

    @Test
    void individuaPropostaRifiutaCodiciNonValidiSenzaInterrogareIlRepository() {
        for (String codice : new String[] {
                null, "", "   ", "PA-2027-ABC1", "PA20270001", "PA-27-0001"
        }) {
            assertThatThrownBy(() -> service.individuaProposta(guest, codice))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                            .isEqualTo(HttpStatus.BAD_REQUEST));
        }

        verifyNoInteractions(propostaAbbinamentoRepository);
    }

    @Test
    void individuaPropostaRestituisceNotFoundPerUnCodiceValidoInesistente() {
        String codiceInesistente = "PA-2027-9999";
        when(propostaAbbinamentoRepository.findById(codiceInesistente)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.individuaProposta(guest, codiceInesistente))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));

        verify(propostaAbbinamentoRepository).findById(codiceInesistente);
    }

    @Test
    void TC_GM_2_1_operatorNonPuoConsultareLeProposteRicevute() {
        autentica(operator);

        assertThatThrownBy(() -> service.recuperaProposteRicevute(operator))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void TC_GM_2_2_nonConsenteDiRispondereAUnaPropostaDefinitiva() {
        proposta.setStato(StatoProposta.RIFIUTATA);
        proposta.setEsitoGuest(EsitoRisposta.RIFIUTATA);

        assertThat(service.verificaPuoRispondere(proposta, guest)).isFalse();
    }

    @Test
    void TC_GM_2_4_hostAccettaPerPrimoEPropostaRestaInAttesa() {
        autentica(host);

        assertThat(service.accetta(proposta, host)).isTrue();

        assertThat(proposta.getEsitoHost()).isEqualTo(EsitoRisposta.ACCETTATA);
        assertThat(proposta.getEsitoGuest()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(proposta.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
        verify(richiestaAbitativaService, never()).segnaAbbinata(any(RichiestaAbitativa.class));
        verify(convivenzaRepository, never()).saveAndFlush(any());
    }

    @Test
    void TC_GM_2_7_guestAccettaPerPrimoEPropostaRestaInAttesa() {
        assertThat(service.accetta(proposta, guest)).isTrue();

        assertThat(proposta.getEsitoGuest()).isEqualTo(EsitoRisposta.ACCETTATA);
        assertThat(proposta.getEsitoHost()).isEqualTo(EsitoRisposta.IN_ATTESA);
        assertThat(proposta.getStato()).isEqualTo(StatoProposta.IN_ATTESA_RISPOSTA);
        verify(richiestaAbitativaService, never()).segnaAbbinata(any(RichiestaAbitativa.class));
        verify(convivenzaRepository, never()).saveAndFlush(any());
    }

    @Test
    void TC_GM_2_8_guestRifiutaEConservaLaRichiestaDisponibile() {
        service.rifiuta(proposta, guest);

        assertThat(proposta.getEsitoGuest()).isEqualTo(EsitoRisposta.RIFIUTATA);
        assertThat(proposta.getStato()).isEqualTo(StatoProposta.RIFIUTATA);
        assertThat(richiesta.getStato()).isEqualTo(StatoRichiesta.ATTIVA);
        verify(convivenzaRepository, never()).saveAndFlush(any());
        verify(propostaAbbinamentoRepository, never()).delete(proposta);
    }

    @Test
    void TC_GM_2_9_secondaAccettazioneAbbinataRichiestaECreaConvivenzaAttiva() {
        proposta.setEsitoHost(EsitoRisposta.ACCETTATA);

        assertThat(service.accetta(proposta, guest)).isTrue();

        assertThat(proposta.getEsitoGuest()).isEqualTo(EsitoRisposta.ACCETTATA);
        assertThat(proposta.getStato()).isEqualTo(StatoProposta.ACCETTATA);
        verify(richiestaAbitativaService).segnaAbbinata(richiesta);
        ArgumentCaptor<Convivenza> convivenza = ArgumentCaptor.forClass(Convivenza.class);
        verify(convivenzaRepository).saveAndFlush(convivenza.capture());
        assertThat(convivenza.getValue().getStato()).isEqualTo(StatoConvivenza.ATTIVA);
        assertThat(convivenza.getValue().getProposta()).isSameAs(proposta);
        assertThat(convivenza.getValue().getHost()).isSameAs(host);
        assertThat(convivenza.getValue().getGuest()).isSameAs(guest);
        assertThat(convivenza.getValue().getAlloggio()).isSameAs(alloggio);
        assertThat(convivenza.getValue().getDataInizio()).isEqualTo(INIZIO);
        assertThat(convivenza.getValue().getDataFinePrevista()).isEqualTo(FINE);
    }

    @Test
    void TC_GM_2_10_guestRifiutaAncheSeHostHaGiaAccettato() {
        proposta.setEsitoHost(EsitoRisposta.ACCETTATA);

        service.rifiuta(proposta, guest);

        assertThat(proposta.getEsitoGuest()).isEqualTo(EsitoRisposta.RIFIUTATA);
        assertThat(proposta.getStato()).isEqualTo(StatoProposta.RIFIUTATA);
        assertThat(richiesta.getStato()).isEqualTo(StatoRichiesta.ATTIVA);
        verify(richiestaAbitativaService, never()).segnaAbbinata(any(RichiestaAbitativa.class));
        verify(convivenzaRepository, never()).saveAndFlush(any());
    }

    @Test
    void dettaglioContieneAlloggioPeriodoEPreferenzeDellaControparte() {
        host.setEmail("giulia.bianchi@example.test");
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
        host.setRisposte(risposte);
        lenient().when(rispostaRepository.findByConvivente(host)).thenReturn(risposte);

        DettaglioPropostaDTO dettaglio = service.componiDettaglio(proposta);

        assertThat(dettaglio.alloggio().indirizzo()).isEqualTo("Via Giovanni Pacini 14");
        assertThat(dettaglio.dataInizio()).isEqualTo(INIZIO);
        assertThat(dettaglio.dataFine()).isEqualTo(FINE);
        assertThat(dettaglio.controparte().nome()).isEqualTo("Giulia");
        assertThat(dettaglio.controparte().ruolo()).isEqualTo("HOST");
        assertThat(dettaglio.preferenze()).hasSize(3);
    }

    private PropostaAbbinamento nuovaProposta(
            StatoProposta stato, EsitoRisposta esitoHost, EsitoRisposta esitoGuest) {
        PropostaAbbinamento nuova = new PropostaAbbinamento(host, richiesta, operator);
        nuova.setCodice(ID_PROPOSTA);
        nuova.setStato(stato);
        nuova.setEsitoHost(esitoHost);
        nuova.setEsitoGuest(esitoGuest);
        return nuova;
    }

    private static UtenteRegistrato utente(String id, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(id);
        utente.setRuolo(ruolo);
        return utente;
    }

    private static void autentica(UtenteRegistrato utente) {
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(new UsernamePasswordAuthenticationToken(
                utente,
                "token",
                List.of(new SimpleGrantedAuthority("ROLE_" + utente.getRuolo().name()))));
        SecurityContextHolder.setContext(securityContext);
    }
}
