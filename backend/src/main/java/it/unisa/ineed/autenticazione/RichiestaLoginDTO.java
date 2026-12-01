package it.unisa.ineed.autenticazione;

import jakarta.validation.constraints.NotBlank;

/** Corpo della richiesta di login (RF_GU_3): credenziali di un account preconfigurato. */
public record RichiestaLoginDTO(
        @NotBlank(message = "Inserire l'email.") String email,
        @NotBlank(message = "Inserire la password.") String password) {
}
