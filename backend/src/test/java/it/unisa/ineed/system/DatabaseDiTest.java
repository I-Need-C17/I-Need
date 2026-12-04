package it.unisa.ineed.system;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.Objects;

import javax.sql.DataSource;

import org.openqa.selenium.support.ui.FluentWait;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import it.unisa.ineed.dataset.CaricatoreDataset;
import it.unisa.ineed.dataset.CaricatoreDataset.ScriptSetup;
import it.unisa.ineed.dataset.CaricatoreDataset.SuiteTest;

/**
 * Accesso del tester al database di test ineed_test (TCS §2.4–§2.6): ripristino
 * del dataset della suite con gli script versionati della issue #40, query di
 * sola lettura per lo stato finale e revoca temporanea dei permessi di scrittura
 * all'utente applicativo ineed_test per i frame ST2. Usa il superutente del
 * database di test definito in compose.test.yml.
 */
final class DatabaseDiTest {

    /**
     * Permessi revocati nei frame ST2 a livello di sistema (TCS §2.6): le letture
     * restano possibili e il guasto avviene nel salvataggio.
     */
    enum PermessoRevocabile {
        /** TC_GR_1.6. */
        INSERT_RICHIESTA_ABITATIVA("INSERT", "richiesta_abitativa"),
        /** TC_GA_1.5. */
        INSERT_ALLOGGIO("INSERT", "alloggio"),
        /** TC_GM_1.7. */
        INSERT_PROPOSTA_ABBINAMENTO("INSERT", "proposta_abbinamento"),
        /** TC_GM_2.3. */
        UPDATE_PROPOSTA_ABBINAMENTO("UPDATE", "proposta_abbinamento");

        private final String privilegio;
        private final String tabella;

        PermessoRevocabile(String privilegio, String tabella) {
            this.privilegio = privilegio;
            this.tabella = tabella;
        }

        private String revoca() {
            return "REVOKE " + privilegio + " ON " + tabella + " FROM ineed_test";
        }
    }

    private static final String RIPRISTINO_PERMESSI =
            "GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO ineed_test";

    private final DataSource dataSource;
    private final java.nio.file.Path registroRevoche;

    DatabaseDiTest(ConfigurazioneCollaudo configurazione) {
        DriverManagerDataSource sorgente = new DriverManagerDataSource(
                configurazione.urlDatabase(),
                configurazione.utenteAmministratore(),
                configurazione.passwordAmministratore());
        sorgente.setDriverClassName("org.postgresql.Driver");
        this.dataSource = sorgente;
        this.registroRevoche = configurazione.cartellaEvidenze().resolve("ST2-revoche.csv");
    }

    /** Svuota il database e carica il dataset comune e quello della suite (TCS §2.5). */
    void ripristinaSuite(SuiteTest suite) {
        new CaricatoreDataset(dataSource).ripristinaSuite(suite);
    }

    /** Applica uno script di setup di TC_GM_1 (setup_IP2.sql, setup_IP3.sql, setup_HI3.sql). */
    void eseguiSetup(ScriptSetup setup) {
        new CaricatoreDataset(dataSource).eseguiSetup(setup);
    }

    /** Revoca un permesso di scrittura all'utente ineed_test (procedura ST2). */
    void revoca(PermessoRevocabile permesso) {
        esegui(permesso.revoca());
        // ineed_test è proprietario delle tabelle generate da Hibernate: in PostgreSQL il
        // proprietario può perdere i propri privilegi ordinari con REVOKE. Si verifica
        // comunque che la revoca sia effettiva, così il guasto ST2 è dimostrato e non presunto,
        // e l'esito è registrato tra le evidenze (ST2-revoche.csv).
        String proprietario = valore("select tableowner from pg_tables where schemaname = 'public' and tablename = ?",
                permesso.tabella);
        String effettivo = valore("select has_table_privilege('ineed_test', ?, ?)", permesso.tabella,
                permesso.privilegio);
        registraRevoca(permesso, proprietario, effettivo);
        if (!"f".equals(effettivo) && !"false".equals(effettivo)) {
            throw new IllegalStateException("La revoca " + permesso.revoca()
                    + " non ha effetto: ineed_test conserva il privilegio. Il guasto ST2 non sarebbe simulato.");
        }
    }

    private void registraRevoca(PermessoRevocabile permesso, String proprietario, String effettivo) {
        try {
            java.nio.file.Files.createDirectories(registroRevoche.getParent());
            if (!java.nio.file.Files.exists(registroRevoche)) {
                java.nio.file.Files.writeString(registroRevoche,
                        "istante;istruzione;proprietario_tabella;privilegio_dopo_revoca\n");
            }
            java.nio.file.Files.writeString(registroRevoche,
                    java.time.OffsetDateTime.now() + ";" + permesso.revoca() + ";" + proprietario + ";"
                            + effettivo + "\n",
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (java.io.IOException errore) {
            throw new IllegalStateException("Evidenza della revoca non registrata: " + registroRevoche, errore);
        }
    }

    /** Ripristina tutti i permessi di ineed_test sulle tabelle (GRANT dopo la procedura ST2). */
    void ripristinaPermessi() {
        esegui(RIPRISTINO_PERMESSI);
    }

    /** Numero restituito da una query di conteggio di sola lettura. */
    long conta(String query, Object... parametri) {
        String valore = valore(query, parametri);
        return valore == null ? 0 : Long.parseLong(valore);
    }

    /** Primo valore della prima riga di una query di sola lettura, o null se non ci sono righe. */
    String valore(String query, Object... parametri) {
        try (Connection connessione = dataSource.getConnection();
                PreparedStatement istruzione = connessione.prepareStatement(query)) {
            connessione.setReadOnly(true);
            for (int indice = 0; indice < parametri.length; indice++) {
                istruzione.setObject(indice + 1, parametri[indice]);
            }
            try (ResultSet risultato = istruzione.executeQuery()) {
                return risultato.next() ? risultato.getString(1) : null;
            }
        } catch (SQLException errore) {
            throw new IllegalStateException("Query di verifica non riuscita: " + query, errore);
        }
    }

    /** Coppie (prima colonna, seconda colonna) di una query di sola lettura, nell'ordine restituito. */
    java.util.Map<String, String> coppie(String query, Object... parametri) {
        java.util.Map<String, String> risultati = new java.util.LinkedHashMap<>();
        try (Connection connessione = dataSource.getConnection();
                PreparedStatement istruzione = connessione.prepareStatement(query)) {
            connessione.setReadOnly(true);
            for (int indice = 0; indice < parametri.length; indice++) {
                istruzione.setObject(indice + 1, parametri[indice]);
            }
            try (ResultSet risultato = istruzione.executeQuery()) {
                while (risultato.next()) {
                    risultati.put(risultato.getString(1), risultato.getString(2));
                }
            }
        } catch (SQLException errore) {
            throw new IllegalStateException("Query di verifica non riuscita: " + query, errore);
        }
        return risultati;
    }

    /** Attende che il database torni raggiungibile, per esempio dopo il riavvio del container. */
    void attendiDisponibilita(Duration attesaMassima) {
        new FluentWait<>(dataSource)
                .withTimeout(attesaMassima)
                .pollingEvery(Duration.ofSeconds(2))
                .ignoring(IllegalStateException.class)
                .until(sorgente -> Objects.equals(valore("select 1"), "1"));
    }

    private void esegui(String istruzioneSql) {
        try (Connection connessione = dataSource.getConnection();
                Statement istruzione = connessione.createStatement()) {
            istruzione.execute(istruzioneSql);
        } catch (SQLException errore) {
            throw new IllegalStateException("Istruzione non riuscita sul database di test: " + istruzioneSql, errore);
        }
    }
}
