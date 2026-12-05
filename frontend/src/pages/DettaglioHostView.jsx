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
      <div className="ineed-page-header">
        <h1 className="ineed-page-title">Dettaglio Host</h1>
      </div>
      <AreaMessaggi tipo="errore" testo={errore} />
      <AreaMessaggi tipo="successo" testo={conferma} />
      {caricamento ? <Caricamento testo="Caricamento del profilo Host…" /> : dettaglio && (
        <>
          <div className="row g-4 mb-4">
            <div className="col-lg-6">
              <section className="ineed-card p-4 h-100">
                <h2 className="h5 fw-bold pb-2 mb-3 border-bottom">{dettaglio.nome} {dettaglio.cognome}</h2>
                <dl className="ineed-dl">
                  <dt>Email</dt>
                  <dd>{dettaglio.email}</dd>
                  <dt>Data di nascita</dt>
                  <dd className="ineed-tabular">Data di nascita: {dataItaliana(dettaglio.dataNascita)}</dd>
                </dl>
              </section>
            </div>
            <div className="col-lg-6">
              <section className="ineed-card p-4 h-100">
                <h2 className="h5 fw-bold pb-2 mb-3 border-bottom ineed-tabular">Alloggio {dettaglio.alloggio.codice}</h2>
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

          <section className="ineed-card p-4 mb-4" aria-label="Compatibilità con la richiesta">
            <h2 className="h5 fw-bold pb-2 mb-3 border-bottom">Compatibilità con la richiesta</h2>
            {hostInGraduatoria ? (
              <div className="d-flex flex-column gap-2">
                {graduatoria?.richiesta && (
                  <p className="mb-0 text-muted small ineed-tabular">
                    Richiesta valutata: {graduatoria.richiesta.codice} – {graduatoria.richiesta.nomeGuest}{' '}
                    {graduatoria.richiesta.cognomeGuest}
                  </p>
                )}
                <div className="d-flex flex-wrap align-items-center gap-3">
                  <p className="mb-0">
                    Punteggio di compatibilità:{' '}
                    <strong className="ineed-tabular">{Number(hostInGraduatoria.punteggio).toFixed(2)}</strong>
                  </p>
                  <div className="ineed-score-track" aria-hidden="true">
                    <div
                      className="ineed-score-fill"
                      style={{
                        width: `${Math.min(100, Math.max(0, Number(hostInGraduatoria.punteggio) * 100))}%`,
                      }}
                    />
                  </div>
                </div>
                <p className="mb-0 ineed-tabular">
                  Posizione in graduatoria: {posizione + 1} di {graduatoria.hostIdonei.length}
                </p>
              </div>
            ) : (
              <p className="mb-0 text-muted">
                Il punteggio di compatibilità è disponibile nella graduatoria degli Host idonei.
              </p>
            )}
          </section>

          <section className="ineed-card p-4 mb-4">
            <h2 className="h5 fw-bold pb-2 mb-3 border-bottom">Preferenze dell’Host</h2>
            {dettaglio.preferenze.length === 0 ? (
              <p className="mb-0 text-muted">Non sono disponibili preferenze a risposta chiusa.</p>
            ) : (
              <dl className="ineed-dl">
                {dettaglio.preferenze.map((preferenza) => (
                  <div className="contents" style={{ display: 'contents' }} key={preferenza.idDomanda}>
                    <dt>{preferenza.testoDomanda}</dt>
                    <dd>{preferenza.valore}</dd>
                  </div>
                ))}
              </dl>
            )}
          </section>
        </>
      )}
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mt-4">
        <div className="d-flex flex-wrap gap-2">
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
          <Link className="btn btn-outline-secondary" to="/operator/richieste">Torna alle richieste</Link>
        </div>
        {dettaglio && !conferma && (
          <button type="button" className="btn btn-primary" disabled={invio} onClick={gestisciInvio}>
            {invio ? 'Invio in corso…' : 'Invia proposta di abbinamento'}
          </button>
        )}
      </div>
    </>
  );
}
