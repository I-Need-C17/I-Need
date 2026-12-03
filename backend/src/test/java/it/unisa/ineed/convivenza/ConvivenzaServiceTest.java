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
    void TC_GC_1_1_verificaGliIntervalliDiInizioEFineSeparatamente() {
        assertThat(service.verificaCriteri(
                null, LocalDate.of(2027, 2, 28), LocalDate.of(2027, 2, 1),
                null, null, null, null)).isFalse();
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

        assertThat(service.filtraConvivenze(
                StatoConvivenza.CONCLUSA, null, null, null, null, null, null))
                .extracting(Convivenza::getCodice).containsExactly("CV-2026-0001");
        assertThat(service.recuperaDettaglio("CV-2026-0001").getStato())
                .isEqualTo(StatoConvivenza.CONCLUSA);
    }

    @Test
    void filtriSenzaNominativiIgnoranoValoriVuoti() {
        service.filtraConvivenze(
                null, null, null, null, null, "   ", null);

        verify(convivenzaRepository).findByFiltri(
                null, null, null, null, null, null, null);
    }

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

    @Test
    void recuperaDettaglioRestituisceLaConvivenzaOPassa404QuandoAssente() {
        Convivenza convivenza = new Convivenza();
        convivenza.setCodice("CV-2027-0001");
        convivenza.setStato(StatoConvivenza.CONCLUSA);
        when(convivenzaRepository.findById("CV-2027-0001")).thenReturn(Optional.of(convivenza));
        when(convivenzaRepository.findById("CV-404")).thenReturn(Optional.empty());

        assertThat(service.recuperaDettaglio("CV-2027-0001")).isSameAs(convivenza);
        assertThat(convivenza.getStato()).isEqualTo(StatoConvivenza.CONCLUSA);
        assertThatThrownBy(() -> service.recuperaDettaglio("CV-404"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(exception -> assertThat(((ResponseStatusException) exception).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void accessoSenzaOperatorVieneRifiutato() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(service::recuperaConvivenze)
                .isInstanceOf(AccessDeniedException.class);
        verify(convivenzaRepository, never()).findByFiltri(
                null, null, null, null, null, null, null);
    }

    private static Convivenza convivenza(String codice, StatoConvivenza stato) {
        Convivenza convivenza = new Convivenza();
        convivenza.setCodice(codice);
        convivenza.setStato(stato);
        return convivenza;
    }
}
