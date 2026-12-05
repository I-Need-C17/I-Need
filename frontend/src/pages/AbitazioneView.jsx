import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaAlloggio } from '../services/abitazioneService.js';

function dataItaliana(data) {
  if (!data) {
    return '';
  }
  const parti = String(data).split('-');
  return parti.length === 3 ? `${parti[2]}/${parti[1]}/${parti[0]}` : data;
}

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
      <div className="ineed-page-header">
        <h1 className="ineed-page-title">La mia abitazione</h1>
      </div>
      <AreaMessaggi tipo="successo" testo={messaggioSuccesso} />
      <AreaMessaggi tipo="errore" testo={errore} />
      {!caricamento && !errore && !alloggio ? (
        <div className="ineed-card p-4 d-flex flex-wrap justify-content-between align-items-center gap-3">
          <p className="mb-0 text-muted">Non hai ancora inserito un’abitazione</p>
          <Link className="btn btn-primary" to="/host/abitazione/nuova">Inserisci abitazione</Link>
        </div>
      ) : !caricamento && !errore && alloggio ? (
        <div className="ineed-card p-4" data-uc="UC_GA_1" data-boundary="AbitazioneView">
          <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 pb-3 mb-3 border-bottom">
            <h2 className="h5 fw-bold mb-0 ineed-tabular">{alloggio.codice}</h2>
            <span className="ineed-badge ineed-badge-success">Stato: Disponibile</span>
          </div>
          <dl className="ineed-dl">
            <dt>Area geografica</dt>
            <dd>{alloggio.citta}, {alloggio.zona}</dd>
            <dt>Indirizzo</dt>
            <dd>{alloggio.indirizzo}</dd>
            <dt>Tipologia</dt>
            <dd>{alloggio.tipologia}</dd>
            <dt>Disponibilità</dt>
            <dd className="ineed-tabular">
              Dal {dataItaliana(alloggio.dataInizioDisponibilita)} al {dataItaliana(alloggio.dataFineDisponibilita)}
            </dd>
          </dl>
        </div>
      ) : null}
    </>
  );
}
