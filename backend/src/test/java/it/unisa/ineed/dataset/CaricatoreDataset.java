package it.unisa.ineed.dataset;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Objects;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

/**
 * Helper di test per popolare e ripristinare il database con i dataset
 * versionati (TCS §2.4-2.5, Test Plan §6.5).
 *
 * <p>Ogni operazione esegue gli script SQL in un'unica transazione: se uno
 * script fallisce non resta alcun popolamento parziale. Gli script presuppongono
 * lo schema generato da Hibernate a partire dalle entity
 * (spring.jpa.hibernate.ddl-auto=update nei test).</p>
 *
 * <ul>
 *   <li>dataset di test: {@code src/test/resources/dataset/test/};</li>
 *   <li>dataset dimostrativo: {@code src/main/resources/dataset/demo/}.</li>
 * </ul>
 *
 * <p>Tutte le operazioni svuotano o modificano le tabelle. Per non cancellare
 * per errore i dati di sviluppo o dimostrativi, prima di eseguire qualsiasi
 * script l'helper legge il nome del database collegato e prosegue solo se è un
 * database di test: il nome contiene la parola {@code test} come segmento
 * separato da {@code _} o {@code -} (es. {@code ineed_test}), oppure è elencato
 * esplicitamente nella proprietà di sistema {@code ineed.dataset.db-ammessi} o
 * nella variabile d'ambiente {@code INEED_DATASET_DB_AMMESSI} (nomi separati da
 * virgola). Altrimenti l'operazione è rifiutata senza toccare i dati.</p>
 */
public final class CaricatoreDataset {

    /** Password in chiaro di tutti gli account del dataset di test (dato fittizio). */
    public static final String PASSWORD_TEST = "Test.Ineed2027";

    /** Password in chiaro di tutti gli account del dataset dimostrativo (dato fittizio). */
    public static final String PASSWORD_DEMO = "Demo.Ineed2027";

    /** Proprietà di sistema con i nomi di database ammessi oltre a quelli di test. */
    static final String PROPRIETA_DB_AMMESSI = "ineed.dataset.db-ammessi";

    /** Variabile d'ambiente con i nomi di database ammessi oltre a quelli di test. */
    static final String VARIABILE_DB_AMMESSI = "INEED_DATASET_DB_AMMESSI";

    private static final Pattern NOME_DB_DI_TEST = Pattern.compile("(?i)(^|.*[_-])test([_-].*|$)");

    static final String PERCORSO_TEST = "dataset/test/";
    static final String PERCORSO_DEMO = "dataset/demo/";

    /** Suite della TCS, ciascuna con le proprie condizioni iniziali (TCS §2.5). */
    public enum SuiteTest {
        TC_GR_1,
        TC_GA_1,
        TC_GM_1,
        TC_GM_2,
        TC_GC_1;

        String script() {
            return PERCORSO_TEST + "suite/" + name() + ".sql";
        }
    }

    /** Script di setup richiesti da singoli test case di TC_GM_1 (setup_IP2.sql, setup_IP3.sql, setup_HI3.sql). */
    public enum ScriptSetup {
        IP2,
        IP3,
        HI3;

        String script() {
            return PERCORSO_TEST + "setup/setup_" + name() + ".sql";
        }
    }

    private final DataSource dataSource;

    public CaricatoreDataset(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    /** Svuota il database e carica il dataset comune più quello della suite indicata. */
    public void ripristinaSuite(SuiteTest suite) {
        Objects.requireNonNull(suite, "suite");
        esegui(PERCORSO_TEST + "00_reset.sql", PERCORSO_TEST + "01_dataset_comune.sql", suite.script());
    }

    /** Applica uno script di setup al dataset già caricato (di norma quello di TC_GM_1). */
    public void eseguiSetup(ScriptSetup setup) {
        Objects.requireNonNull(setup, "setup");
        esegui(setup.script());
    }

    /** Svuota il database e carica il dataset dimostrativo. */
    public void caricaDatasetDimostrativo() {
        esegui(PERCORSO_DEMO + "00_reset.sql", PERCORSO_DEMO + "01_dataset_dimostrativo.sql");
    }

    /** Svuota tutte le tabelle delle entity. */
    public void svuota() {
        esegui(PERCORSO_TEST + "00_reset.sql");
    }

    void esegui(String... percorsiClasspath) {
        try (Connection connessione = dataSource.getConnection()) {
            verificaDatabaseDiTest(connessione);
            boolean autoCommit = connessione.getAutoCommit();
            connessione.setAutoCommit(false);
            try {
                for (String percorso : percorsiClasspath) {
                    ScriptUtils.executeSqlScript(connessione,
                            new EncodedResource(new ClassPathResource(percorso), StandardCharsets.UTF_8));
                }
                connessione.commit();
            } catch (RuntimeException | SQLException e) {
                connessione.rollback();
                throw e;
            } finally {
                connessione.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Caricamento del dataset non riuscito", e);
        }
    }

    /** Rifiuta l'operazione se la connessione non punta a un database di test. */
    static void verificaDatabaseDiTest(Connection connessione) throws SQLException {
        String nome;
        try (Statement istruzione = connessione.createStatement();
                ResultSet risultato = istruzione.executeQuery("select current_database()")) {
            nome = risultato.next() ? risultato.getString(1) : null;
        }
        String ammessi = System.getProperty(PROPRIETA_DB_AMMESSI, System.getenv(VARIABILE_DB_AMMESSI));
        if (!databaseAmmesso(nome, ammessi)) {
            throw new IllegalStateException("Operazione sul dataset rifiutata: il database '" + nome
                    + "' non è un database di test. Usare un database il cui nome contiene il segmento 'test'"
                    + " (es. ineed_test) oppure elencarlo in " + VARIABILE_DB_AMMESSI + ".");
        }
    }

    /**
     * Indica se il database può essere svuotato dall'helper: nome di test
     * (segmento {@code test}) oppure presente nell'elenco esplicito {@code ammessi}.
     */
    static boolean databaseAmmesso(String nomeDatabase, String ammessi) {
        if (nomeDatabase == null || nomeDatabase.isBlank()) {
            return false;
        }
        if (NOME_DB_DI_TEST.matcher(nomeDatabase).matches()) {
            return true;
        }
        return ammessi != null && Arrays.stream(ammessi.split(","))
                .map(String::trim)
                .anyMatch(nomeDatabase::equals);
    }
}
