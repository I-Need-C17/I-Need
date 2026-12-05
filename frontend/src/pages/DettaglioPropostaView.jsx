import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { NAVIGAZIONE } from '../navigazione.js';
import { messaggioErrore } from '../services/apiClient.js';
import {
  accettaProposta,
  recuperaDettaglioProposta,
  rifiutaProposta,
} from '../services/proposteAbbinamentoService.js';
import { classeBadgeProposta } from '../utils/formattazione.js';

function dataItaliana(data) {
  return data
    ? new Intl.DateTimeFormat('it-IT').format(new Date(`${data}T00:00:00`))
    : 'Non disponibile';
}

function statoProposta(stato) {
  return ({
    IN_ATTESA_RISPOSTA: 'In attesa delle risposte',
    ACCETTATA: 'Accettata',
    RIFIUTATA: 'Rifiutata',
  })[stato] ?? stato;
}

function esitoRisposta(esito) {
  return ({ IN_ATTESA: 'In attesa', ACCETTATA: 'Accettata', RIFIUTATA: 'Rifiutata' })[esito] ?? esito;
}

function nomeRuolo(ruolo) {
  return ruolo === 'HOST' ? 'Host' : ruolo === 'GUEST' ? 'Guest' : ruolo;
}

function riferimentoControparte(ruolo) {
  if (ruolo === 'HOST') return "dell'Host";
  if (ruolo === 'GUEST') return 'del Guest';
  return `di ${nomeRuolo(ruolo)}`;
}

function messaggioErroreRisposta(errore, azione) {
  if (errore?.response?.status === 409) {
    return messaggioErrore(
      errore,
      'La proposta non consente nuove risposte. Torna all’elenco per aggiornare lo stato.'
    );
  }
  if (errore?.response?.status === 500) {
    return messaggioErrore(
      errore,
      `Errore tecnico: impossibile ${azione} la proposta. Riprova più tardi.`
    );
  }
  return messaggioErrore(errore, `Impossibile ${azione} la proposta. Riprova più tardi.`);
}

export default function DettaglioPropostaView() {
  const { codice } = useParams();
  const { utente } = useAutenticazione();
  const naviga = useNavigate();
  const [dettaglio, setDettaglio] = useState(null);
  const [riepilogoConvivenza, setRiepilogoConvivenza] = useState(null);
  const [caricamento, setCaricamento] = useState(true);
  const [operazione, setOperazione] = useState('');
  const [errore, setErrore] = useState('');
  const [messaggio, setMessaggio] = useState('');
  const [confermaRifiuto, setConfermaRifiuto] = useState(false);
  const dialogoRifiutoRef = useRef(null);
  const percorsoElenco = `${NAVIGAZIONE[utente?.ruolo]?.home ?? ''}/proposte`;

  useEffect(() => {
    if (!confermaRifiuto) {
      return undefined;
    }
    dialogoRifiutoRef.current?.focus();
    const gestisciEscape = (evento) => {
      if (evento.key === 'Escape' && !operazione) {
        setConfermaRifiuto(false);
      }
    };
    window.addEventListener('keydown', gestisciEscape);
    return () => window.removeEventListener('keydown', gestisciEscape);
  }, [confermaRifiuto, operazione]);

  useEffect(() => {
    let attivo = true;
    recuperaDettaglioProposta(codice)
      .then((risultato) => {
        if (attivo) setDettaglio(risultato);
      })
      .catch((eccezione) => {
        if (attivo) {
          setErrore(messaggioErrore(
            eccezione,
            'Impossibile caricare il dettaglio della proposta. Riprova più tardi.'
          ));
        }
      })
      .finally(() => {
        if (attivo) setCaricamento(false);
      });
    return () => {
      attivo = false;
    };
  }, [codice]);

  async function gestisciAccettazione() {
    setErrore('');
    setMessaggio('');
    setOperazione('accetta');
    try {
      const esito = await accettaProposta(codice);
      setDettaglio(esito.dettaglio);
      setRiepilogoConvivenza(esito.riepilogoConvivenza ?? null);
      setMessaggio(esito.convivenzaAttivata
        ? 'Proposta di abbinamento accettata con successo. Entrambi i conviventi hanno accettato la proposta e la convivenza è stata attivata.'
        : 'Accettazione registrata. È ancora necessaria la risposta dell’altra parte.');
    } catch (eccezione) {
      setErrore(messaggioErroreRisposta(eccezione, 'registrare l’accettazione'));
    } finally {
      setOperazione('');
    }
  }

  async function gestisciRifiuto() {
    setErrore('');
    setMessaggio('');
    setOperazione('rifiuta');
    try {
      const esito = await rifiutaProposta(codice);
      setConfermaRifiuto(false);
      naviga(percorsoElenco, {
        state: {
          messaggio: utente?.ruolo === 'GUEST'
            ? 'Proposta di abbinamento rifiutata con successo. La tua richiesta abitativa è nuovamente disponibile per futuri abbinamenti.'
            : `Hai rifiutato la proposta di abbinamento ricevuta da ${nome} (${nomeRuolo(dettaglio.controparte.ruolo)}).`,
        },
      });
    } catch (eccezione) {
      setErrore(messaggioErroreRisposta(eccezione, 'registrare il rifiuto'));
    } finally {
      setOperazione('');
    }
  }

  const proposta = dettaglio?.proposta;
  const nome = dettaglio?.controparte
    ? `${dettaglio.controparte.nome} ${dettaglio.controparte.cognome}`
    : '';

  return (
    <>
      <div className="ineed-page-header">
        <h1 className="ineed-page-title">Dettaglio proposta di abbinamento</h1>
      </div>
      <span className="visually-hidden" data-uc="UC_GM_2" aria-hidden="true">UC_GM_2</span>
      {errore && <AreaMessaggi tipo="errore" testo={errore} />}
      {messaggio && <AreaMessaggi tipo="successo" testo={messaggio} />}
      {caricamento ? (
        <Caricamento testo="Caricamento del dettaglio della proposta…" />
      ) : dettaglio && (
        <>
          <section className="ineed-card p-4 mb-4" aria-label="Informazioni sulla proposta">
            <div className="pb-2 mb-3 border-bottom">
              <h2 className="h5 fw-bold mb-0">Informazioni sulla proposta</h2>
            </div>
            <dl className="ineed-dl">
              <dt>Codice proposta</dt>
              <dd className="fw-semibold ineed-tabular">{proposta.codice}</dd>
              <dt>Richiesta abitativa</dt>
              <dd className="ineed-tabular">{proposta.codiceRichiesta}</dd>
              <dt>Stato</dt>
              <dd>
                <span className={`ineed-badge ${classeBadgeProposta(proposta.stato)}`}>
                  {statoProposta(proposta.stato)}
                </span>
              </dd>
              <dt>Risposta Host</dt>
              <dd>
                <span className={`ineed-badge ${classeBadgeProposta(proposta.esitoHost)}`}>
                  {esitoRisposta(proposta.esitoHost)}
                </span>
              </dd>
              <dt>Risposta Guest</dt>
              <dd>
                <span className={`ineed-badge ${classeBadgeProposta(proposta.esitoGuest)}`}>
                  {esitoRisposta(proposta.esitoGuest)}
                </span>
              </dd>
              <dt>Periodo di permanenza</dt>
              <dd className="ineed-tabular">
                Dal {dataItaliana(dettaglio.dataInizio)} al {dataItaliana(dettaglio.dataFine)}
              </dd>
            </dl>
          </section>
          <div className="row g-4 mb-4">
            <div className="col-lg-6">
              <section className="ineed-card p-4 h-100" aria-label={`Informazioni su ${nomeRuolo(dettaglio.controparte.ruolo)}`}>
                <h2 className="h5 fw-bold pb-2 mb-3 border-bottom">
                  Informazioni sul{dettaglio.controparte.ruolo === 'HOST' ? 'l’Host' : ' Guest'}
                </h2>
                <p className="fw-semibold mb-1">{nome}</p>
                <p className="text-muted small mb-3">Ruolo: {nomeRuolo(dettaglio.controparte.ruolo)}</p>
                <h3 className="h6 fw-semibold mb-2">Preferenze</h3>
                {dettaglio.preferenze.length === 0 ? (
                  <p className="mb-0 text-muted">Non sono disponibili preferenze a risposta chiusa.</p>
                ) : (
                  <dl className="ineed-dl">
                    {dettaglio.preferenze.map((preferenza) => (
                      <div style={{ display: 'contents' }} key={preferenza.idDomanda}>
                        <dt>{preferenza.testoDomanda}</dt>
                        <dd>{preferenza.valore}</dd>
                      </div>
                    ))}
                  </dl>
                )}
              </section>
            </div>
            <div className="col-lg-6">
              <section className="ineed-card p-4 h-100" aria-label="Dettagli dell’alloggio">
                <h2 className="h5 fw-bold pb-2 mb-3 border-bottom">Dettagli dell’alloggio</h2>
                <dl className="ineed-dl">
                  <dt>Tipologia</dt>
                  <dd>{dettaglio.alloggio.tipologia}</dd>
                  <dt>Indirizzo</dt>
                  <dd>{dettaglio.alloggio.indirizzo}</dd>
                  <dt>Area</dt>
                  <dd>{dettaglio.alloggio.citta}, {dettaglio.alloggio.zona}</dd>
                  <dt>Disponibilità</dt>
                  <dd className="ineed-tabular">
                    Disponibile dal {dataItaliana(dettaglio.alloggio.dataInizioDisponibilita)} al{' '}
                    {dataItaliana(dettaglio.alloggio.dataFineDisponibilita)}
                  </dd>
                </dl>
              </section>
            </div>
          </div>
          {riepilogoConvivenza && (
            <section className="ineed-alert alert-success flex-column align-items-stretch mb-4" aria-label="Riepilogo convivenza attivata">
              <h2 className="h5 fw-bold mb-2">Convivenza attivata</h2>
              <p className="mb-1 ineed-tabular">Codice: {riepilogoConvivenza.codice}</p>
              <p className="mb-1">Stato: {riepilogoConvivenza.stato}</p>
              <p className="mb-0 ineed-tabular">
                Periodo: dal {dataItaliana(riepilogoConvivenza.dataInizio)} al{' '}
                {dataItaliana(riepilogoConvivenza.dataFinePrevista)}
              </p>
            </section>
          )}
          {confermaRifiuto && (
            <section
              ref={dialogoRifiutoRef}
              tabIndex={-1}
              className="alert ineed-alert alert-warning flex-column align-items-stretch mb-4"
              role="dialog"
              aria-labelledby="titolo-conferma-rifiuto"
            >
              <h2 id="titolo-conferma-rifiuto" className="h5 fw-bold mb-1">Conferma rifiuto proposta</h2>
              <p className="mb-2">
                Sei sicuro di voler rifiutare la proposta {proposta.codice}{' '}
                {riferimentoControparte(dettaglio.controparte.ruolo)} {nome}?
              </p>
              <div className="d-flex flex-wrap gap-2">
                <button
                  type="button"
                  className="btn btn-danger"
                  disabled={Boolean(operazione)}
                  onClick={gestisciRifiuto}
                >
                  Conferma
                </button>
                <button
                  type="button"
                  className="btn btn-outline-secondary"
                  disabled={Boolean(operazione)}
                  onClick={() => setConfermaRifiuto(false)}
                >
                  Annulla
                </button>
              </div>
            </section>
          )}
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mt-4">
            <Link className="btn btn-outline-secondary" to={percorsoElenco}>
              Torna all’elenco
            </Link>
            {dettaglio.puoRispondere && !confermaRifiuto && (
              <div className="d-flex flex-wrap gap-2">
                <button
                  type="button"
                  className="btn btn-outline-danger"
                  disabled={Boolean(operazione)}
                  onClick={() => {
                    setErrore('');
                    setConfermaRifiuto(true);
                  }}
                >
                  Rifiuta proposta
                </button>
                <button
                  type="button"
                  className="btn btn-primary"
                  disabled={Boolean(operazione)}
                  onClick={gestisciAccettazione}
                >
                  {operazione === 'accetta' ? 'Registrazione in corso…' : 'Accetta proposta'}
                </button>
              </div>
            )}
          </div>
        </>
      )}
    </>
  );
}
