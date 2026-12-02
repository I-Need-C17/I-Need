package it.unisa.ineed.matching;

import java.util.List;

public record GraduatoriaHostDTO(
        RichiestaAttivaOperatorDTO richiesta,
        List<HostGraduatoriaDTO> hostIdonei) {
}
