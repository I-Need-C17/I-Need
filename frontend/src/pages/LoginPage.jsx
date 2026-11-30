import { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { homeDelRuolo, percorsoDelRuolo } from '../navigazione.js';
import { messaggioErrore } from '../services/apiClient.js';

/**
 * Accesso con email e password degli account preconfigurati (RF_GU_3). Le
 * credenziali sono verificate dal backend; dopo l'accesso si apre la home del
 * ruolo, oppure la pagina richiesta prima del login se appartiene al ruolo.
 */
export default function LoginPage() {
  const { stato, utente, accedi } = useAutenticazione();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errore, setErrore] = useState('');
  const [invio, setInvio] = useState(false);

  if (stato === 'verifica') {
    return <Caricamento testo="Verifica dell'accesso in corso…" />;
  }
  if (utente) {
    return <Navigate to={homeDelRuolo(utente.ruolo)} replace />;
  }

  const gestisciInvio = async (evento) => {
    evento.preventDefault();
    if (!email.trim() || !password) {
      setErrore('Inserire email e password.');
      return;
    }
    setErrore('');
    setInvio(true);
    try {
      const autenticato = await accedi(email.trim(), password);
      const richiesta = location.state?.da;
      const destinazione = percorsoDelRuolo(autenticato.ruolo, richiesta) ? richiesta : homeDelRuolo(autenticato.ruolo);
      navigate(destinazione, { replace: true });
    } catch (eccezione) {
      setErrore(
        eccezione?.response?.status === 401
          ? 'Email o password non corretti.'
          : messaggioErrore(eccezione, "Impossibile completare l'accesso. Riprova più tardi.")
      );
      setInvio(false);
    }
  };

  return (
    <main className="d-flex justify-content-center align-items-center min-vh-100 bg-light">
      <div className="card shadow-sm" style={{ width: '100%', maxWidth: '24rem' }}>
        <div className="card-body p-4">
          <h1 className="h3 fw-bold mb-1">I-Need</h1>
          <p className="text-muted mb-4">Accedi al tuo account</p>
          <AreaMessaggi tipo="errore" testo={errore} />
          <form onSubmit={gestisciInvio} noValidate>
            <div className="mb-3">
              <label htmlFor="email" className="form-label">
                Email
              </label>
              <input
                id="email"
                type="email"
                className="form-control"
                autoComplete="username"
                value={email}
                onChange={(evento) => setEmail(evento.target.value)}
              />
            </div>
            <div className="mb-4">
              <label htmlFor="password" className="form-label">
                Password
              </label>
              <input
                id="password"
                type="password"
                className="form-control"
                autoComplete="current-password"
                value={password}
                onChange={(evento) => setPassword(evento.target.value)}
              />
            </div>
            <button type="submit" className="btn btn-dark w-100" disabled={invio}>
              {invio ? 'Accesso in corso…' : 'Accedi'}
            </button>
          </form>
        </div>
      </div>
    </main>
  );
}
