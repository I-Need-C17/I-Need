import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaRichieste, verificaPresentabilita } from '../services/richiesteAbitativeService.js';

function dataItaliana(data) {
  return new Intl.DateTimeFormat('it-IT').format(new Date(`${data}T00:00:00`));
}

export default function RichiesteAbitativeView() {
  const location = useLocation();
  const [richieste, setRichieste] = useState([]);
  const [presentabilita, setPresentabilita] = useState(null);
  const [caricamento, setCaricamento] = useState(true);
  const [errore, setErrore] = useState('');
  const conferma = location.state?.conferma;

  useEffect(() => {
    let attivo = true;
    Promise.all([recuperaRichieste(), verificaPresentabilita()])
      .then(([elenco, statoPresentabilita]) => {
        if (attivo) {
          setRichieste(elenco);
          setPresentabilita(statoPresentabilita);
        }
      })
      .catch((eccezione) => {
        if (attivo) {
          setErrore(messaggioErrore(eccezione, 'Impossibile caricare le richieste abitative. Riprova più tardi.'));
        }
      })
      .finally(() => {
        if (attivo) {
          setCaricamento(false);
        }
      });
    return () => {
      attivo = false;
    };
  }, []);

  const disabilitata = caricamento || !presentabilita?.consentita;

  return (
    <>
      <div className="ineed-page-header">
        <h1 className="ineed-page-title">Le mie richieste abitative</h1>
        <Link
          to="/guest/richieste/nuova"
          className={`btn btn-primary${disabilitata ? ' disabled' : ''}`}
          aria-disabled={disabilitata}
          tabIndex={disabilitata ? -1 : undefined}
          onClick={(evento) => {
            if (disabilitata) {
              evento.preventDefault();
            }
          }}
        >
          Nuova richiesta
        </Link>
      </div>
      {conferma && (
        <AreaMessaggi
          tipo="successo"
          testo={`Richiesta abitativa creata con successo: ${conferma.codice} – ${conferma.area.citta}, ${conferma.area.zona} – Dal ${dataItaliana(conferma.dataInizio)} al ${dataItaliana(conferma.dataFine)} – Stato: Attiva.`}
        />
      )}
      {errore && <AreaMessaggi tipo="errore" testo={errore} />}
      {presentabilita && !presentabilita.consentita && (
        <AreaMessaggi tipo="info" testo={presentabilita.motivo} />
      )}
      {caricamento ? (
        <Caricamento testo="Caricamento delle richieste…" />
      ) : (
        <section aria-label="Elenco richieste abitative">
          {richieste.length === 0 ? (
            <div className="ineed-card p-4 text-muted">Non hai ancora inserito richieste abitative.</div>
          ) : (
            <div className="ineed-table-card">
              <div className="table-responsive">
                <table className="table ineed-table align-middle">
                  <thead>
                    <tr>
                      <th scope="col">Codice</th>
                      <th scope="col">Area geografica</th>
                      <th scope="col">Periodo di permanenza</th>
                      <th scope="col">Stato</th>
                    </tr>
                  </thead>
                  <tbody>
                    {richieste.map((richiesta) => {
                      const attiva = richiesta.stato === 'ATTIVA';
                      return (
                        <tr key={richiesta.codice}>
                          <td className="fw-semibold ineed-tabular">{richiesta.codice}</td>
                          <td>{richiesta.area.citta}, {richiesta.area.zona}</td>
                          <td className="ineed-tabular">
                            Dal {dataItaliana(richiesta.dataInizio)} al {dataItaliana(richiesta.dataFine)}
                          </td>
                          <td>
                            <span className={`ineed-badge ${attiva ? 'ineed-badge-success' : 'ineed-badge-neutral'}`}>
                              {attiva ? 'Attiva' : richiesta.stato}
                            </span>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </section>
      )}
    </>
  );
}
