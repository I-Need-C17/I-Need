package it.unisa.ineed.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.ineed.abitazione.AlloggioService;
import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.QuestionarioPreferenze;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoAlloggio;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.DomandaRepository;
import it.unisa.ineed.persistence.repository.PropostaAbbinamentoRepository;
import it.unisa.ineed.persistence.repository.QuestionarioPreferenzeRepository;
import it.unisa.ineed.persistence.repository.RispostaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    private static final LocalDate INIZIO = LocalDate.of(2027, 2, 1);
    private static final LocalDate FINE = LocalDate.of(2027, 6, 30);

    @Mock
    private UtenteRegistratoRepository utenteRegistratoRepository;
    @Mock
    private QuestionarioPreferenzeRepository questionarioPreferenzeRepository;
    @Mock
    private DomandaRepository domandaRepository;
    @Mock
    private RispostaRepository rispostaRepository;
    @Mock
    private PropostaAbbinamentoRepository propostaAbbinamentoRepository;
    @Mock
    private ConvivenzaRepository convivenzaRepository;
    @Mock
    private AlloggioService alloggioService;
    @Mock
    private ModuloAIClient moduloAIClient;

    private MatchingService service;

    @BeforeEach
    void setUp() {
        service = new MatchingService(
                utenteRegistratoRepository,
                questionarioPreferenzeRepository,
                domandaRepository,
                rispostaRepository,
                propostaAbbinamentoRepository,
                convivenzaRepository,
                alloggioService,
                moduloAIClient);
        impostaAutenticazione(utente("U-OP-01", Ruolo.OPERATOR));
    }

    @AfterEach
    void pulisciSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void avviaRicercaHostRifiutaLAccessoSenzaAutenticazione() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(
                () -> service.avviaRicercaHost(richiesta(area("AREA-MI-NAV", "Milano", "Navigli"))))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void avviaRicercaHostRifiutaRuoliDiversiDaOperator() {
        UtenteRegistrato guest = utente("U-GUEST-AUTH", Ruolo.GUEST);
        impostaAutenticazione(guest);

        assertThatThrownBy(
                () -> service.avviaRicercaHost(richiesta(area("AREA-MI-NAV", "Milano", "Navigli"))))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void TC_GM_1_3_escludeHostConPropostaPendenteSenzaInvocareIlModuloAI() {
        AreaGeografica area = area("AREA-MI-NAV", "Milano", "Navigli");
        RichiestaAbitativa richiesta = richiesta(area);
        UtenteRegistrato hostImpegnato = utente("U-HOST-01", Ruolo.HOST);
        Alloggio alloggio = alloggio(hostImpegnato, area);
        when(utenteRegistratoRepository.findByRuolo(Ruolo.HOST)).thenReturn(List.of(hostImpegnato));
        when(alloggioService.recuperaAlloggio(hostImpegnato)).thenReturn(alloggio);
        lenient().when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(true);
        lenient().when(propostaAbbinamentoRepository.existsByHostAndStato(
                hostImpegnato, StatoProposta.IN_ATTESA_RISPOSTA))
                .thenReturn(true);

        assertThat(service.avviaRicercaHost(richiesta)).isEmpty();
        verify(moduloAIClient, never()).calcolaCompatibilita(
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void TC_GM_1_2_escludeHostConPeriodoNonCompatibileSenzaInvocareIlModuloAI() {
        AreaGeografica area = area("AREA-MI-NAV", "Milano", "Navigli");
        RichiestaAbitativa richiesta = richiesta(area);
        UtenteRegistrato host = utente("U-HOST-01", Ruolo.HOST);
        Alloggio alloggio = alloggio(host, area);
        when(utenteRegistratoRepository.findByRuolo(Ruolo.HOST)).thenReturn(List.of(host));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio);
        lenient().when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(false);

        assertThat(service.avviaRicercaHost(richiesta)).isEmpty();
        verify(moduloAIClient, never()).calcolaCompatibilita(
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void TC_GM_1_2_escludeHostInAreaDiversaSenzaInvocareIlModuloAI() {
        AreaGeografica areaRichiesta = area("AREA-MI-NAV", "Milano", "Navigli");
        AreaGeografica altraArea = area("AREA-MI-ISO", "Milano", "Isola");
        RichiestaAbitativa richiesta = richiesta(areaRichiesta);
        UtenteRegistrato host = utente("U-HOST-01", Ruolo.HOST);
        Alloggio alloggio = alloggio(host, altraArea);
        when(utenteRegistratoRepository.findByRuolo(Ruolo.HOST)).thenReturn(List.of(host));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio);
        lenient().when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(true);

        assertThat(service.avviaRicercaHost(richiesta)).isEmpty();
        verify(moduloAIClient, never()).calcolaCompatibilita(
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void TC_GM_1_1_avviaRicercaHostRifiutaUnaRichiestaNonAttiva() {
        RichiestaAbitativa richiesta = richiesta(area("AREA-MI-NAV", "Milano", "Navigli"));
        richiesta.setStato(StatoRichiesta.ABBINATA);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.avviaRicercaHost(richiesta))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(eccezione -> assertThat(((ResponseStatusException) eccezione).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
        verify(moduloAIClient, never()).calcolaCompatibilita(
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void verificaAssenzaImpegniGestisceHostGuestEPeriodoInvertito() {
        UtenteRegistrato host = utente("U-HOST-01", Ruolo.HOST);
        UtenteRegistrato guest = utente("U-GUEST-01", Ruolo.GUEST);
        when(propostaAbbinamentoRepository.existsByHostAndStato(host, StatoProposta.IN_ATTESA_RISPOSTA))
                .thenReturn(false);
        when(convivenzaRepository.existsByHostAndStato(host, StatoConvivenza.ATTIVA)).thenReturn(false);
        when(propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(guest, StatoProposta.IN_ATTESA_RISPOSTA))
                .thenReturn(true);

        assertThat(service.verificaAssenzaImpegni(host, INIZIO, FINE)).isTrue();
        assertThat(service.verificaAssenzaImpegni(guest, INIZIO, FINE)).isFalse();
        assertThat(service.verificaAssenzaImpegni(host, FINE, INIZIO)).isFalse();
    }

    @Test
    void verificaAssenzaImpegniEscludeHostEGuestConConvivenzaAttiva() {
        UtenteRegistrato host = utente("U-HOST-01", Ruolo.HOST);
        UtenteRegistrato guest = utente("U-GUEST-01", Ruolo.GUEST);
        when(propostaAbbinamentoRepository.existsByHostAndStato(host, StatoProposta.IN_ATTESA_RISPOSTA))
                .thenReturn(false);
        when(convivenzaRepository.existsByHostAndStato(host, StatoConvivenza.ATTIVA)).thenReturn(true);
        when(propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(
                guest, StatoProposta.IN_ATTESA_RISPOSTA)).thenReturn(false);
        when(convivenzaRepository.existsByGuestAndStato(guest, StatoConvivenza.ATTIVA)).thenReturn(true);

        assertThat(service.verificaAssenzaImpegni(host, INIZIO, FINE)).isFalse();
        assertThat(service.verificaAssenzaImpegni(guest, INIZIO, FINE)).isFalse();
    }

    @Test
    void corrispondeRiconosceLaStessaAreaEEscludeUnaZonaDiversa() {
        AreaGeografica areaRichiesta = area("AREA-MI-NAV", "Milano", "Navigli");
        AreaGeografica areaAlloggio = area("AREA-MI-NAV", "Milano", "Navigli");
        AreaGeografica altraArea = area("AREA-MI-ISO", "Milano", "Isola");

        assertThat(service.corrisponde(areaRichiesta, areaAlloggio)).isTrue();
        assertThat(service.corrisponde(areaRichiesta, altraArea)).isFalse();
    }

    @Test
    void ordinaGraduatoriaPerPunteggioDecrescenteEIdHostComeSpareggio() {
        UtenteRegistrato hostB = utente("U-HOST-02", Ruolo.HOST);
        UtenteRegistrato hostA = utente("U-HOST-01", Ruolo.HOST);
        UtenteRegistrato hostUltimo = utente("U-HOST-03", Ruolo.HOST);
        Map<UtenteRegistrato, Double> graduatoria = new LinkedHashMap<>();
        graduatoria.put(hostB, 0.87);
        graduatoria.put(hostUltimo, 0.72);
        graduatoria.put(hostA, 0.87);

        assertThat(service.ordinaPerPunteggioDecrescente(graduatoria).keySet())
                .containsExactly(hostA, hostB, hostUltimo);
    }

    @Test
    void avviaRicercaHostUsaPunteggiDelloStubEOrdinaLaGraduatoria() {
        AreaGeografica area = area("AREA-MI-NAV", "Milano", "Navigli");
        RichiestaAbitativa richiesta = richiesta(area);
        UtenteRegistrato emanuele = utente("U-HOST-01", Ruolo.HOST);
        UtenteRegistrato paolo = utente("U-HOST-05", Ruolo.HOST);
        UtenteRegistrato guest = richiesta.getGuest();
        Alloggio alloggioEmanuele = alloggio(emanuele, area);
        Alloggio alloggioPaolo = alloggio(paolo, area);
        QuestionarioPreferenze questionario = new QuestionarioPreferenze();
        questionario.setIdQuestionario("QP-01");
        Domanda domanda = new Domanda();
        domanda.setIdDomanda("D-01");
        domanda.setTesto("Abitudine al fumo");
        domanda.setOpzioni("[\"Non fumatore\"]");
        domanda.setQuestionario(questionario);
        questionario.setDomande(List.of(domanda));
        List<Risposta> risposteEmanuele = List.of(risposta(emanuele, domanda));
        List<Risposta> rispostePaolo = List.of(risposta(paolo, domanda));
        List<Risposta> risposteGuest = List.of(risposta(guest, domanda));
        emanuele.setRisposte(risposteEmanuele);
        paolo.setRisposte(rispostePaolo);
        guest.setRisposte(risposteGuest);
        when(utenteRegistratoRepository.findByRuolo(Ruolo.HOST)).thenReturn(List.of(paolo, emanuele));
        when(alloggioService.recuperaAlloggio(emanuele)).thenReturn(alloggioEmanuele);
        when(alloggioService.recuperaAlloggio(paolo)).thenReturn(alloggioPaolo);
        when(alloggioService.coprePeriodo(alloggioEmanuele, INIZIO, FINE)).thenReturn(true);
        when(alloggioService.coprePeriodo(alloggioPaolo, INIZIO, FINE)).thenReturn(true);
        lenient().when(questionarioPreferenzeRepository.findAll()).thenReturn(List.of(questionario));
        lenient().when(questionarioPreferenzeRepository.findById("QP-01"))
                .thenReturn(java.util.Optional.of(questionario));
        lenient().when(domandaRepository.findByQuestionario(questionario)).thenReturn(List.of(domanda));
        lenient().when(domandaRepository.findAll()).thenReturn(List.of(domanda));
        lenient().when(rispostaRepository.findByConvivente(emanuele)).thenReturn(risposteEmanuele);
        lenient().when(rispostaRepository.findByConvivente(paolo)).thenReturn(rispostePaolo);
        lenient().when(rispostaRepository.findByConvivente(guest)).thenReturn(risposteGuest);

        MatchingService serviceConStub = new MatchingService(
                utenteRegistratoRepository,
                questionarioPreferenzeRepository,
                domandaRepository,
                rispostaRepository,
                propostaAbbinamentoRepository,
                convivenzaRepository,
                alloggioService,
                StubModuloAIClient.forTcGm1());

        Map<UtenteRegistrato, Double> graduatoria = serviceConStub.avviaRicercaHost(richiesta);

        assertThat(graduatoria.keySet()).containsExactly(emanuele, paolo);
        assertThat(graduatoria.values()).containsExactly(0.87, 0.72);

        lenient().when(alloggioService.coprePeriodo(alloggioPaolo, INIZIO, FINE)).thenReturn(false);
        Map<UtenteRegistrato, Double> graduatoriaConUnSoloHost = serviceConStub.avviaRicercaHost(richiesta);

        assertThat(graduatoriaConUnSoloHost.keySet()).containsExactly(emanuele);
        assertThat(graduatoriaConUnSoloHost.values()).containsExactly(0.87);
    }

    @Test
    void TC_GM_1_10_inviaAlClientTutteLeDomandeELeRisposteDelQuestionario() {
        AreaGeografica area = area("AREA-MI-NAV", "Milano", "Navigli");
        RichiestaAbitativa richiesta = richiesta(area);
        UtenteRegistrato host = utente("U-HOST-01", Ruolo.HOST);
        Alloggio alloggio = alloggio(host, area);
        QuestionarioPreferenze questionario = new QuestionarioPreferenze();
        questionario.setIdQuestionario("QP-01");
        List<String> idDomande = List.of("D-01", "D-02", "D-03", "D-04", "D-05");
        List<Domanda> domande = new ArrayList<>();
        List<Risposta> risposteHost = new ArrayList<>();
        List<Risposta> risposteGuest = new ArrayList<>();

        for (int indice = 0; indice < idDomande.size(); indice++) {
            String idDomanda = idDomande.get(indice);
            Domanda domanda = new Domanda();
            domanda.setIdDomanda(idDomanda);
            domanda.setTesto("Domanda " + idDomanda);
            domanda.setOpzioni(indice < 3 ? "[\"Risposta\"]" : "[]");
            domanda.setQuestionario(questionario);
            domande.add(domanda);

            Risposta rispostaHostCorrente = risposta(host, domanda);
            rispostaHostCorrente.setValore("Risposta host " + idDomanda);
            risposteHost.add(rispostaHostCorrente);

            Risposta rispostaGuestCorrente = risposta(richiesta.getGuest(), domanda);
            rispostaGuestCorrente.setValore("Risposta guest " + idDomanda);
            risposteGuest.add(rispostaGuestCorrente);
        }
        questionario.setDomande(domande);
        host.setRisposte(risposteHost);
        richiesta.getGuest().setRisposte(risposteGuest);

        when(utenteRegistratoRepository.findByRuolo(Ruolo.HOST)).thenReturn(List.of(host));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio);
        when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(true);
        lenient().when(questionarioPreferenzeRepository.findAll()).thenReturn(List.of(questionario));
        lenient().when(questionarioPreferenzeRepository.findById("QP-01"))
                .thenReturn(java.util.Optional.of(questionario));
        lenient().when(domandaRepository.findByQuestionario(questionario)).thenReturn(domande);
        lenient().when(domandaRepository.findAll()).thenReturn(domande);
        when(rispostaRepository.findByConvivente(host)).thenReturn(risposteHost);
        when(rispostaRepository.findByConvivente(richiesta.getGuest())).thenReturn(risposteGuest);
        when(moduloAIClient.calcolaCompatibilita(
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList()))
                .thenReturn(0.87);

        assertThat(service.avviaRicercaHost(richiesta)).containsEntry(host, 0.87);
        verify(moduloAIClient).calcolaCompatibilita(
                org.mockito.ArgumentMatchers.argThat(ricevute -> ricevute.equals(domande)),
                org.mockito.ArgumentMatchers.argThat(ricevute -> ricevute.equals(risposteHost)),
                org.mockito.ArgumentMatchers.argThat(ricevute -> ricevute.equals(risposteGuest)));
    }

    @Test
    void TC_GM_1_6_propagaErroreModuloAiPerUnHostIdoneo() {
        AreaGeografica area = area("AREA-MI-NAV", "Milano", "Navigli");
        RichiestaAbitativa richiesta = richiesta(area);
        UtenteRegistrato host = utente("U-HOST-01", Ruolo.HOST);
        Alloggio alloggio = alloggio(host, area);
        QuestionarioPreferenze questionario = new QuestionarioPreferenze();
        questionario.setIdQuestionario("QP-01");
        Domanda domanda = new Domanda();
        domanda.setIdDomanda("D-01");
        domanda.setTesto("Abitudine al fumo");
        domanda.setOpzioni("[\"Non fumatore\"]");
        domanda.setQuestionario(questionario);
        questionario.setDomande(List.of(domanda));
        List<Risposta> risposteHost = List.of(risposta(host, domanda));
        List<Risposta> risposteGuest = List.of(risposta(richiesta.getGuest(), domanda));
        host.setRisposte(risposteHost);
        richiesta.getGuest().setRisposte(risposteGuest);
        when(utenteRegistratoRepository.findByRuolo(Ruolo.HOST)).thenReturn(List.of(host));
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio);
        when(alloggioService.coprePeriodo(alloggio, INIZIO, FINE)).thenReturn(true);
        lenient().when(questionarioPreferenzeRepository.findAll()).thenReturn(List.of(questionario));
        lenient().when(questionarioPreferenzeRepository.findById("QP-01"))
                .thenReturn(java.util.Optional.of(questionario));
        lenient().when(domandaRepository.findByQuestionario(questionario)).thenReturn(List.of(domanda));
        lenient().when(domandaRepository.findAll()).thenReturn(List.of(domanda));
        when(rispostaRepository.findByConvivente(host)).thenReturn(risposteHost);
        when(rispostaRepository.findByConvivente(richiesta.getGuest())).thenReturn(risposteGuest);
        when(moduloAIClient.calcolaCompatibilita(
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList(),
                org.mockito.ArgumentMatchers.anyList()))
                .thenThrow(new ModuloAIException("Errore simulato del Modulo AI"));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.avviaRicercaHost(richiesta))
                .isInstanceOf(ModuloAIException.class)
                .hasMessage("Errore simulato del Modulo AI");
    }

    private static RichiestaAbitativa richiesta(AreaGeografica area) {
        UtenteRegistrato guest = utente("U-GUEST-01", Ruolo.GUEST);
        RichiestaAbitativa richiesta = new RichiestaAbitativa(guest, area, INIZIO, FINE);
        richiesta.setCodice("RA-2027-0001");
        richiesta.setStato(StatoRichiesta.ATTIVA);
        return richiesta;
    }

    private static Alloggio alloggio(UtenteRegistrato host, AreaGeografica area) {
        Alloggio alloggio = new Alloggio();
        alloggio.setHost(host);
        alloggio.setAreaGeografica(area);
        alloggio.setStato(StatoAlloggio.DISPONIBILE);
        alloggio.setDataInizioDisponibilita(INIZIO);
        alloggio.setDataFineDisponibilita(FINE);
        return alloggio;
    }

    private static AreaGeografica area(String id, String citta, String zona) {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea(id);
        area.setCitta(citta);
        area.setZona(zona);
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

    private static Risposta risposta(UtenteRegistrato utente, Domanda domanda) {
        Risposta risposta = new Risposta();
        risposta.setConvivente(utente);
        risposta.setDomanda(domanda);
        risposta.setValore("Non fumatore");
        return risposta;
    }
}
