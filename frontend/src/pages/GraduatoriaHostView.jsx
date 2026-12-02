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
      <h1 className="fw-bold mb-4">Graduatoria Host idonei</h1>
      <AreaMessaggi tipo="errore" testo={errore} />
      <AreaMessaggi tipo="successo" testo={conferma} />
      {caricamento ? <Caricamento testo="Ricerca degli Host idonei…" /> : graduatoria && (
        <>
          <section className="card mb-4" aria-label="Richiesta selezionata">
            <div className="card-body">
              <h2 className="h5">{graduatoria.richiesta.codice}</h2>
              <p className="mb-1">
                Guest: {graduatoria.richiesta.nomeGuest} {graduatoria.richiesta.cognomeGuest}
              </p>
              <p className="mb-1">
                {graduatoria.richiesta.citta}, {graduatoria.richiesta.zona}
              </p>
              <p className="mb-0">
                Dal {dataItaliana(graduatoria.richiesta.dataInizioPermanenza)} al{' '}
                {dataItaliana(graduatoria.richiesta.dataFinePermanenza)}
              </p>
            </div>
          </section>
          {graduatoria.hostIdonei.length === 0 ? (
            <AreaMessaggi tipo="info" testo="Non sono stati trovati Host idonei per questa richiesta." />
          ) : (
            <div className="table-responsive">
              <table className="table table-striped align-middle">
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
                  {graduatoria.hostIdonei.map((host, indice) => (
                    <tr key={host.idHost}>
                      <td>{indice + 1}</td>
                      <td>{host.nome} {host.cognome}</td>
                      <td>{host.codiceAlloggio} – {host.tipologia}</td>
                      <td>{host.citta}, {host.zona}</td>
                      <td>{Number(host.punteggio).toFixed(2)}</td>
                      <td>
                        <Link
                          className="btn btn-outline-primary btn-sm"
                          to={`/operator/richieste/${encodeURIComponent(codice)}/host/${encodeURIComponent(host.idHost)}`}
                          state={{ graduatoria }}
                        >
                          Visualizza dettaglio
                        </Link>
                        <button
                          type="button"
                          className="btn btn-primary btn-sm ms-2"
                          disabled={Boolean(hostInInvio) || Boolean(conferma)}
                          onClick={() => gestisciInvio(host.idHost)}
                        >
                          {hostInInvio === host.idHost ? 'Invio in corso…' : 'Invia proposta di abbinamento'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
      <Link className="btn btn-outline-secondary mt-3" to="/operator/richieste">
        Torna alle richieste
      </Link>
    </>
  );
}
