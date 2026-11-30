import { Link } from 'react-router-dom';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { homeDelRuolo } from '../navigazione.js';

export default function AccessoNegatoPage() {
  const { utente } = useAutenticazione();
  return (
    <main className="container py-5">
      <h1 className="h3">Accesso non consentito</h1>
      <p className="text-muted">Questa sezione non è disponibile per il tuo ruolo.</p>
      <Link className="btn btn-dark" to={homeDelRuolo(utente?.ruolo)}>
        Torna alla home
      </Link>
    </main>
  );
}
