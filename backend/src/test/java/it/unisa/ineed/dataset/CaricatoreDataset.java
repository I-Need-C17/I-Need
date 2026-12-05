package it.unisa.ineed.dataset;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Objects;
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
 *
 * <p>Anche su un database di test, le operazioni sul dataset di test
 * ({@link #ripristinaSuite}, {@link #eseguiSetup}, {@link #svuota}) sono
 * rifiutate se il database contiene account del dataset dimostrativo
 * ({@code U-DEMO-*}), come fa lo script {@code carica-dataset.sh}: i dati
 * dimostrativi si sostituiscono solo con {@link #caricaDatasetDimostrativo} e
 * si cancellano solo con {@link #rimuoviDatasetDimostrativo}, entrambe
 * operazioni esplicite.</p>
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

    /**
     * Indica se il nome contiene {@code test} come segmento autonomo delimitato da
     * inizio/fine stringa, underscore o trattino, senza backtracking superlineare.
     */
    private static boolean isNomeDbDiTest(String nome) {
        if (nome == null || nome.isBlank()
                || nome.chars().anyMatch(c -> c == '\n' || c == '\r'
                    || c == 0x85 || c == 0x2028 || c == 0x2029)) {
            return false;
        }
        for (String segmento : nome.split("[_-]", -1)) {
            if (segmento.matches("[tT][eE][sS][tT]")) {
                return true;
            }
        }
        return false;
    }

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

    /** Account del dataset dimostrativo presenti nel database. */
    private static final String CONTA_ACCOUNT_DIMOSTRATIVI =
            "select count(*) from utente_registrato where id_utente like 'U-DEMO-%'";

    private final DataSource dataSource;

    public CaricatoreDataset(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    /**
     * Svuota il database e carica il dataset comune più quello della suite indicata.
     * Rifiutato se il database contiene dati dimostrativi.
     */
    public void ripristinaSuite(SuiteTest suite) {
        Objects.requireNonNull(suite, "suite");
        esegui(false, PERCORSO_TEST + "00_reset.sql", PERCORSO_TEST + "01_dataset_comune.sql", suite.script());
    }

    /**
     * Applica uno script di setup al dataset già caricato (di norma quello di TC_GM_1).
     * Rifiutato se il database contiene dati dimostrativi.
     */
    public void eseguiSetup(ScriptSetup setup) {
        Objects.requireNonNull(setup, "setup");
        esegui(false, setup.script());
    }

    /**
     * Svuota il database di test e carica il dataset dimostrativo: operazione
     * esplicita, usata per verificare il dataset dimostrativo su un database di test.
     */
    public void caricaDatasetDimostrativo() {
        esegui(true, PERCORSO_DEMO + "00_reset.sql", PERCORSO_DEMO + "01_dataset_dimostrativo.sql");
    }

    /** Svuota tutte le tabelle delle entity. Rifiutato se il database contiene dati dimostrativi. */
    public void svuota() {
        esegui(false, PERCORSO_TEST + "00_reset.sql");
    }

    /**
     * Svuota tutte le tabelle delle entity anche se contengono dati dimostrativi:
     * operazione esplicita, per ripulire il database di test dopo la verifica del
     * dataset dimostrativo.
     */
    public void rimuoviDatasetDimostrativo() {
        esegui(true, PERCORSO_TEST + "00_reset.sql");
    }

    /** Esegue gli script indicati con tutte le protezioni sul dataset di test. */
    void esegui(String... percorsiClasspath) {
        esegui(false, percorsiClasspath);
    }

    private void esegui(boolean ammettiDatiDimostrativi, String... percorsiClasspath) {
        try (Connection connessione = dataSource.getConnection()) {
            verificaDatabaseDiTest(connessione);
            if (!ammettiDatiDimostrativi) {
                verificaAssenzaDatiDimostrativi(connessione);
            }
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

    /** Rifiuta l'operazione se il database contiene account del dataset dimostrativo. */
    static void verificaAssenzaDatiDimostrativi(Connection connessione) throws SQLException {
        long dimostrativi;
        try (Statement istruzione = connessione.createStatement();
                ResultSet risultato = istruzione.executeQuery(CONTA_ACCOUNT_DIMOSTRATIVI)) {
            dimostrativi = risultato.next() ? risultato.getLong(1) : 0L;
        }
        if (dimostrativi > 0) {
            throw new IllegalStateException("Operazione sul dataset di test rifiutata: il database contiene "
                    + dimostrativi + " account del dataset dimostrativo (U-DEMO-*), che verrebbero cancellati."
                    + " Per rimuoverli in modo esplicito usare rimuoviDatasetDimostrativo().");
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
        if (isNomeDbDiTest(nomeDatabase)) {
            return true;
        }
        return ammessi != null && Arrays.stream(ammessi.split(","))
                .map(String::trim)
                .anyMatch(nomeDatabase::equals);
    }
}
