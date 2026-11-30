package it.unisa.ineed.persistence.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "alloggio")
public class Alloggio {

    @Id
    private String codice;

    private String indirizzo;

    private String tipologia;

    private LocalDate dataInizioDisponibilita;

    private LocalDate dataFineDisponibilita;

    @Enumerated(EnumType.STRING)
    private StatoAlloggio stato;

    @OneToOne(optional = false)
    @JoinColumn(name = "host_id", nullable = false, unique = true)
    private UtenteRegistrato host;

    @ManyToOne(optional = false)
    @JoinColumn(name = "area_geografica_id", nullable = false)
    private AreaGeografica areaGeografica;

    public Alloggio() {
    }

    public String getCodice() {
        return codice;
    }

    public void setCodice(String codice) {
        this.codice = codice;
    }

    public String getIndirizzo() {
        return indirizzo;
    }

    public void setIndirizzo(String indirizzo) {
        this.indirizzo = indirizzo;
    }

    public String getTipologia() {
        return tipologia;
    }

    public void setTipologia(String tipologia) {
        this.tipologia = tipologia;
    }

    public LocalDate getDataInizioDisponibilita() {
        return dataInizioDisponibilita;
    }

    public void setDataInizioDisponibilita(LocalDate dataInizioDisponibilita) {
        this.dataInizioDisponibilita = dataInizioDisponibilita;
    }

    public LocalDate getDataFineDisponibilita() {
        return dataFineDisponibilita;
    }

    public void setDataFineDisponibilita(LocalDate dataFineDisponibilita) {
        this.dataFineDisponibilita = dataFineDisponibilita;
    }

    public StatoAlloggio getStato() {
        return stato;
    }

    public void setStato(StatoAlloggio stato) {
        this.stato = stato;
    }

    public UtenteRegistrato getHost() {
        return host;
    }

    public void setHost(UtenteRegistrato host) {
        this.host = host;
    }

    public AreaGeografica getAreaGeografica() {
        return areaGeografica;
    }

    public void setAreaGeografica(AreaGeografica areaGeografica) {
        this.areaGeografica = areaGeografica;
    }
}
