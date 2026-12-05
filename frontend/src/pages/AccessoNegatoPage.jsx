import { Link } from 'react-router-dom';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { homeDelRuolo } from '../navigazione.js';

/**
 * Pagina mostrata quando l'utente prova ad aprire una rotta riservata a un altro ruolo.
 */
export default function AccessoNegatoPage() {
  const { utente } = useAutenticazione();
  return (
    <main className="ineed-auth-page">
      <div className="ineed-auth-card p-4 p-sm-5 text-center">
        <img
          src="/logo-ineed-mark.svg"
          alt=""
          width="48"
          height="31"
          className="mb-3"
          aria-hidden="true"
        />
        <h1 className="h3 fw-bold mb-2">Accesso non consentito</h1>
        <p className="text-muted mb-4">
          Questa sezione non è disponibile per il tuo ruolo
          {utente?.ruolo ? ` (${utente.ruolo})` : ''}.
        </p>
        <Link className="btn btn-primary" to={homeDelRuolo(utente?.ruolo)}>
          Torna alla home
        </Link>
      </div>
    </main>
  );
}
