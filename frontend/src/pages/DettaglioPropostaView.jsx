import { useEffect, useState } from 'react';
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
  const percorsoElenco = `${NAVIGAZIONE[utente?.ruolo]?.home ?? ''}/proposte`;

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
      <h1 className="fw-bold mb-4">Dettaglio proposta di abbinamento</h1>
      <span className="visually-hidden" data-uc="UC_GM_2">UC_GM_2</span>
      {errore && <AreaMessaggi tipo="errore" testo={errore} />}
      {messaggio && <AreaMessaggi tipo="successo" testo={messaggio} />}
      {caricamento ? (
        <Caricamento testo="Caricamento del dettaglio della proposta…" />
      ) : dettaglio && (
        <>
          <section className="card mb-4" aria-label="Informazioni sulla proposta">
            <div className="card-body">
              <h2 className="h5">Informazioni sulla proposta</h2>
              <dl className="row mb-0">
                <dt className="col-sm-4">Codice proposta</dt>
                <dd className="col-sm-8">{proposta.codice}</dd>
                <dt className="col-sm-4">Richiesta abitativa</dt>
                <dd className="col-sm-8">{proposta.codiceRichiesta}</dd>
                <dt className="col-sm-4">Stato</dt>
                <dd className="col-sm-8">{statoProposta(proposta.stato)}</dd>
                <dt className="col-sm-4">Risposta Host</dt>
                <dd className="col-sm-8">{esitoRisposta(proposta.esitoHost)}</dd>
                <dt className="col-sm-4">Risposta Guest</dt>
                <dd className="col-sm-8">{esitoRisposta(proposta.esitoGuest)}</dd>
                <dt className="col-sm-4">Periodo di permanenza</dt>
                <dd className="col-sm-8">
                  Dal {dataItaliana(dettaglio.dataInizio)} al {dataItaliana(dettaglio.dataFine)}
                </dd>
              </dl>
            </div>
          </section>
          <div className="row g-4 mb-4">
            <div className="col-lg-6">
              <section className="card h-100" aria-label={`Informazioni su ${nomeRuolo(dettaglio.controparte.ruolo)}`}>
                <div className="card-body">
                  <h2 className="h5">Informazioni sul{dettaglio.controparte.ruolo === 'HOST' ? 'l’Host' : ' Guest'}</h2>
                  <p className="mb-1">{nome}</p>
                  <p className="mb-3">Ruolo: {nomeRuolo(dettaglio.controparte.ruolo)}</p>
                  <h3 className="h6">Preferenze</h3>
                  {dettaglio.preferenze.length === 0 ? (
                    <p className="mb-0 text-muted">Non sono disponibili preferenze a risposta chiusa.</p>
                  ) : (
                    <dl className="row mb-0">
                      {dettaglio.preferenze.map((preferenza) => (
                        <div className="row mb-2" key={preferenza.idDomanda}>
                          <dt className="col-md-7">{preferenza.testoDomanda}</dt>
                          <dd className="col-md-5 mb-0">{preferenza.valore}</dd>
                        </div>
                      ))}
                    </dl>
                  )}
                </div>
              </section>
            </div>
            <div className="col-lg-6">
              <section className="card h-100" aria-label="Dettagli dell’alloggio">
                <div className="card-body">
                  <h2 className="h5">Dettagli dell’alloggio</h2>
                  <p className="mb-1">{dettaglio.alloggio.tipologia}</p>
                  <p className="mb-1">{dettaglio.alloggio.indirizzo}</p>
                  <p className="mb-1">{dettaglio.alloggio.citta}, {dettaglio.alloggio.zona}</p>
                  <p className="mb-0">
                    Disponibile dal {dataItaliana(dettaglio.alloggio.dataInizioDisponibilita)} al{' '}
                    {dataItaliana(dettaglio.alloggio.dataFineDisponibilita)}
                  </p>
                </div>
              </section>
            </div>
          </div>
          {riepilogoConvivenza && (
            <section className="card border-success mb-4" aria-label="Riepilogo convivenza attivata">
              <div className="card-body">
                <h2 className="h5">Convivenza attivata</h2>
                <p className="mb-1">Codice: {riepilogoConvivenza.codice}</p>
                <p className="mb-1">Stato: {riepilogoConvivenza.stato}</p>
                <p className="mb-0">
                  Periodo: dal {dataItaliana(riepilogoConvivenza.dataInizio)} al{' '}
                  {dataItaliana(riepilogoConvivenza.dataFinePrevista)}
                </p>
              </div>
            </section>
          )}
          {confermaRifiuto && (
            <section className="alert alert-warning" role="dialog" aria-modal="true" aria-labelledby="titolo-conferma-rifiuto">
              <h2 id="titolo-conferma-rifiuto" className="h5">Conferma rifiuto proposta</h2>
              <p>
                Sei sicuro di voler rifiutare la proposta {proposta.codice} ricevuta da{' '}
                {nome} ({nomeRuolo(dettaglio.controparte.ruolo)})?
              </p>
              <button
                type="button"
                className="btn btn-danger me-2"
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
            </section>
          )}
          <div className="d-flex flex-wrap gap-2">
            {dettaglio.puoRispondere && !confermaRifiuto && (
              <>
                <button
                  type="button"
                  className="btn btn-dark"
                  disabled={Boolean(operazione)}
                  onClick={gestisciAccettazione}
                >
                  {operazione === 'accetta' ? 'Registrazione in corso…' : 'Accetta proposta'}
                </button>
                <button
                  type="button"
                  className="btn btn-outline-secondary"
                  disabled={Boolean(operazione)}
                  onClick={() => {
                    setErrore('');
                    setConfermaRifiuto(true);
                  }}
                >
                  Rifiuta proposta
                </button>
              </>
            )}
            <Link className="btn btn-outline-secondary" to={percorsoElenco}>
              Torna all’elenco
            </Link>
          </div>
        </>
      )}
    </>
  );
}
