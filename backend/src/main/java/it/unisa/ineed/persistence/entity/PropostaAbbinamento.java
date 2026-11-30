package it.unisa.ineed.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "proposta_abbinamento")
public class PropostaAbbinamento {

    @Id
    private String codice;

    @Enumerated(EnumType.STRING)
    private StatoProposta stato;

    @Enumerated(EnumType.STRING)
    private EsitoRisposta esitoHost;

    @Enumerated(EnumType.STRING)
    private EsitoRisposta esitoGuest;

    @ManyToOne(optional = false)
    @JoinColumn(name = "host_id", nullable = false)
    private UtenteRegistrato host;

    @ManyToOne(optional = false)
    @JoinColumn(name = "richiesta_id", nullable = false)
    private RichiestaAbitativa richiesta;

    @ManyToOne(optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private UtenteRegistrato operator;

    public PropostaAbbinamento() {
    }

    public PropostaAbbinamento(UtenteRegistrato host, RichiestaAbitativa richiesta, UtenteRegistrato operator) {
        this.host = host;
        this.richiesta = richiesta;
        this.operator = operator;
    }

    public String getCodice() {
        return codice;
    }

    public void setCodice(String codice) {
        this.codice = codice;
    }

    public StatoProposta getStato() {
        return stato;
    }

    public void setStato(StatoProposta stato) {
        this.stato = stato;
    }

    public EsitoRisposta getEsitoHost() {
        return esitoHost;
    }

    public void setEsitoHost(EsitoRisposta esitoHost) {
        this.esitoHost = esitoHost;
    }

    public EsitoRisposta getEsitoGuest() {
        return esitoGuest;
    }

    public void setEsitoGuest(EsitoRisposta esitoGuest) {
        this.esitoGuest = esitoGuest;
    }

    public UtenteRegistrato getHost() {
        return host;
    }

    public void setHost(UtenteRegistrato host) {
        this.host = host;
    }

    public RichiestaAbitativa getRichiesta() {
        return richiesta;
    }

    public void setRichiesta(RichiestaAbitativa richiesta) {
        this.richiesta = richiesta;
    }

    public UtenteRegistrato getOperator() {
        return operator;
    }

    public void setOperator(UtenteRegistrato operator) {
        this.operator = operator;
    }
}
