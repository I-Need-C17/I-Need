import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaProposte } from '../services/proposteAbbinamentoService.js';

export default function ProposteAbbinamentoView() {
  const location = useLocation();
  const [proposte, setProposte] = useState([]);
  const [caricamento, setCaricamento] = useState(true);
  const [errore, setErrore] = useState('');
  const base = location.pathname.startsWith('/host') ? '/host' : '/guest';
  const conferma = location.state?.conferma;

  useEffect(() => {
    let attivo = true;
    recuperaProposte()
      .then((elenco) => {
        if (attivo) setProposte(elenco);
      })
      .catch((eccezione) => {
        if (attivo) setErrore(messaggioErrore(eccezione,
          'Impossibile caricare le proposte di abbinamento.'));
      })
      .finally(() => {
        if (attivo) setCaricamento(false);
      });
    return () => { attivo = false; };
  }, []);

  return (
    <>
      <h1 className="fw-bold mb-4">Proposte di abbinamento ricevute</h1>
      <AreaMessaggi tipo="errore" testo={errore} />
      <AreaMessaggi tipo="successo" testo={conferma} />
      {caricamento ? <Caricamento testo="Caricamento delle proposte…" /> : (
        proposte.length === 0 ? (
          <p className="text-muted">Non sono presenti proposte di abbinamento.</p>
        ) : (
          <div className="table-responsive">
            <table className="table table-striped align-middle">
              <thead>
                <tr>
                  <th>Codice</th>
                  <th>Host</th>
                  <th>Guest</th>
                  <th>Stato</th>
                  <th>Operazioni</th>
                </tr>
              </thead>
              <tbody>
                {proposte.map((proposta) => (
                  <tr key={proposta.codice}>
                    <td>{proposta.codice}</td>
                    <td>{proposta.nomeHost} {proposta.cognomeHost}</td>
                    <td>{proposta.nomeGuest} {proposta.cognomeGuest}</td>
                    <td>{proposta.stato.replaceAll('_', ' ')}</td>
                    <td>
                      <Link
                        className="btn btn-primary btn-sm"
                        to={`${base}/proposte/${encodeURIComponent(proposta.codice)}`}
                      >
                        Visualizza dettaglio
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
