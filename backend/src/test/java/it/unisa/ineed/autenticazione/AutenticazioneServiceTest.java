package it.unisa.ineed.autenticazione;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;

/**
 * Test di unità di AutenticazioneService (Test Plan §6.2-6.3, fase 2), con il
 * repository sostituito da un mock. Categorie (Category Partition, RNF_I_3):
 * email (registrata, sconosciuta, assente, con spazi); password (corretta,
 * errata, assente); stato del token (valido, firma estranea, scaduto,
 * emittente estraneo, malformato, revocato, assente); utente persistito
 * (presente, rimosso, ruolo cambiato); ruolo richiesto (uguale, diverso, assente).
 */
class AutenticazioneServiceTest {

    private static final String SEGRETO = "segreto-di-test-per-i-token-jwt-0123456789";
    private static final String PASSWORD = "Test.Ineed2027";

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private UtenteRegistratoRepository repository;
    private ConfigurazioneToken configurazione;
    private AutenticazioneService service;
    private UtenteRegistrato marco;

    @BeforeEach
    void prepara() {
        repository = mock(UtenteRegistratoRepository.class);
        configurazione = new ConfigurazioneToken(SEGRETO, Duration.ofHours(1));
        service = new AutenticazioneService(repository, passwordEncoder, configurazione);
        marco = utente("U-GUEST-01", "marco.rossi@test.ineed.example", Ruolo.GUEST);
        when(repository.findByEmail("marco.rossi@test.ineed.example")).thenReturn(Optional.of(marco));
        when(repository.findById("U-GUEST-01")).thenReturn(Optional.of(marco));
    }

    // --- login ---------------------------------------------------------------

    @Test
    void loginConCredenzialiCorretteRestituisceUnTokenDellUtente() {
        String token = service.login("marco.rossi@test.ineed.example", PASSWORD);

        assertThat(service.validaToken(token)).isTrue();
        assertThat(service.getUtenteAutenticato(token)).isSameAs(marco);
        Claims claims = claims(token);
        assertThat(claims.getSubject()).isEqualTo("U-GUEST-01");
        assertThat(claims.get(AutenticazioneService.CLAIM_RUOLO, String.class)).isEqualTo("GUEST");
        assertThat(claims.getIssuer()).isEqualTo(AutenticazioneService.EMITTENTE);
        assertThat(claims.getId()).isNotBlank();
        assertThat(Duration.between(claims.getIssuedAt().toInstant(), claims.getExpiration().toInstant()))
                .isEqualTo(Duration.ofHours(1));
    }

    @Test
    void loginIgnoraGliSpaziAttornoAllEmail() {
        assertThat(service.validaToken(service.login("  marco.rossi@test.ineed.example ", PASSWORD))).isTrue();
    }

    @Test
    void loginConPasswordErrataERifiutato() {
        assertThatThrownBy(() -> service.login("marco.rossi@test.ineed.example", "Sbagliata1"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage(AutenticazioneService.CREDENZIALI_NON_VALIDE);
    }

    @Test
    void loginConEmailSconosciutaERifiutatoConLoStessoMessaggio() {
        when(repository.findByEmail("nessuno@test.ineed.example")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login("nessuno@test.ineed.example", PASSWORD))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage(AutenticazioneService.CREDENZIALI_NON_VALIDE);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void loginSenzaEmailERifiutatoSenzaInterrogareIlDatabase(String email) {
        assertThatThrownBy(() -> service.login(email, PASSWORD)).isInstanceOf(BadCredentialsException.class);
        verify(repository, never()).findByEmail(anyString());
    }

    @ParameterizedTest
    @NullAndEmptySource
    void loginSenzaPasswordERifiutatoSenzaInterrogareIlDatabase(String password) {
        assertThatThrownBy(() -> service.login("marco.rossi@test.ineed.example", password))
                .isInstanceOf(BadCredentialsException.class);
        verify(repository, never()).findByEmail(anyString());
    }

    @Test
    void loginDiUnAccountSenzaRuoloERifiutato() {
        UtenteRegistrato senzaRuolo = utente("U-X", "x@test.ineed.example", null);
        when(repository.findByEmail("x@test.ineed.example")).thenReturn(Optional.of(senzaRuolo));

        assertThatThrownBy(() -> service.login("x@test.ineed.example", PASSWORD))
                .isInstanceOf(BadCredentialsException.class);
    }

    // --- generaToken / validaToken ---------------------------------------------

    @ParameterizedTest
    @EnumSource(Ruolo.class)
    void generaTokenRiportaIdentificativoERuoloDellUtente(Ruolo ruolo) {
        String token = service.generaToken(utente("U-1", "u@test.ineed.example", ruolo));

        assertThat(claims(token).getSubject()).isEqualTo("U-1");
        assertThat(claims(token).get(AutenticazioneService.CLAIM_RUOLO, String.class)).isEqualTo(ruolo.name());
    }

    @Test
    void generaTokenProduceIdentificativiDiversiPerOgniEmissione() {
        assertThat(claims(service.generaToken(marco)).getId()).isNotEqualTo(claims(service.generaToken(marco)).getId());
    }

    @Test
    void generaTokenRichiedeUnUtenteConIdentificativoERuolo() {
        assertThatThrownBy(() -> service.generaToken(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.generaToken(utente(null, "a@b.example", Ruolo.HOST)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.generaToken(utente("U-1", "a@b.example", null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "non-un-token", "a.b.c"})
    void validaTokenRifiutaTokenAssentiOMalformati(String token) {
        assertThat(service.validaToken(token)).isFalse();
        assertThat(service.getUtenteAutenticato(token)).isNull();
    }

    @Test
    void validaTokenRifiutaTokenFirmatiConUnAltraChiave() {
        AutenticazioneService altro = new AutenticazioneService(repository, passwordEncoder,
                new ConfigurazioneToken("un-altro-segreto-lungo-almeno-trentadue-byte", Duration.ofHours(1)));

        assertThat(service.validaToken(altro.generaToken(marco))).isFalse();
    }

    @Test
    void validaTokenRifiutaTokenScaduti() {
        Instant passato = Instant.now().minus(Duration.ofHours(2));
        String scaduto = Jwts.builder().id("jti-scaduto").issuer(AutenticazioneService.EMITTENTE)
                .subject("U-GUEST-01").issuedAt(Date.from(passato))
                .expiration(Date.from(passato.plus(Duration.ofHours(1))))
                .signWith(configurazione.getChiave()).compact();

        assertThat(service.validaToken(scaduto)).isFalse();
        assertThat(service.getUtenteAutenticato(scaduto)).isNull();
    }

    @Test
    void validaTokenRifiutaTokenDiUnAltroEmittente() {
        String estraneo = Jwts.builder().id("jti-estraneo").issuer("altro-sistema").subject("U-GUEST-01")
                .expiration(Date.from(Instant.now().plus(Duration.ofHours(1))))
                .signWith(configurazione.getChiave()).compact();

        assertThat(service.validaToken(estraneo)).isFalse();
    }

    // --- logout ------------------------------------------------------------------

    @Test
    void logoutRevocaSoloIlTokenIndicato() {
        String primo = service.generaToken(marco);
        String secondo = service.generaToken(marco);

        service.logout(primo);

        assertThat(service.validaToken(primo)).isFalse();
        assertThat(service.getUtenteAutenticato(primo)).isNull();
        assertThat(service.validaToken(secondo)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"non-un-token"})
    void logoutDiUnTokenNonValidoNonHaEffetti(String token) {
        String valido = service.generaToken(marco);

        service.logout(token);

        assertThat(service.validaToken(valido)).isTrue();
    }

    // --- getUtenteAutenticato --------------------------------------------------

    @Test
    void getUtenteAutenticatoLeggeIlRuoloDaiDatiPersistiti() {
        String token = service.generaToken(marco);
        UtenteRegistrato aggiornato = utente("U-GUEST-01", "marco.rossi@test.ineed.example", Ruolo.HOST);
        when(repository.findById("U-GUEST-01")).thenReturn(Optional.of(aggiornato));

        assertThat(service.getUtenteAutenticato(token).getRuolo()).isEqualTo(Ruolo.HOST);
    }

    @Test
    void getUtenteAutenticatoRestituisceNullSeLUtenteNonEsistePiu() {
        String token = service.generaToken(marco);
        when(repository.findById("U-GUEST-01")).thenReturn(Optional.empty());

        assertThat(service.getUtenteAutenticato(token)).isNull();
    }

    // --- verificaRuolo -------------------------------------------------------------

    @ParameterizedTest
    @CsvSource({
        "GUEST, GUEST, true",
        "GUEST, HOST, false",
        "GUEST, OPERATOR, false",
        "HOST, HOST, true",
        "OPERATOR, OPERATOR, true",
        "OPERATOR, GUEST, false"
    })
    void verificaRuoloConfrontaIlRuoloDellUtente(Ruolo dellUtente, Ruolo richiesto, boolean atteso) {
        assertThat(service.verificaRuolo(utente("U-1", "u@b.example", dellUtente), richiesto)).isEqualTo(atteso);
    }

    @Test
    void verificaRuoloConUtenteORuoloAssentiEFalso() {
        assertThat(service.verificaRuolo(null, Ruolo.GUEST)).isFalse();
        assertThat(service.verificaRuolo(marco, null)).isFalse();
        assertThat(service.verificaRuolo(utente("U-1", "u@b.example", null), Ruolo.GUEST)).isFalse();
    }

    // --- ConfigurazioneToken -------------------------------------------------------

    @Test
    void configurazioneRifiutaSegretiPiuCortiDi256Bit() {
        assertThatThrownBy(() -> new ConfigurazioneToken("troppo-corto", Duration.ofHours(1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void configurazioneRifiutaDurateNonPositive() {
        assertThatThrownBy(() -> new ConfigurazioneToken(SEGRETO, Duration.ZERO))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void configurazioneSenzaSegretoUsaUnaChiaveCasualeDiProcesso() {
        MockEnvironment senzaSegreto = new MockEnvironment().withProperty(ConfigurazioneToken.PROPRIETA_SEGRETO,
                "${JWT_SECRET_NON_DEFINITO}");
        ConfigurazioneToken prima = new ConfigurazioneToken(senzaSegreto);
        ConfigurazioneToken seconda = new ConfigurazioneToken(new MockEnvironment());

        assertThat(prima.getChiave()).isNotNull();
        assertThat(prima.getChiave().getEncoded()).isNotEqualTo(seconda.getChiave().getEncoded());
        assertThat(prima.getDurata()).isEqualTo(ConfigurazioneToken.DURATA_PREDEFINITA);
    }

    @Test
    void configurazioneLeggeSegretoEDurataDallAmbiente() {
        MockEnvironment ambiente = new MockEnvironment()
                .withProperty(ConfigurazioneToken.PROPRIETA_SEGRETO, SEGRETO)
                .withProperty(ConfigurazioneToken.PROPRIETA_DURATA, "PT30M");
        ConfigurazioneToken letta = new ConfigurazioneToken(ambiente);

        assertThat(letta.getChiave()).isEqualTo(Keys.hmacShaKeyFor(SEGRETO.getBytes(StandardCharsets.UTF_8)));
        assertThat(letta.getDurata()).isEqualTo(Duration.ofMinutes(30));
    }

    // --- supporto --------------------------------------------------------------------

    private Claims claims(String token) {
        return Jwts.parser().verifyWith(configurazione.getChiave()).build().parseSignedClaims(token).getPayload();
    }

    private UtenteRegistrato utente(String id, String email, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(id);
        utente.setEmail(email);
        utente.setNome("Nome");
        utente.setCognome("Cognome");
        utente.setRuolo(ruolo);
        utente.setPassword(passwordEncoder.encode(PASSWORD));
        return utente;
    }
}
