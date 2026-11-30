import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import AccessoNegatoPage from '../pages/AccessoNegatoPage.jsx';
import Caricamento from './Caricamento.jsx';

/**
 * Protegge un'area dell'applicazione: senza accesso reindirizza al login,
 * con un ruolo diverso da quello richiesto mostra l'accesso negato (RNF_A_1).
 * Il controllo lato client migliora la navigazione ma non sostituisce i
 * controlli del backend, che restano l'unica garanzia.
 */
export default function RottaProtetta({ ruolo }) {
  const { stato, utente } = useAutenticazione();
  const location = useLocation();

  if (stato === 'verifica') {
    return <Caricamento testo="Verifica dell'accesso in corso…" />;
  }
  if (!utente) {
    return <Navigate to="/login" replace state={{ da: location.pathname }} />;
  }
  if (ruolo && utente.ruolo !== ruolo) {
    return <AccessoNegatoPage />;
  }
  return <Outlet />;
}
