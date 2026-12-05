import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import { cercaHostIdonei, inviaProposta } from '../services/matchingService.js';

function dataItaliana(data) {
  return new Intl.DateTimeFormat('it-IT').format(new Date(`${data}T00:00:00`));
}

export default function GraduatoriaHostView() {
  const { codice } = useParams();
  const location = useLocation();
  const [graduatoria, setGraduatoria] = useState(location.state?.graduatoria ?? null);
  const [caricamento, setCaricamento] = useState(!location.state?.graduatoria);
  const [errore, setErrore] = useState('');
  const [conferma, setConferma] = useState('');
  const [hostInInvio, setHostInInvio] = useState('');

  useEffect(() => {
    if (location.state?.graduatoria) return undefined;
    let attivo = true;
    setCaricamento(true);
    cercaHostIdonei(codice)
      .then((risultato) => {
        if (attivo) setGraduatoria(risultato);
      })
      .catch((eccezione) => {
        if (attivo) {
          setErrore(messaggioErrore(eccezione,
            'Impossibile calcolare la graduatoria degli Host. Riprova più tardi.'));
        }
      })
      .finally(() => {
        if (attivo) setCaricamento(false);
      });
    return () => {
      attivo = false;
    };
  }, [codice, location.state]);

  async function gestisciInvio(idHost) {
    setErrore('');
    setConferma('');
    setHostInInvio(idHost);
    try {
      const proposta = await inviaProposta(codice, idHost);
      setConferma(`Proposta ${proposta.codice} inviata con successo. È in attesa delle risposte.`);
    } catch (eccezione) {
      setErrore(messaggioErrore(eccezione, 'Impossibile inviare la proposta. Riprova più tardi.'));
    } finally {
      setHostInInvio('');
    }
  }

  return (
    <>
      <div className="ineed-page-header">
        <h1 className="ineed-page-title">Graduatoria Host idonei</h1>
        <Link className="btn btn-outline-secondary" to="/operator/richieste">
          Torna alle richieste
        </Link>
      </div>
      <AreaMessaggi tipo="errore" testo={errore} />
      <AreaMessaggi tipo="successo" testo={conferma} />
      {caricamento ? <Caricamento testo="Ricerca degli Host idonei…" /> : graduatoria && (
        <>
          <section className="ineed-card p-4 mb-4" aria-label="Richiesta selezionata">
            <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 pb-2 mb-3 border-bottom">
              <h2 className="h5 fw-bold mb-0 ineed-tabular">{graduatoria.richiesta.codice}</h2>
              <span className="ineed-badge ineed-badge-accent">Richiesta selezionata</span>
            </div>
            <div className="row g-2">
              <div className="col-md-4">
                <p className="mb-0">
                  <span className="text-muted">Guest:</span>{' '}
                  {graduatoria.richiesta.nomeGuest} {graduatoria.richiesta.cognomeGuest}
                </p>
              </div>
              <div className="col-md-4">
                <p className="mb-0">
                  <span className="text-muted">Area:</span>{' '}
                  {graduatoria.richiesta.citta}, {graduatoria.richiesta.zona}
                </p>
              </div>
              <div className="col-md-4">
                <p className="mb-0 ineed-tabular">
                  <span className="text-muted">Periodo:</span>{' '}
                  Dal {dataItaliana(graduatoria.richiesta.dataInizioPermanenza)} al{' '}
                  {dataItaliana(graduatoria.richiesta.dataFinePermanenza)}
                </p>
              </div>
            </div>
          </section>
          {graduatoria.hostIdonei.length === 0 ? (
            <AreaMessaggi tipo="info" testo="Non sono stati trovati Host idonei per questa richiesta." />
          ) : (
            <div className="ineed-table-card">
              <div className="table-responsive">
                <table className="table ineed-table align-middle">
                  <thead>
                    <tr>
                      <th scope="col">Posizione</th>
                      <th scope="col">Host</th>
                      <th scope="col">Alloggio</th>
                      <th scope="col">Area</th>
                      <th scope="col">Punteggio</th>
                      <th scope="col">Operazioni</th>
                    </tr>
                  </thead>
                  <tbody>
                    {graduatoria.hostIdonei.map((host, indice) => {
                      const percentuale = Math.min(100, Math.max(0, Number(host.punteggio) * 100));
                      return (
                        <tr key={host.idHost}>
                          <td className="fw-semibold ineed-tabular">{indice + 1}</td>
                          <td>{host.nome} {host.cognome}</td>
                          <td>
                            <span className="ineed-tabular">{host.codiceAlloggio}</span> – {host.tipologia}
                          </td>
                          <td>{host.citta}, {host.zona}</td>
                          <td>
                            <div className="ineed-score">
                              <span className="fw-semibold ineed-tabular">{Number(host.punteggio).toFixed(2)}</span>
                              <div className="ineed-score-track" aria-hidden="true">
                                <div className="ineed-score-fill" style={{ width: `${percentuale}%` }} />
                              </div>
                            </div>
                          </td>
                          <td>
                            <div className="d-flex flex-wrap gap-2">
                              <Link
                                className="btn btn-outline-primary btn-sm"
                                to={`/operator/richieste/${encodeURIComponent(codice)}/host/${encodeURIComponent(host.idHost)}`}
                                state={{ graduatoria }}
                              >
                                Visualizza dettaglio
                              </Link>
                              <button
                                type="button"
                                className="btn btn-primary btn-sm"
                                disabled={Boolean(hostInInvio) || Boolean(conferma)}
                                onClick={() => gestisciInvio(host.idHost)}
                              >
                                {hostInInvio === host.idHost ? 'Invio in corso…' : 'Invia proposta di abbinamento'}
                              </button>
                            </div>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}
    </>
  );
}
