package it.unisa.ineed.proposte;

import jakarta.validation.constraints.NotBlank;

public record RichiestaPropostaDTO(
        @NotBlank String codiceRichiesta,
        @NotBlank String idHost) {
}
