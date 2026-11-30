package it.unisa.ineed.persistence.entity;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "convivenza")
public class Convivenza {

    @Id
    private String codice;

    private LocalDate dataInizio;

    private LocalDate dataFinePrevista;

    @Enumerated(EnumType.STRING)
    private StatoConvivenza stato;

    @OneToOne(optional = false)
    @JoinColumn(name = "proposta_id", nullable = false, unique = true)
    private PropostaAbbinamento proposta;

    @ManyToOne(optional = false)
    @JoinColumn(name = "host_id", nullable = false)
    private UtenteRegistrato host;

    @ManyToOne(optional = false)
    @JoinColumn(name = "guest_id", nullable = false)
    private UtenteRegistrato guest;

    @ManyToOne(optional = false)
    @JoinColumn(name = "alloggio_id", nullable = false)
    private Alloggio alloggio;

    public Convivenza() {
    }

    public Convivenza(PropostaAbbinamento proposta, StatoConvivenza stato) {
        this.proposta = proposta;
        this.stato = stato;
    }

    public String getCodice() {
        return codice;
    }

    public void setCodice(String codice) {
        this.codice = codice;
    }

    public LocalDate getDataInizio() {
        return dataInizio;
    }

    public void setDataInizio(LocalDate dataInizio) {
        this.dataInizio = dataInizio;
    }

    public LocalDate getDataFinePrevista() {
        return dataFinePrevista;
    }

    public void setDataFinePrevista(LocalDate dataFinePrevista) {
        this.dataFinePrevista = dataFinePrevista;
    }

    public StatoConvivenza getStato() {
        return stato;
    }

    public void setStato(StatoConvivenza stato) {
        this.stato = stato;
    }

    public PropostaAbbinamento getProposta() {
        return proposta;
    }

    public void setProposta(PropostaAbbinamento proposta) {
        this.proposta = proposta;
    }

    public UtenteRegistrato getHost() {
        return host;
    }

    public void setHost(UtenteRegistrato host) {
        this.host = host;
    }

    public UtenteRegistrato getGuest() {
        return guest;
    }

    public void setGuest(UtenteRegistrato guest) {
        this.guest = guest;
    }

    public Alloggio getAlloggio() {
        return alloggio;
    }

    public void setAlloggio(Alloggio alloggio) {
        this.alloggio = alloggio;
    }
}
