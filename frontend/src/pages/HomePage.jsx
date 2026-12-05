import { Link } from 'react-router-dom';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { NAVIGAZIONE } from '../navigazione.js';

function IconaSezione({ percorso }) {
  const props = {
    width: 20,
    height: 20,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth: 1.8,
    strokeLinecap: 'round',
    strokeLinejoin: 'round',
    'aria-hidden': true,
  };

  if (percorso.includes('/richieste')) {
    return (
      <svg {...props}>
        <path d="M14 2H7a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7z" />
        <path d="M14 2v5h5" />
        <path d="M9 13h6" />
        <path d="M9 17h4" />
      </svg>
    );
  }
  if (percorso.includes('/abitazione')) {
    return (
      <svg {...props}>
        <path d="M4 21V9l8-6 8 6v12" />
        <path d="M9 21v-7h6v7" />
        <path d="M2 21h20" />
      </svg>
    );
  }
  if (percorso.includes('/proposte')) {
    return (
      <svg {...props}>
        <path d="M7 10h10l-3-3" />
        <path d="M17 14H7l3 3" />
        <rect x="3" y="4" width="18" height="16" rx="2" />
      </svg>
    );
  }
  if (percorso.includes('/convivenz')) {
    return (
      <svg {...props}>
        <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
        <circle cx="9" cy="7" r="3" />
        <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
        <path d="M16 3.13a3 3 0 0 1 0 5.75" />
      </svg>
    );
  }
  return (
    <svg {...props}>
      <rect x="3" y="3" width="7" height="7" rx="1.5" />
      <rect x="14" y="3" width="7" height="7" rx="1.5" />
      <rect x="3" y="14" width="7" height="7" rx="1.5" />
      <rect x="14" y="14" width="7" height="7" rx="1.5" />
    </svg>
  );
}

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
                <IconaSezione percorso={voce.percorso} />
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
