package it.unisa.ineed.abitazione;

import it.unisa.ineed.persistence.entity.AreaGeografica;

public record AreaGeograficaDTO(String idArea, String citta, String zona) {

    public static AreaGeograficaDTO da(AreaGeografica area) {
        return new AreaGeograficaDTO(area.getIdArea(), area.getCitta(), area.getZona());
    }
}
