import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaRichiesteAttive } from '../services/matchingService.js';

function dataItaliana(data) {
  return new Intl.DateTimeFormat('it-IT').format(new Date(`${data}T00:00:00`));
}

export default function ElencoRichiesteAbitativeView() {
  const [richieste, setRichieste] = useState([]);
  const [caricamento, setCaricamento] = useState(true);
  const [errore, setErrore] = useState('');

  useEffect(() => {
    let attivo = true;
    recuperaRichiesteAttive()
      .then((elenco) => {
        if (attivo) setRichieste(elenco);
      })
      .catch((eccezione) => {
        if (attivo) {
          setErrore(messaggioErrore(eccezione,
            'Impossibile caricare le richieste abitative. Riprova più tardi.'));
        }
      })
      .finally(() => {
        if (attivo) setCaricamento(false);
      });
    return () => {
      attivo = false;
    };
  }, []);

  return (
    <>
      <h1 className="fw-bold mb-4">Richieste abitative attive</h1>
      <AreaMessaggi tipo="errore" testo={errore} />
      {caricamento ? <Caricamento testo="Caricamento delle richieste…" /> : (
        richieste.length === 0 ? (
          <p className="text-muted">Non sono presenti richieste abitative attive.</p>
        ) : (
          <div className="table-responsive">
            <table className="table table-striped align-middle">
              <thead>
                <tr>
                  <th scope="col">Richiesta</th>
                  <th scope="col">Guest</th>
                  <th scope="col">Area geografica</th>
                  <th scope="col">Periodo di permanenza</th>
                  <th scope="col">Stato</th>
                  <th scope="col">Operazioni</th>
                </tr>
              </thead>
              <tbody>
                {richieste.map((richiesta) => (
                  <tr key={richiesta.codice}>
                    <td>{richiesta.codice}</td>
                    <td>{richiesta.nomeGuest} {richiesta.cognomeGuest}</td>
                    <td>{richiesta.citta}, {richiesta.zona}</td>
                    <td>Dal {dataItaliana(richiesta.dataInizioPermanenza)} al {dataItaliana(richiesta.dataFinePermanenza)}</td>
                    <td>{richiesta.stato}</td>
                    <td>
                      <Link className="btn btn-primary btn-sm" to={`/operator/richieste/${encodeURIComponent(richiesta.codice)}`}>
                        Cerca Host idonei
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )
      )}
    </>
  );
}
