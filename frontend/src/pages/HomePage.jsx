import { Link } from 'react-router-dom';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { NAVIGAZIONE } from '../navigazione.js';

/** Home del ruolo (MU_GUEST_Home, MU_HOST_Home, MU_OPERATOR_Home): accesso rapido alle sezioni. */
export default function HomePage() {
  const { utente } = useAutenticazione();
  const navigazione = NAVIGAZIONE[utente?.ruolo];
  const sezioni = navigazione?.voci.filter((voce) => voce.percorso !== navigazione.home) ?? [];

  return (
    <>
      <h1 className="fw-bold mb-4">Home {navigazione?.etichetta}</h1>
      <div className="row g-4">
        {sezioni.map((voce) => (
          <div className="col-md-6" key={voce.percorso}>
            <Link
              to={voce.percorso}
              className="d-flex justify-content-center align-items-center bg-light border border-2 rounded-3 text-dark text-decoration-none fw-semibold fs-5 p-5"
              style={{ borderStyle: 'dashed', minHeight: '10rem' }}
            >
              {voce.etichetta}
            </Link>
          </div>
        ))}
      </div>
    </>
  );
}
