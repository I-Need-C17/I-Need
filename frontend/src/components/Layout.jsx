import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { NAVIGAZIONE } from '../navigazione.js';

/**
 * Struttura comune delle pagine autenticate (mockup MU_GUEST, MU_HOST,
 * MU_OPERATOR): barra laterale con il marchio I-Need, le voci del ruolo e, in
 * fondo, il ruolo, il nominativo e il comando di uscita (RF_GU_4).
 */
export default function Layout() {
  const { utente, esci } = useAutenticazione();
  const navigate = useNavigate();
  const navigazione = NAVIGAZIONE[utente?.ruolo];
  const nominativo = [utente?.nome, utente?.cognome].filter(Boolean).join(' ');

  const gestisciUscita = async () => {
    await esci();
    navigate('/login', { replace: true });
  };

  return (
    <div className="d-flex min-vh-100">
      <aside
        className="d-flex flex-column flex-shrink-0 bg-light border-end p-3"
        style={{ width: '17rem' }}
        aria-label="Navigazione principale"
      >
        <div className="fs-4 fw-bold px-2 mb-3">I-Need</div>
        <nav className="nav nav-pills flex-column gap-1">
          {navigazione?.voci.map((voce) => (
            <NavLink
              key={voce.percorso}
              to={voce.percorso}
              end={voce.percorso === navigazione.home}
              className={({ isActive }) =>
                `nav-link text-dark ${isActive ? 'bg-secondary-subtle fw-semibold' : ''}`
              }
            >
              {voce.etichetta}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto pt-3 border-top">
          <div className="text-muted small px-2" data-testid="ruolo-utente">
            {navigazione?.etichetta}
          </div>
          {nominativo && <div className="small px-2 mb-2">{nominativo}</div>}
          <button type="button" className="btn btn-outline-secondary btn-sm w-100" onClick={gestisciUscita}>
            Esci
          </button>
        </div>
      </aside>
      <main className="flex-grow-1 p-4 p-lg-5">
        <Outlet />
      </main>
    </div>
  );
}
