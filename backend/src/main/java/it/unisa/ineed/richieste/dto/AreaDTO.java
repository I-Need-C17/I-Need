package it.unisa.ineed.richieste.dto;

import it.unisa.ineed.persistence.entity.AreaGeografica;

public record AreaDTO(String id, String citta, String zona) {

    public static AreaDTO da(AreaGeografica area) {
        return new AreaDTO(area.getIdArea(), area.getCitta(), area.getZona());
    }
}
