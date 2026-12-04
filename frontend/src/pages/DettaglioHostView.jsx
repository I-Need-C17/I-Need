import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import { inviaProposta, recuperaDettaglioHost } from '../services/matchingService.js';

function dataItaliana(data) {
  if (!data) return '';
  return new Intl.DateTimeFormat('it-IT').format(new Date(`${data}T00:00:00`));
}

export default function DettaglioHostView() {
  const { codice, idHost } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const [dettaglio, setDettaglio] = useState(null);
  const [caricamento, setCaricamento] = useState(true);
  const [invio, setInvio] = useState(false);
  const [errore, setErrore] = useState('');
  const [conferma, setConferma] = useState('');
  const graduatoria = location.state?.graduatoria;
  const posizione = graduatoria?.hostIdonei?.findIndex((host) => host.idHost === idHost) ?? -1;
  const hostInGraduatoria = posizione >= 0 ? graduatoria.hostIdonei[posizione] : null;

  useEffect(() => {
    let attivo = true;
    recuperaDettaglioHost(codice, idHost)
      .then((risultato) => {
        if (attivo) setDettaglio(risultato);
      })
      .catch((eccezione) => {
        if (attivo) {
          setErrore(messaggioErrore(eccezione, 'Impossibile caricare il dettaglio dell’Host.'));
        }
      })
      .finally(() => {
        if (attivo) setCaricamento(false);
      });
    return () => {
      attivo = false;
    };
  }, [codice, idHost]);

  async function gestisciInvio() {
    setErrore('');
    setInvio(true);
    try {
      const proposta = await inviaProposta(codice, idHost);
      setConferma(`Proposta ${proposta.codice} inviata con successo. È in attesa delle risposte.`);
    } catch (eccezione) {
      setErrore(messaggioErrore(eccezione, 'Impossibile inviare la proposta. Riprova più tardi.'));
    } finally {
      setInvio(false);
    }
  }

  return (
    <>
      <h1 className="fw-bold mb-4">Dettaglio Host</h1>
      <AreaMessaggi tipo="errore" testo={errore} />
      <AreaMessaggi tipo="successo" testo={conferma} />
      {caricamento ? <Caricamento testo="Caricamento del profilo Host…" /> : dettaglio && (
        <>
          <section className="card mb-4">
            <div className="card-body">
              <h2 className="h5">{dettaglio.nome} {dettaglio.cognome}</h2>
              <p className="mb-1">{dettaglio.email}</p>
              <p className="mb-0">Data di nascita: {dataItaliana(dettaglio.dataNascita)}</p>
            </div>
          </section>
          <section className="card mb-4">
            <div className="card-body">
              <h2 className="h5">Alloggio {dettaglio.alloggio.codice}</h2>
              <p className="mb-1">{dettaglio.alloggio.tipologia}</p>
              <p className="mb-1">{dettaglio.alloggio.indirizzo}</p>
              <p className="mb-1">{dettaglio.alloggio.citta}, {dettaglio.alloggio.zona}</p>
              <p className="mb-0">
                Disponibile dal {dataItaliana(dettaglio.alloggio.dataInizioDisponibilita)} al{' '}
                {dataItaliana(dettaglio.alloggio.dataFineDisponibilita)}
              </p>
            </div>
          </section>
          <section className="card mb-4" aria-label="Compatibilità con la richiesta">
            <div className="card-body">
              <h2 className="h5">Compatibilità con la richiesta</h2>
              {hostInGraduatoria ? (
                <>
                  <p className="mb-1">
                    Punteggio di compatibilità: <strong>{Number(hostInGraduatoria.punteggio).toFixed(2)}</strong>
                  </p>
                  <p className="mb-0">
                    Posizione in graduatoria: {posizione + 1} di {graduatoria.hostIdonei.length}
                  </p>
                </>
              ) : (
                <p className="mb-0 text-muted">
                  Il punteggio di compatibilità è disponibile nella graduatoria degli Host idonei.
                </p>
              )}
            </div>
          </section>
          <section className="card mb-4">
            <div className="card-body">
              <h2 className="h5">Preferenze dell’Host</h2>
              {dettaglio.preferenze.length === 0 ? (
                <p className="mb-0 text-muted">Non sono disponibili preferenze a risposta chiusa.</p>
              ) : (
                <dl className="row mb-0">
                  {dettaglio.preferenze.map((preferenza) => (
                    <div className="row mb-2" key={preferenza.idDomanda}>
                      <dt className="col-md-5">{preferenza.testoDomanda}</dt>
                      <dd className="col-md-7 mb-0">{preferenza.valore}</dd>
                    </div>
                  ))}
                </dl>
              )}
            </div>
          </section>
          {!conferma && (
            <button type="button" className="btn btn-primary me-2" disabled={invio} onClick={gestisciInvio}>
              {invio ? 'Invio in corso…' : 'Invia proposta di abbinamento'}
            </button>
          )}
        </>
      )}
      <div className="d-flex gap-2 mt-3">
        {graduatoria ? (
          <button
            type="button"
            className="btn btn-outline-secondary"
            onClick={() => navigate(`/operator/richieste/${encodeURIComponent(codice)}`, { state: { graduatoria } })}
          >
            Torna alla graduatoria
          </button>
        ) : (
          <Link className="btn btn-outline-secondary" to={`/operator/richieste/${encodeURIComponent(codice)}`}>
            Torna alla graduatoria
          </Link>
        )}
        <Link className="btn btn-link" to="/operator/richieste">Torna alle richieste</Link>
      </div>
    </>
  );
}
