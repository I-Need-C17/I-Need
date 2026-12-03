import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { NAVIGAZIONE } from '../navigazione.js';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaProposteRicevute } from '../services/proposteAbbinamentoService.js';

const ETICHETTE_STATO = {
  IN_ATTESA_RISPOSTA: 'In attesa delle risposte',
  ACCETTATA: 'Accettata',
  RIFIUTATA: 'Rifiutata',
};

function nomeControparte(proposta, ruolo) {
  return ruolo === 'HOST'
    ? `${proposta.nomeGuest} ${proposta.cognomeGuest}`
    : `${proposta.nomeHost} ${proposta.cognomeHost}`;
}

export default function ProposteAbbinamentoView() {
  const { utente } = useAutenticazione();
  const location = useLocation();
  const messaggioRifiuto = location.state?.messaggio ?? '';
  const [proposte, setProposte] = useState([]);
  const [caricamento, setCaricamento] = useState(true);
  const [errore, setErrore] = useState('');
  const percorso = `${NAVIGAZIONE[utente?.ruolo]?.home ?? ''}/proposte`;

  useEffect(() => {
    let attivo = true;
    recuperaProposteRicevute()
      .then((risultato) => {
        if (attivo) setProposte(risultato);
      })
      .catch((eccezione) => {
        if (attivo) {
          setErrore(messaggioErrore(
            eccezione,
            'Impossibile caricare le proposte di abbinamento. Riprova più tardi.'
          ));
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
      <h1 className="fw-bold mb-4">Proposte di abbinamento</h1>
      {messaggioRifiuto && <AreaMessaggi tipo="successo" testo={messaggioRifiuto} />}
      {errore && <AreaMessaggi tipo="errore" testo={errore} />}
      {caricamento ? (
        <Caricamento testo="Caricamento delle proposte di abbinamento…" />
      ) : proposte.length === 0 ? (
        <AreaMessaggi tipo="info" testo="Non hai ricevuto proposte di abbinamento." />
      ) : (
        <section aria-label="Elenco proposte di abbinamento">
          <div className="table-responsive">
            <table className="table table-striped align-middle">
              <thead>
                <tr>
                  <th scope="col">Codice proposta</th>
                  <th scope="col">Controparte</th>
                  <th scope="col">Stato</th>
                  <th scope="col">Operazioni</th>
                </tr>
              </thead>
              <tbody>
                {proposte.map((proposta) => (
                  <tr key={proposta.codice}>
                    <td>{proposta.codice}</td>
                    <td>{nomeControparte(proposta, utente?.ruolo)}</td>
                    <td>{ETICHETTE_STATO[proposta.stato] ?? proposta.stato}</td>
                    <td>
                      <Link
                        className="btn btn-dark btn-sm"
                        to={`${percorso}/${encodeURIComponent(proposta.codice)}`}
                      >
                        Visualizza dettaglio
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}
    </>
  );
}
