package it.unisa.ineed.convivenza;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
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

import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AlloggioRepository;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;

@ExtendWith(MockitoExtension.class)
class ConvivenzaServiceTest {

    @Mock
    private UtenteRegistratoRepository utenteRegistratoRepository;
    @Mock
    private AlloggioRepository alloggioRepository;
    @Mock
    private ConvivenzaRepository convivenzaRepository;

    private static final String ID_HOST = "U-HOST-03";
    private static final String ID_GUEST = "U-GUEST-04";
    private static final String CODICE_ALLOGGIO = "AL-2027-0003";

    private ConvivenzaService service;

    @BeforeEach
    void setUp() {
        service = new ConvivenzaService(
                utenteRegistratoRepository, alloggioRepository, convivenzaRepository);
        UtenteRegistrato operator = new UtenteRegistrato();
        operator.setIdUtente("U-OP-GC-TEST");
        operator.setRuolo(Ruolo.OPERATOR);
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(new UsernamePasswordAuthenticationToken(
                operator, "token", List.of(new SimpleGrantedAuthority("ROLE_OPERATOR"))));
        SecurityContextHolder.setContext(securityContext);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void TC_GC_1_1_periodoDiInizioConAlPrecedenteADalNonEValido() {
        assertThat(service.verificaCriteri(
                null, LocalDate.of(2027, 2, 28), LocalDate.of(2027, 2, 1),
                null, null, null, null)).isFalse();
    }

    // Test aggiuntivo: scelta PI2 della CP UC_GC_1 e periodo di fine, fuori dalla CP
    // e verificato come criterio del contratto uc-gc-1.
    @Test
    void verificaCriteriSulPeriodoDiFineESugliIntervalliValidi() {
        assertThat(service.verificaCriteri(
                null, null, null, LocalDate.of(2027, 8, 31), LocalDate.of(2027, 8, 1),
                null, null)).isFalse();
        assertThat(service.verificaCriteri(
                null, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 1),
                LocalDate.of(2027, 7, 31), LocalDate.of(2027, 7, 31), null, null)).isTrue();
        assertThat(service.verificaCriteri(
                null, LocalDate.of(2027, 2, 1), null,
                null, LocalDate.of(2027, 7, 31), null, null)).isTrue();
    }

    @Test
    void TC_GC_1_1_filtraConvivenzeRifiutaCriteriNonValidiPrimaDiConsultareIlRepository() {
        assertThatThrownBy(() -> service.filtraConvivenze(
                null, LocalDate.of(2027, 2, 28), LocalDate.of(2027, 2, 1),
                null, null, null, null))
                .isInstanceOf(CriteriConvivenzaNonValidiException.class)
                .hasMessage("Periodo di inizio non valido: la data «al» non può precedere la data «dal».");

        verify(convivenzaRepository, never()).findByFiltri(
                null, LocalDate.of(2027, 2, 28), LocalDate.of(2027, 2, 1),
                null, null, null, null);
    }

    // Test aggiuntivo fuori dai frame della CP UC_GC_1: normalizzazione dei nominativi
    // e delega dei filtri Guest e periodo di fine, esclusi dalla specifica di sistema.
    @Test
    void filtraConvivenzeNormalizzaNominativiEDelegaDateDiFineEGuest() {
        LocalDate fineDa = LocalDate.of(2027, 7, 1);
        LocalDate fineA = LocalDate.of(2027, 8, 31);

        service.filtraConvivenze(
                StatoConvivenza.ATTIVA, null, null, fineDa, fineA,
                "  Marta   Verdi ", " Andrea   Neri ");

        verify(convivenzaRepository).findByFiltri(
                StatoConvivenza.ATTIVA, null, null, fineDa, fineA,
                "Marta Verdi", "Andrea Neri");
    }

    // Test aggiuntivo fuori da uno specifico frame CP UC_GC_1: delega della richiesta
    // senza filtri quando il repository restituisce una lista vuota.
    @Test
    void recuperaConvivenzeDelegaLaConsultazioneSenzaFiltri() {
        when(convivenzaRepository.findByFiltri(null, null, null, null, null, null, null))
                .thenReturn(List.of());

        assertThat(service.recuperaConvivenze()).isEmpty();
        verify(convivenzaRepository).findByFiltri(null, null, null, null, null, null, null);
    }

    @Test
    void TC_GC_1_2_unErroreTecnicoDuranteIlRecuperoNonDiventaUnElencoVuoto() {
        when(convivenzaRepository.findByFiltri(null, null, null, null, null, null, null))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        assertThatThrownBy(service::recuperaConvivenze)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> {
                    ResponseStatusException errore = (ResponseStatusException) exception;
                    assertThat(errore.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
                    assertThat(errore.getReason()).isEqualTo(
                            "Si è verificato un errore tecnico: impossibile completare l'operazione. Riprova più tardi.");
                });
    }

    @Test
    void TC_GC_1_3_filtraPerIntervalloDiInizioSenzaFiltroDiStato() {
        LocalDate inizioDa = LocalDate.of(2027, 2, 1);
        LocalDate inizioA = LocalDate.of(2027, 2, 28);
        Convivenza attiva = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        when(convivenzaRepository.findByFiltri(null, inizioDa, inizioA, null, null, null, null))
                .thenReturn(List.of(attiva));

        List<Convivenza> risultato = service.filtraConvivenze(
                null, inizioDa, inizioA, null, null, null, null);

        assertThat(risultato).extracting(Convivenza::getCodice).containsExactly("CV-2027-0001");
        verify(convivenzaRepository).findByFiltri(null, inizioDa, inizioA, null, null, null, null);
    }

    @Test
    void TC_GC_1_4_filtraPerNominativoHost() {
        Convivenza attiva = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        when(convivenzaRepository.findByFiltri(null, null, null, null, null, "Marta Verdi", null))
                .thenReturn(List.of(attiva));

        List<Convivenza> risultato = service.filtraConvivenze(
                null, null, null, null, null, "Marta Verdi", null);

        assertThat(risultato).extracting(Convivenza::getCodice).containsExactly("CV-2027-0001");
        verify(convivenzaRepository).findByFiltri(null, null, null, null, null, "Marta Verdi", null);
    }

    @Test
    void TC_GC_1_5_ripeteLaRicercaDopoUnElencoVuotoERecuperaIlDettaglio() {
        LocalDate inizioDa = LocalDate.of(2027, 2, 1);
        LocalDate inizioA = LocalDate.of(2027, 2, 28);
        Convivenza attiva = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        when(convivenzaRepository.findByFiltri(
                StatoConvivenza.CONCLUSA, inizioDa, inizioA, null, null, null, null))
                .thenReturn(List.of());
        when(convivenzaRepository.findByFiltri(
                StatoConvivenza.ATTIVA, inizioDa, inizioA, null, null, null, null))
                .thenReturn(List.of(attiva));
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(attiva));
        stubDatiCollegati();

        assertThat(service.filtraConvivenze(
                StatoConvivenza.CONCLUSA, inizioDa, inizioA, null, null, null, null)).isEmpty();
        assertThat(service.filtraConvivenze(
                StatoConvivenza.ATTIVA, inizioDa, inizioA, null, null, null, null))
                .extracting(Convivenza::getCodice).containsExactly("CV-2027-0001");
        assertThat(service.recuperaDettaglio("CV-2027-0001")).isSameAs(attiva);
    }

    @Test
    void TC_GC_1_6_recuperaElencoCompletoEDettaglio() {
        Convivenza piuRecente = convivenza("CV-2027-0002", StatoConvivenza.ATTIVA);
        Convivenza selezionata = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        Convivenza conclusa = convivenza("CV-2026-0001", StatoConvivenza.CONCLUSA);
        when(convivenzaRepository.findByFiltri(null, null, null, null, null, null, null))
                .thenReturn(List.of(piuRecente, selezionata, conclusa));
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(selezionata));
        stubDatiCollegati();

        assertThat(service.recuperaConvivenze()).extracting(Convivenza::getCodice)
                .containsExactly("CV-2027-0002", "CV-2027-0001", "CV-2026-0001");
        assertThat(service.recuperaDettaglio("CV-2027-0001")).isSameAs(selezionata);
    }

    @Test
    void TC_GC_1_7_filtraLeConvivenzeAttive() {
        Convivenza prima = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        Convivenza seconda = convivenza("CV-2027-0002", StatoConvivenza.ATTIVA);
        when(convivenzaRepository.findByFiltri(
                StatoConvivenza.ATTIVA, null, null, null, null, null, null))
                .thenReturn(List.of(prima, seconda));

        assertThat(service.filtraConvivenze(
                StatoConvivenza.ATTIVA, null, null, null, null, null, null))
                .extracting(Convivenza::getCodice).containsExactly("CV-2027-0001", "CV-2027-0002");
    }

    @Test
    void TC_GC_1_8_filtraERecuperaIlDettaglioDellaConvivenzaConclusa() {
        Convivenza conclusa = convivenza("CV-2026-0001", StatoConvivenza.CONCLUSA);
        when(convivenzaRepository.findByFiltri(
                StatoConvivenza.CONCLUSA, null, null, null, null, null, null))
                .thenReturn(List.of(conclusa));
        when(convivenzaRepository.findById("CV-2026-0001")).thenReturn(Optional.of(conclusa));
        stubDatiCollegati();

        assertThat(service.filtraConvivenze(
                StatoConvivenza.CONCLUSA, null, null, null, null, null, null))
                .extracting(Convivenza::getCodice).containsExactly("CV-2026-0001");
        assertThat(service.recuperaDettaglio("CV-2026-0001").getStato())
                .isEqualTo(StatoConvivenza.CONCLUSA);
    }

    // Test aggiuntivo (CP UC_GC_1, scelta FN1 Vuoto): i nominativi vuoti non filtrano.
    @Test
    void filtriSenzaNominativiIgnoranoValoriVuoti() {
        service.filtraConvivenze(
                null, null, null, null, null, "   ", null);

        verify(convivenzaRepository).findByFiltri(
                null, null, null, null, null, null, null);
    }

    // Test aggiuntivo (CP UC_GC_1, FN2 + RS1): mantiene tutte le corrispondenze omonime.
    // Verifica anche una risposta vuota (RS2) senza la successiva ricerca prevista dal frame RS2.
    @Test
    void filtraConvivenzeConservaTutteLeCorrispondenzeOmonimeEOListaVuota() {
        Convivenza prima = new Convivenza();
        Convivenza seconda = new Convivenza();
        when(convivenzaRepository.findByFiltri(
                null, null, null, null, null, "Marta Verdi", null))
                .thenReturn(List.of(prima, seconda));
        when(convivenzaRepository.findByFiltri(
                null, null, null, null, null, "Nessuna corrispondenza", null))
                .thenReturn(List.of());

        assertThat(service.filtraConvivenze(
                null, null, null, null, null, "Marta Verdi", null))
                .containsExactly(prima, seconda);
        assertThat(service.filtraConvivenze(
                null, null, null, null, null, "Nessuna corrispondenza", null))
                .isEmpty();
    }

    // Test aggiuntivo fuori dalla CP: codice inesistente → 404, come da contratto uc-gc-1.
    @Test
    void recuperaDettaglioRestituisceLaConvivenzaOPassa404QuandoAssente() {
        Convivenza convivenza = convivenza("CV-2027-0001", StatoConvivenza.CONCLUSA);
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(convivenza));
        when(convivenzaRepository.findById("CV-404")).thenReturn(Optional.empty());
        stubDatiCollegati();

        assertThat(service.recuperaDettaglio("CV-2027-0001")).isSameAs(convivenza);
        assertThat(convivenza.getStato()).isEqualTo(StatoConvivenza.CONCLUSA);
        assertThatThrownBy(() -> service.recuperaDettaglio("CV-404"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void TC_GC_1_6_dettaglioOttieneHostGuestEAlloggioTramiteIRepository() {
        Convivenza convivenza = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(convivenza));
        UtenteRegistrato host = utente(ID_HOST, "Marta", "Verdi", Ruolo.HOST);
        UtenteRegistrato guest = utente(ID_GUEST, "Andrea", "Neri", Ruolo.GUEST);
        Alloggio alloggio = alloggio(CODICE_ALLOGGIO);
        when(utenteRegistratoRepository.findById(ID_HOST)).thenReturn(Optional.of(host));
        when(utenteRegistratoRepository.findById(ID_GUEST)).thenReturn(Optional.of(guest));
        when(alloggioRepository.findById(CODICE_ALLOGGIO)).thenReturn(Optional.of(alloggio));

        Convivenza dettaglio = service.recuperaDettaglio("CV-2027-0001");

        assertThat(dettaglio.getHost()).isSameAs(host);
        assertThat(dettaglio.getGuest()).isSameAs(guest);
        assertThat(dettaglio.getAlloggio()).isSameAs(alloggio);
        assertThat(dettaglio.getHost().getCognome()).isEqualTo("Verdi");
        assertThat(dettaglio.getAlloggio().getIndirizzo()).isEqualTo("Via Vigevano 8");
        verify(utenteRegistratoRepository).findById(ID_HOST);
        verify(utenteRegistratoRepository).findById(ID_GUEST);
        verify(alloggioRepository).findById(CODICE_ALLOGGIO);
    }

    // Test aggiuntivo fuori dalla CP UC_GC_1: alloggio referenziato assente dal repository.
    @Test
    void recuperaDettaglioConAlloggioNonDisponibileSegnalaErroreTecnico() {
        Convivenza convivenza = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(convivenza));
        when(utenteRegistratoRepository.findById(ID_HOST))
                .thenReturn(Optional.of(utente(ID_HOST, "Marta", "Verdi", Ruolo.HOST)));
        when(utenteRegistratoRepository.findById(ID_GUEST))
                .thenReturn(Optional.of(utente(ID_GUEST, "Andrea", "Neri", Ruolo.GUEST)));
        when(alloggioRepository.findById(CODICE_ALLOGGIO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recuperaDettaglio("CV-2027-0001"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode())
                        .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));
    }

    // Test aggiuntivo (CP UC_GC_1, scelta [error] ST2): errore di accesso al repository degli utenti.
    @Test
    void recuperaDettaglioConErroreDiAccessoAgliUtentiSegnalaErroreTecnico() {
        Convivenza convivenza = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(convivenza));
        when(utenteRegistratoRepository.findById(ID_HOST))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        assertThatThrownBy(() -> service.recuperaDettaglio("CV-2027-0001"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> {
                    ResponseStatusException errore = (ResponseStatusException) exception;
                    assertThat(errore.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
                    assertThat(errore.getReason()).isEqualTo(
                            "Si è verificato un errore tecnico: impossibile completare l'operazione. Riprova più tardi.");
                });
        verify(alloggioRepository, never()).findById(CODICE_ALLOGGIO);
    }

    // Test aggiuntivo fuori dalla CP UC_GC_1: Guest referenziato assente dal repository.
    @Test
    void recuperaDettaglioConGuestNonPresenteSegnalaErroreTecnico() {
        Convivenza convivenza = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(convivenza));
        when(utenteRegistratoRepository.findById(ID_HOST))
                .thenReturn(Optional.of(utente(ID_HOST, "Marta", "Verdi", Ruolo.HOST)));
        when(utenteRegistratoRepository.findById(ID_GUEST)).thenReturn(Optional.empty());

        assertErroreTecnico(convivenza.getCodice());
        verify(alloggioRepository, never()).findById(CODICE_ALLOGGIO);
    }

    // Test aggiuntivo fuori dalla CP UC_GC_1: riferimento all'Host assente o senza identificativo.
    @Test
    void recuperaDettaglioConRiferimentoHostMancanteSegnalaErroreTecnico() {
        Convivenza senzaHost = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        senzaHost.setHost(null);
        Convivenza hostSenzaId = convivenza("CV-2027-0002", StatoConvivenza.ATTIVA);
        hostSenzaId.getHost().setIdUtente(null);
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(senzaHost));
        when(convivenzaRepository.findById("CV-2027-0002")).thenReturn(Optional.of(hostSenzaId));

        assertErroreTecnico("CV-2027-0001");
        assertErroreTecnico("CV-2027-0002");
        verify(utenteRegistratoRepository, never()).findById(ID_HOST);
    }

    // Test aggiuntivo fuori dalla CP UC_GC_1: riferimento all'alloggio assente o senza codice.
    @Test
    void recuperaDettaglioConRiferimentoAlloggioMancanteSegnalaErroreTecnico() {
        Convivenza senzaAlloggio = convivenza("CV-2027-0001", StatoConvivenza.ATTIVA);
        senzaAlloggio.setAlloggio(null);
        Convivenza alloggioSenzaCodice = convivenza("CV-2027-0002", StatoConvivenza.ATTIVA);
        alloggioSenzaCodice.getAlloggio().setCodice(null);
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(senzaAlloggio));
        when(convivenzaRepository.findById("CV-2027-0002")).thenReturn(Optional.of(alloggioSenzaCodice));
        when(utenteRegistratoRepository.findById(ID_HOST))
                .thenReturn(Optional.of(utente(ID_HOST, "Marta", "Verdi", Ruolo.HOST)));
        when(utenteRegistratoRepository.findById(ID_GUEST))
                .thenReturn(Optional.of(utente(ID_GUEST, "Andrea", "Neri", Ruolo.GUEST)));

        assertErroreTecnico("CV-2027-0001");
        assertErroreTecnico("CV-2027-0002");
        verify(alloggioRepository, never()).findById(CODICE_ALLOGGIO);
    }

    private void assertErroreTecnico(String codice) {
        assertThatThrownBy(() -> service.recuperaDettaglio(codice))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> {
                    ResponseStatusException errore = (ResponseStatusException) exception;
                    assertThat(errore.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
                    assertThat(errore.getReason()).isEqualTo(
                            "Si è verificato un errore tecnico: impossibile completare l'operazione. Riprova più tardi.");
                });
    }

    // Test aggiuntivo fuori dalla CP: precondizione del caso d'uso (solo Operator autenticato).
    @Test
    void accessoSenzaOperatorVieneRifiutato() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(service::recuperaConvivenze)
                .isInstanceOf(AccessDeniedException.class);
        verify(convivenzaRepository, never()).findByFiltri(
                null, null, null, null, null, null, null);
    }

    private void stubDatiCollegati() {
        when(utenteRegistratoRepository.findById(ID_HOST))
                .thenReturn(Optional.of(utente(ID_HOST, "Marta", "Verdi", Ruolo.HOST)));
        when(utenteRegistratoRepository.findById(ID_GUEST))
                .thenReturn(Optional.of(utente(ID_GUEST, "Andrea", "Neri", Ruolo.GUEST)));
        when(alloggioRepository.findById(CODICE_ALLOGGIO))
                .thenReturn(Optional.of(alloggio(CODICE_ALLOGGIO)));
    }

    private static Convivenza convivenza(String codice, StatoConvivenza stato) {
        Convivenza convivenza = new Convivenza();
        convivenza.setCodice(codice);
        convivenza.setStato(stato);
        UtenteRegistrato host = new UtenteRegistrato();
        host.setIdUtente(ID_HOST);
        UtenteRegistrato guest = new UtenteRegistrato();
        guest.setIdUtente(ID_GUEST);
        Alloggio alloggio = new Alloggio();
        alloggio.setCodice(CODICE_ALLOGGIO);
        convivenza.setHost(host);
        convivenza.setGuest(guest);
        convivenza.setAlloggio(alloggio);
        return convivenza;
    }

    private static UtenteRegistrato utente(String idUtente, String nome, String cognome, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(idUtente);
        utente.setNome(nome);
        utente.setCognome(cognome);
        utente.setRuolo(ruolo);
        return utente;
    }

    private static Alloggio alloggio(String codice) {
        Alloggio alloggio = new Alloggio();
        alloggio.setCodice(codice);
        alloggio.setIndirizzo("Via Vigevano 8");
        alloggio.setTipologia("Stanza singola");
        return alloggio;
    }
}
