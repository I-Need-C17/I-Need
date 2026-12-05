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
      <div className="ineed-page-header">
        <h1 className="ineed-page-title">Dettaglio convivenza</h1>
      </div>
      <span className="visually-hidden" data-uc="UC_GC_1" aria-hidden="true">UC_GC_1</span>
      <AreaMessaggi tipo="errore" testo={errore} />
      {caricamento ? (
        <Caricamento testo="Caricamento del dettaglio della convivenza…" />
      ) : convivenza && alloggio && (
        <>
          <div className="row g-4 mb-4">
            <div className="col-lg-7">
              <section className="ineed-card p-4 h-100" aria-label="Informazioni sulla convivenza">
                <div className="pb-2 mb-3 border-bottom">
                  <h2 className="h5 fw-bold mb-0 ineed-tabular">{convivenza.codice}</h2>
                </div>
                <dl className="ineed-dl">
                  <dt>Host</dt>
                  <dd>{nominativo(convivenza.nomeHost, convivenza.cognomeHost)}</dd>
                  <dt>Guest</dt>
                  <dd>{nominativo(convivenza.nomeGuest, convivenza.cognomeGuest)}</dd>
                  <dt>Data di inizio</dt>
                  <dd className="ineed-tabular">{dataItaliana(convivenza.dataInizio)}</dd>
                  <dt>Data di fine prevista</dt>
                  <dd className="ineed-tabular">{dataItaliana(convivenza.dataFinePrevista)}</dd>
                  <dt>Stato</dt>
                  <dd>
                    <span className={`ineed-badge ${convivenza.stato === 'ATTIVA' ? 'ineed-badge-success' : 'ineed-badge-neutral'}`}>
                      {etichettaStato(convivenza.stato)}
                    </span>
                  </dd>
                </dl>
              </section>
            </div>
            <div className="col-lg-5">
              <section className="ineed-card p-4 h-100" aria-label="Dettagli dell’abitazione">
                <h2 className="h5 fw-bold pb-2 mb-3 border-bottom">Abitazione</h2>
                <dl className="ineed-dl">
                  <dt>Codice</dt>
                  <dd className="fw-semibold ineed-tabular">{alloggio.codice}</dd>
                  <dt>Indirizzo</dt>
                  <dd>{alloggio.indirizzo}</dd>
                  <dt>Tipologia</dt>
                  <dd>{alloggio.tipologia}</dd>
                  <dt>Area</dt>
                  <dd>{alloggio.citta} – {alloggio.zona}</dd>
                </dl>
              </section>
            </div>
          </div>
          <Link className="btn btn-outline-secondary" to={`${NAVIGAZIONE.OPERATOR.home}/convivenze`}>
            Torna all’elenco
          </Link>
        </>
      )}
    </>
  );
}
