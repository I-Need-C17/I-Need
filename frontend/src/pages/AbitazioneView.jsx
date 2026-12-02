import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaAlloggio } from '../services/abitazioneService.js';

export default function AbitazioneView() {
  const location = useLocation();
  const [alloggio, setAlloggio] = useState(null);
  const [caricamento, setCaricamento] = useState(true);
  const [errore, setErrore] = useState('');
  const messaggioSuccesso = location.state?.messaggioSuccesso ?? '';

  useEffect(() => {
    setCaricamento(true);
    setErrore('');
    recuperaAlloggio()
      .then((risposta) => setAlloggio(risposta.status === 204 ? null : risposta.data))
      .catch((e) => {
        setAlloggio(null);
        setErrore(messaggioErrore(e, 'Impossibile recuperare l\'abitazione.'));
      })
      .finally(() => setCaricamento(false));
  }, [location.state]);

  return (
    <>
      <h1 className="fw-bold mb-4">La mia abitazione</h1>
      <AreaMessaggi tipo="successo" testo={messaggioSuccesso} />
      <AreaMessaggi tipo="errore" testo={errore} />
      {!caricamento && !errore && !alloggio ? (
        <>
          <div className="p-4 bg-light border rounded-3 mb-3">Non hai ancora inserito un’abitazione</div>
          <Link className="btn btn-primary" to="/host/abitazione/nuova">Inserisci abitazione</Link>
        </>
      ) : !caricamento && !errore && alloggio ? (
        <div className="card" data-uc="UC_GA_1" data-boundary="AbitazioneView">
          <div className="card-body">
            <h2 className="h5">{alloggio.codice}</h2>
            <p className="mb-1">{alloggio.citta}, {alloggio.zona}</p>
            <p className="mb-1">{alloggio.indirizzo}</p>
            <p className="mb-1">{alloggio.tipologia}</p>
            <p className="mb-1">
              Dal {alloggio.dataInizioDisponibilita} al {alloggio.dataFineDisponibilita}
            </p>
            <p className="mb-0">Stato: Disponibile</p>
          </div>
        </div>
      ) : null}
    </>
  );
}
