package it.unisa.ineed.persistence.entity;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "richiesta_abitativa")
public class RichiestaAbitativa {

    @Id
    private String codice;

    private LocalDate dataInizioPermanenza;

    private LocalDate dataFinePermanenza;

    @Enumerated(EnumType.STRING)
    private StatoRichiesta stato;

    @ManyToOne(optional = false)
    @JoinColumn(name = "guest_id", nullable = false)
    private UtenteRegistrato guest;

    @ManyToOne(optional = false)
    @JoinColumn(name = "area_geografica_id", nullable = false)
    private AreaGeografica areaGeografica;

    public RichiestaAbitativa() {
    }

    public RichiestaAbitativa(UtenteRegistrato guest, AreaGeografica area, LocalDate dataInizio, LocalDate dataFine) {
        this.guest = guest;
        this.areaGeografica = area;
        this.dataInizioPermanenza = dataInizio;
        this.dataFinePermanenza = dataFine;
    }

    public String getCodice() {
        return codice;
    }

    public void setCodice(String codice) {
        this.codice = codice;
    }

    public LocalDate getDataInizioPermanenza() {
        return dataInizioPermanenza;
    }

    public void setDataInizioPermanenza(LocalDate dataInizioPermanenza) {
        this.dataInizioPermanenza = dataInizioPermanenza;
    }

    public LocalDate getDataFinePermanenza() {
        return dataFinePermanenza;
    }

    public void setDataFinePermanenza(LocalDate dataFinePermanenza) {
        this.dataFinePermanenza = dataFinePermanenza;
    }

    public StatoRichiesta getStato() {
        return stato;
    }

    public void setStato(StatoRichiesta stato) {
        this.stato = stato;
    }

    public UtenteRegistrato getGuest() {
        return guest;
    }

    public void setGuest(UtenteRegistrato guest) {
        this.guest = guest;
    }

    public AreaGeografica getAreaGeografica() {
        return areaGeografica;
    }

    public void setAreaGeografica(AreaGeografica areaGeografica) {
        this.areaGeografica = areaGeografica;
    }
}
