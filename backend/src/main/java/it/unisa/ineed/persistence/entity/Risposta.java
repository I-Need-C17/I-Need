package it.unisa.ineed.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "risposta")
public class Risposta {

    @Id
    private String idRisposta;

    private String valore;

    @ManyToOne(optional = false)
    @JoinColumn(name = "convivente_id", nullable = false)
    private UtenteRegistrato convivente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "domanda_id", nullable = false)
    private Domanda domanda;

    public Risposta() {
    }

    public String getIdRisposta() {
        return idRisposta;
    }

    public void setIdRisposta(String idRisposta) {
        this.idRisposta = idRisposta;
    }

    public String getValore() {
        return valore;
    }

    public void setValore(String valore) {
        this.valore = valore;
    }

    public UtenteRegistrato getConvivente() {
        return convivente;
    }

    public void setConvivente(UtenteRegistrato convivente) {
        this.convivente = convivente;
    }

    public Domanda getDomanda() {
        return domanda;
    }

    public void setDomanda(Domanda domanda) {
        this.domanda = domanda;
    }
}
