package it.unisa.ineed.health;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.unisa.ineed.autenticazione.AutenticazioneService;
import it.unisa.ineed.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Test tecnico minimo dell'endpoint di health e della configurazione di sicurezza base.
 */
@WebMvcTest(HealthController.class)
@Import(SecurityConfig.class)
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    /** Richiesto da SecurityConfig per il filtro JWT (issue #42); nessun token viene riconosciuto. */
    @MockitoBean
    private AutenticazioneService autenticazioneService;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("ineed-backend"));
    }

    /**
     * Aggiornato con la issue #42: con l'entry point JWT le richieste non
     * autenticate ricevono 401 (prima la configurazione di base rispondeva 403).
     * La verifica resta la stessa: l'endpoint protetto è rifiutato senza token.
     */
    @Test
    void protectedEndpointRejectsUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/v1/protected-check"))
                .andExpect(status().isUnauthorized());
    }
}
