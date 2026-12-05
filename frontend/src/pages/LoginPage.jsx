import { useEffect, useState } from 'react';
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

  useEffect(() => {
    document.title = 'I-Need — Accesso';
  }, []);

  if (stato === 'verifica') {
    return <Caricamento testo="Verifica dell'accesso in corso…" pienaPagina />;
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
    <main className="ineed-auth-page">
      <div className="ineed-auth-card">
        <div className="card-body p-4 p-sm-5">
          <div className="text-center mb-2">
            <img src="/logo-ineed.svg" alt="" width="176" height="99" aria-hidden="true" />
          </div>
          <h1 className="visually-hidden">I-Need</h1>
          <p className="text-muted text-center mb-4">Accedi al tuo account</p>
          <div id={errore ? 'errore-login' : undefined}>
            <AreaMessaggi tipo="errore" testo={errore} />
          </div>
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
                aria-invalid={Boolean(errore)}
                aria-describedby={errore ? 'errore-login' : undefined}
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
                aria-invalid={Boolean(errore)}
                aria-describedby={errore ? 'errore-login' : undefined}
                value={password}
                onChange={(evento) => setPassword(evento.target.value)}
              />
            </div>
            <button type="submit" className="btn btn-primary w-100" disabled={invio}>
              {invio ? 'Accesso in corso…' : 'Accedi'}
            </button>
          </form>
        </div>
      </div>
    </main>
  );
}
