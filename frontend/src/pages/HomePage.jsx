import { Link } from 'react-router-dom';
import IconaSezione from '../components/IconaSezione.jsx';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { NAVIGAZIONE } from '../navigazione.js';

function descrizioneSezione(percorso) {
  if (percorso.startsWith('/operator/richieste')) {
    return 'Consulta le richieste abitative attive ed elabora la graduatoria di compatibilità.';
  }
  if (percorso.includes('/richieste')) {
    return 'Compila una nuova richiesta abitativa e monitora lo stato delle tue candidature.';
  }
  if (percorso.includes('/abitazione')) {
    return 'Visualizza e gestisci i dettagli dell’abitazione messa a disposizione.';
  }
  if (percorso.includes('/proposte')) {
    return 'Esamina le proposte di abbinamento ricevute ed esprimi la tua risposta.';
  }
  if (percorso.includes('/convivenz')) {
    return 'Monitora le convivenze attive o concluse e filtra per stato, partecipanti e date.';
  }
  return 'Accedi alla sezione dedicata del tuo profilo.';
}

/**
 * Schermata iniziale specifica per il ruolo autenticato, con collegamenti alle sezioni operative.
 */
export default function HomePage() {
  const { utente } = useAutenticazione();
  const navigazione = NAVIGAZIONE[utente?.ruolo];
  const sezioni = navigazione?.voci.filter((voce) => voce.percorso !== navigazione.home) ?? [];

  return (
    <>
      <div className="ineed-page-header">
        <div>
          <h1 className="ineed-page-title">Home {navigazione?.etichetta}</h1>
          <p className="text-muted mb-0 mt-1">Seleziona un’area operativa per continuare.</p>
        </div>
      </div>

      <div className="row g-4">
        {sezioni.map((voce) => (
          <div className="col-md-6" key={voce.percorso}>
            <article className="ineed-home-card position-relative">
              <div className="ineed-home-card-icon">
                <IconaSezione percorso={voce.percorso} size={20} strokeWidth={1.8} />
              </div>
              <h2 className="h5 fw-bold mb-0">
                <Link to={voce.percorso} className="ineed-home-card-link stretched-link">
                  {voce.etichetta}
                </Link>
              </h2>
              <p className="text-muted small mb-0">{descrizioneSezione(voce.percorso)}</p>
              <div className="ineed-home-card-arrow" aria-hidden="true">
                <span>Apri sezione</span>
                <svg
                  width="16"
                  height="16"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="2"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                >
                  <path d="M5 12h14" />
                  <path d="m12 5 7 7-7 7" />
                </svg>
              </div>
            </article>
          </div>
        ))}
      </div>
    </>
  );
}
