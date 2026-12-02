import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import {
  accettaProposta,
  recuperaDettaglioProposta,
  rifiutaProposta,
} from '../services/proposteAbbinamentoService.js';

function dataItaliana(data) {
  return data ? new Intl.DateTimeFormat('it-IT').format(new Date(`${data}T00:00:00`)) : '';
}

export default function DettaglioPropostaView() {
  const { codice } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const base = location.pathname.startsWith('/host') ? '/host' : '/guest';
  const [dettaglio, setDettaglio] = useState(null);
  const [caricamento, setCaricamento] = useState(true);
  const [operazione, setOperazione] = useState(false);
  const [confermaRifiuto, setConfermaRifiuto] = useState(false);
  const [errore, setErrore] = useState('');
  const [conferma, setConferma] = useState('');

  useEffect(() => {
    let attivo = true;
    recuperaDettaglioProposta(codice)
      .then((risultato) => {
        if (attivo) setDettaglio(risultato);
      })
      .catch((eccezione) => {
        if (attivo) setErrore(messaggioErrore(eccezione,
          'Impossibile caricare il dettaglio della proposta.'));
      })
      .finally(() => {
        if (attivo) setCaricamento(false);
      });
    return () => { attivo = false; };
  }, [codice]);

  async function gestisciAccettazione() {
    setErrore('');
    setOperazione(true);
    try {
      const esito = await accettaProposta(codice);
      if (esito.convivenza) {
        setConferma(`Proposta accettata. Convivenza ${esito.convivenza.codice} attivata.`);
      } else {
        setConferma('Accettazione registrata. È ancora necessaria la risposta dell’altra parte.');
      }
      setDettaglio((attuale) => attuale ? { ...attuale, puoRispondere: false } : attuale);
    } catch (eccezione) {
      setErrore(messaggioErrore(eccezione,
        'Impossibile registrare l’accettazione. Riprova più tardi.'));
    } finally {
      setOperazione(false);
    }
  }

  async function gestisciRifiuto() {
    setErrore('');
    setOperazione(true);
    try {
      await rifiutaProposta(codice);
      navigate(`${base}/proposte`, {
        state: { conferma: 'Rifiuto della proposta registrato con successo.' },
      });
    } catch (eccezione) {
      setErrore(messaggioErrore(eccezione,
        'Impossibile registrare il rifiuto. Riprova più tardi.'));
      setConfermaRifiuto(false);
      setOperazione(false);
    }
  }

  return (
    <>
      <h1 className="fw-bold mb-4">Dettaglio proposta di abbinamento</h1>
      <AreaMessaggi tipo="errore" testo={errore} />
      <AreaMessaggi tipo="successo" testo={conferma} />
      {caricamento ? <Caricamento testo="Caricamento del dettaglio…" /> : dettaglio && (
        <>
          <section className="card mb-4">
            <div className="card-body">
              <h2 className="h5">Proposta {dettaglio.proposta.codice}</h2>
              <p className="mb-1">Stato: {dettaglio.proposta.stato.replaceAll('_', ' ')}</p>
              <p className="mb-0">
                Periodo: dal {dataItaliana(dettaglio.dataInizio)} al {dataItaliana(dettaglio.dataFine)}
              </p>
            </div>
          </section>
          {dettaglio.alloggio && (
            <section className="card mb-4">
              <div className="card-body">
                <h2 className="h5">Alloggio {dettaglio.alloggio.codice}</h2>
                <p className="mb-1">{dettaglio.alloggio.tipologia}</p>
                <p className="mb-1">{dettaglio.alloggio.indirizzo}</p>
                <p className="mb-0">{dettaglio.alloggio.citta}, {dettaglio.alloggio.zona}</p>
              </div>
            </section>
          )}
          <section className="card mb-4">
            <div className="card-body">
              <h2 className="h5">Controparte</h2>
              <p className="mb-1">{dettaglio.controparte.nome} {dettaglio.controparte.cognome}</p>
              <p className="mb-1">{dettaglio.controparte.email}</p>
              <p className="mb-0">Data di nascita: {dataItaliana(dettaglio.controparte.dataNascita)}</p>
            </div>
          </section>
          <section className="card mb-4">
            <div className="card-body">
              <h2 className="h5">Preferenze della controparte</h2>
              {dettaglio.preferenze.length === 0 ? (
                <p className="mb-0 text-muted">Non sono disponibili preferenze a risposta chiusa.</p>
              ) : (
                <dl className="row mb-0">
                  {dettaglio.preferenze.map((preferenza) => (
                    <div className="row mb-2" key={preferenza.idDomanda}>
                      <dt className="col-md-5">{preferenza.testo}</dt>
                      <dd className="col-md-7 mb-0">{preferenza.valore}</dd>
                    </div>
                  ))}
                </dl>
              )}
            </div>
          </section>
          {dettaglio.puoRispondere && !confermaRifiuto && (
            <div className="d-flex gap-2">
              <button type="button" className="btn btn-success" disabled={operazione} onClick={gestisciAccettazione}>
                Accetta proposta
              </button>
              <button type="button" className="btn btn-danger" disabled={operazione} onClick={() => setConfermaRifiuto(true)}>
                Rifiuta proposta
              </button>
            </div>
          )}
          {confermaRifiuto && (
            <section className="card border-danger mt-3">
              <div className="card-body">
                <h2 className="h5">Confermare il rifiuto?</h2>
                <p>La proposta verrà rifiutata e la richiesta tornerà nuovamente disponibile.</p>
                <button type="button" className="btn btn-danger me-2" disabled={operazione} onClick={gestisciRifiuto}>
                  Conferma rifiuto
                </button>
                <button type="button" className="btn btn-outline-secondary" disabled={operazione} onClick={() => setConfermaRifiuto(false)}>
                  Annulla
                </button>
              </div>
            </section>
          )}
        </>
      )}
      <Link className="btn btn-outline-secondary mt-3" to={`${base}/proposte`}>Torna all’elenco</Link>
    </>
  );
}
