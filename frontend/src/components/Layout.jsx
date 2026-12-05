import { useEffect, useState } from 'react';
import { NavLink, Outlet, matchPath, useLocation, useNavigate } from 'react-router-dom';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { NAVIGAZIONE, SEZIONI } from '../navigazione.js';
import IconaSezione from './IconaSezione.jsx';

function titoloPagina(pathname, ruolo, navigazione) {
  if (!navigazione) {
    return 'I-Need';
  }
  const sezioniRuolo = SEZIONI[ruolo] ?? [];
  const sezioneAttiva = sezioniRuolo.find((sezione) =>
    Boolean(matchPath({ path: `${navigazione.home}/${sezione.percorso}`, end: true }, pathname))
  );
  if (sezioneAttiva) {
    return `I-Need — ${sezioneAttiva.titolo}`;
  }
  const voceMenu = navigazione.voci.find((voce) => voce.percorso === pathname);
  if (voceMenu) {
    return voceMenu.percorso === navigazione.home
      ? `I-Need — Home ${navigazione.etichetta}`
      : `I-Need — ${voceMenu.etichetta}`;
  }
  return `I-Need — ${navigazione.etichetta}`;
}

/**
 * Shell principale dell'area autenticata con sidebar laterale e drawer responsive su mobile/tablet.
 */
export default function Layout() {
  const { utente, esci } = useAutenticazione();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuAperto, setMenuAperto] = useState(false);

  const navigazione = NAVIGAZIONE[utente?.ruolo];
  const nominativo = [utente?.nome, utente?.cognome].filter(Boolean).join(' ');

  useEffect(() => {
    setMenuAperto(false);
  }, [location.pathname]);

  useEffect(() => {
    document.title = titoloPagina(location.pathname, utente?.ruolo, navigazione);
  }, [location.pathname, utente?.ruolo, navigazione]);

  useEffect(() => {
    if (!menuAperto) {
      return undefined;
    }
    const gestisciTasto = (evento) => {
      if (evento.key === 'Escape') {
        setMenuAperto(false);
      }
    };
    window.addEventListener('keydown', gestisciTasto);
    return () => window.removeEventListener('keydown', gestisciTasto);
  }, [menuAperto]);

  const gestisciUscita = async () => {
    await esci();
    navigate('/login', { replace: true });
  };

  return (
    <div className="ineed-shell">
      <a className="ineed-skip-link" href="#contenuto-principale">
        Vai al contenuto principale
      </a>

      <header className="ineed-mobile-bar d-lg-none">
        <div className="d-flex align-items-center gap-2">
          <img src="/logo-ineed-mark.svg" alt="" width="30" height="19" aria-hidden="true" />
          <span className="fw-bold" style={{ color: 'var(--ineed-logo-dark)' }}>
            I-Need
          </span>
        </div>
        <button
          type="button"
          className="btn btn-outline-secondary btn-sm"
          aria-expanded={menuAperto}
          aria-controls="sidebar-principale"
          aria-label={menuAperto ? 'Chiudi menu di navigazione' : 'Apri menu di navigazione'}
          onClick={() => setMenuAperto((aperto) => !aperto)}
        >
          <svg
            width="18"
            height="18"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            aria-hidden="true"
          >
            {menuAperto ? (
              <>
                <path d="M6 6l12 12" />
                <path d="M18 6 6 18" />
              </>
            ) : (
              <>
                <path d="M4 7h16" />
                <path d="M4 12h16" />
                <path d="M4 17h16" />
              </>
            )}
          </svg>
          <span>Menu</span>
        </button>
      </header>

      {menuAperto && (
        <div className="ineed-backdrop d-lg-none" aria-hidden="true" onClick={() => setMenuAperto(false)} />
      )}

      <aside
        id="sidebar-principale"
        className={`ineed-sidebar${menuAperto ? ' is-open' : ''}`}
        aria-label="Navigazione principale"
      >
        <div className="ineed-sidebar-brand justify-content-between">
          <div className="d-flex align-items-center gap-2">
            <img src="/logo-ineed-mark.svg" alt="" width="34" height="22" aria-hidden="true" />
            <span>I-Need</span>
          </div>
          <button
            type="button"
            className="btn-close d-lg-none"
            aria-label="Chiudi menu"
            onClick={() => setMenuAperto(false)}
          />
        </div>

        <nav className="nav flex-column gap-1">
          {navigazione?.voci.map((voce) => (
            <NavLink
              key={voce.percorso}
              to={voce.percorso}
              end={voce.percorso === navigazione.home}
              onClick={() => setMenuAperto(false)}
              className={({ isActive }) => `ineed-nav-link${isActive ? ' is-active' : ''}`}
            >
              <IconaSezione
                percorso={voce.percorso}
                isHome={voce.percorso === navigazione.home}
                className="ineed-nav-icon"
              />
              <span>{voce.etichetta}</span>
            </NavLink>
          ))}
        </nav>

        <div className="ineed-sidebar-footer">
          <div className="text-muted small fw-semibold px-2" data-testid="ruolo-utente">
            {navigazione?.etichetta}
          </div>
          {nominativo && (
            <div className="small px-2 mb-3 text-truncate" title={nominativo}>
              {nominativo}
            </div>
          )}
          <button type="button" className="btn btn-outline-secondary btn-sm w-100" onClick={gestisciUscita}>
            Esci
          </button>
        </div>
      </aside>

      <main id="contenuto-principale" className="ineed-main" tabIndex={-1}>
        <div className="ineed-page-container">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
