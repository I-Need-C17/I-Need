import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { NAVIGAZIONE } from '../navigazione.js';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaDettaglioConvivenza } from '../services/convivenzeService.js';

function dataItaliana(data) {
  return data ? new Intl.DateTimeFormat('it-IT', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(`${data}T00:00:00`)) : '';
}

function nominativo(nome, cognome) {
  return [nome, cognome].filter(Boolean).join(' ');
}

function etichettaStato(stato) {
  return { ATTIVA: 'Attiva', CONCLUSA: 'Conclusa' }[stato] ?? stato;
}

export default function DettaglioConvivenzaView() {
  const { codice } = useParams();
  const [dettaglio, setDettaglio] = useState(null);
  const [caricamento, setCaricamento] = useState(true);
  const [errore, setErrore] = useState('');

  useEffect(() => {
    let attivo = true;
    setCaricamento(true);
    setErrore('');
    recuperaDettaglioConvivenza(codice)
      .then((risultato) => {
        if (attivo) setDettaglio(risultato);
      })
      .catch((eccezione) => {
        if (attivo) {
          setDettaglio(null);
          setErrore(messaggioErrore(
            eccezione,
            'Impossibile caricare il dettaglio della convivenza. Riprova più tardi.'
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

  const convivenza = dettaglio?.convivenza;
  const alloggio = dettaglio?.alloggio;

  return (
    <>
      <h1 className="fw-bold mb-4">Dettaglio convivenza</h1>
      <span className="visually-hidden" data-uc="UC_GC_1">UC_GC_1</span>
      <AreaMessaggi tipo="errore" testo={errore} />
      {caricamento ? (
        <Caricamento testo="Caricamento del dettaglio della convivenza…" />
      ) : convivenza && alloggio && (
        <>
          <section className="card mb-4" aria-label="Informazioni sulla convivenza">
            <div className="card-body">
              <h2 className="h5">{convivenza.codice}</h2>
              <dl className="row mb-0">
                <dt className="col-sm-4">Host</dt>
                <dd className="col-sm-8">{nominativo(convivenza.nomeHost, convivenza.cognomeHost)}</dd>
                <dt className="col-sm-4">Guest</dt>
                <dd className="col-sm-8">{nominativo(convivenza.nomeGuest, convivenza.cognomeGuest)}</dd>
                <dt className="col-sm-4">Data di inizio</dt>
                <dd className="col-sm-8">{dataItaliana(convivenza.dataInizio)}</dd>
                <dt className="col-sm-4">Data di fine prevista</dt>
                <dd className="col-sm-8">{dataItaliana(convivenza.dataFinePrevista)}</dd>
                <dt className="col-sm-4">Stato</dt>
                <dd className="col-sm-8">{etichettaStato(convivenza.stato)}</dd>
              </dl>
            </div>
          </section>
          <section className="card mb-4" aria-label="Dettagli dell’abitazione">
            <div className="card-body">
              <h2 className="h5">Abitazione</h2>
              <p className="mb-1">{alloggio.codice}</p>
              <p className="mb-1">{alloggio.indirizzo}</p>
              <p className="mb-1">{alloggio.tipologia}</p>
              <p className="mb-0">{alloggio.citta} – {alloggio.zona}</p>
            </div>
          </section>
          <Link className="btn btn-outline-secondary" to={`${NAVIGAZIONE.OPERATOR.home}/convivenze`}>
            Torna all’elenco
          </Link>
        </>
      )}
    </>
  );
}
