package it.unisa.ineed.dataset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Test di unità del controllo che impedisce a {@link CaricatoreDataset} di
 * svuotare un database di sviluppo o dimostrativo. Non richiede PostgreSQL.
 */
class CaricatoreDatasetTest {

    @AfterEach
    void ripulisciProprieta() {
        System.clearProperty(CaricatoreDataset.PROPRIETA_DB_AMMESSI);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ineed_test", "test", "ineed-test-2", "TEST_ci", "ineed_test_locale"})
    void ammetteIDatabaseDiTest(String nome) {
        assertThat(CaricatoreDataset.databaseAmmesso(nome, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ineed", "ineed_dev", "postgres", "contest", "testimonianze", "ineed_tests", " "})
    void rifiutaIDatabaseDiSviluppoODimostrativi(String nome) {
        assertThat(CaricatoreDataset.databaseAmmesso(nome, null)).isFalse();
    }

    @Test
    void rifiutaNomeAssente() {
        assertThat(CaricatoreDataset.databaseAmmesso(null, "ineed")).isFalse();
    }

    @Test
    void ammetteSoloINomiElencatiEsplicitamente() {
        assertThat(CaricatoreDataset.databaseAmmesso("ineed_ci", "altro, ineed_ci")).isTrue();
        assertThat(CaricatoreDataset.databaseAmmesso("ineed", "altro, ineed_ci")).isFalse();
        assertThat(CaricatoreDataset.databaseAmmesso("ineed", "")).isFalse();
    }

    @Test
    void nonEsegueScriptSulDatabaseDiSviluppo() throws SQLException {
        DataSource dataSource = dataSourceCollegatoA("ineed");
        CaricatoreDataset caricatore = new CaricatoreDataset(dataSource);

        assertThatThrownBy(() -> caricatore.ripristinaSuite(CaricatoreDataset.SuiteTest.TC_GR_1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("'ineed'");
        assertThatThrownBy(caricatore::svuota).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(caricatore::caricaDatasetDimostrativo).isInstanceOf(IllegalStateException.class);

        Connection connessione = dataSource.getConnection();
        verify(connessione, never()).setAutoCommit(anyBoolean());
        verify(connessione, never()).commit();
    }

    @Test
    void laProprietaDiSistemaAmmetteUnDatabaseConNomeDiverso() throws SQLException {
        System.setProperty(CaricatoreDataset.PROPRIETA_DB_AMMESSI, "ineed_ci");
        Connection connessione = connessioneA("ineed_ci");

        CaricatoreDataset.verificaDatabaseDiTest(connessione);

        verify(connessione, never()).setAutoCommit(anyBoolean());
    }

    private static DataSource dataSourceCollegatoA(String nomeDatabase) throws SQLException {
        Connection connessione = connessioneA(nomeDatabase);
        DataSource dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenReturn(connessione);
        return dataSource;
    }

    private static Connection connessioneA(String nomeDatabase) throws SQLException {
        ResultSet risultato = mock(ResultSet.class);
        when(risultato.next()).thenReturn(true);
        when(risultato.getString(1)).thenReturn(nomeDatabase);
        Statement istruzione = mock(Statement.class);
        when(istruzione.executeQuery(anyString())).thenReturn(risultato);
        Connection connessione = mock(Connection.class);
        when(connessione.createStatement()).thenReturn(istruzione);
        return connessione;
    }
}
