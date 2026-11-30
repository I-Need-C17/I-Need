package it.unisa.ineed.dataset;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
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
 */
public final class CaricatoreDataset {

    /** Password in chiaro di tutti gli account del dataset di test (dato fittizio). */
    public static final String PASSWORD_TEST = "Test.Ineed2027";

    /** Password in chiaro di tutti gli account del dataset dimostrativo (dato fittizio). */
    public static final String PASSWORD_DEMO = "Demo.Ineed2027";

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
}
