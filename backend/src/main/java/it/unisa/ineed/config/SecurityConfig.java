package it.unisa.ineed.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.fasterxml.jackson.databind.ObjectMapper;

import it.unisa.ineed.autenticazione.AutenticazioneService;
import it.unisa.ineed.autenticazione.FiltroAutenticazioneJwt;

/**
 * Configurazione di Spring Security (SDD §3.3, DG_2, RNF_A_1): autenticazione
 * stateless con JWT nell'header Authorization.
 *
 * <ul>
 *   <li>pubblici: health e {@code POST /api/v1/auth/login};</li>
 *   <li>tutti gli altri endpoint richiedono un token valido (401 altrimenti);</li>
 *   <li>il controllo per ruolo si dichiara sui Control dei singoli UC con
 *       {@code @PreAuthorize("hasRole('GUEST')")}, {@code 'HOST'} o
 *       {@code 'OPERATOR'} (403 se il ruolo non coincide).</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * CSRF resta disabilitato perché questa API è stateless e autentica le
     * richieste solo tramite JWT esplicitamente inviati nell'header
     * {@code Authorization: Bearer}; non usa cookie di autenticazione né
     * sessioni HTTP che il browser allegherebbe automaticamente a richieste
     * cross-site.
     */
    @SuppressWarnings("java:S4502")
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AutenticazioneService autenticazioneService,
            ObjectMapper objectMapper) throws Exception {
        GestoreRisposteSicurezza risposte = new GestoreRisposteSicurezza(objectMapper);
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/health", "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(eccezioni -> eccezioni
                        .authenticationEntryPoint(risposte)
                        .accessDeniedHandler(risposte))
                .addFilterBefore(new FiltroAutenticazioneJwt(autenticazioneService),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
