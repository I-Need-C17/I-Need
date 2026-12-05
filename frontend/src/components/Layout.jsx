import { useEffect, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import { NAVIGAZIONE } from '../navigazione.js';

function IconaVoce({ percorso, isHome }) {
  const props = {
    width: 18,
    height: 18,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth: 1.75,
    strokeLinecap: 'round',
    strokeLinejoin: 'round',
    className: 'ineed-nav-icon',
    'aria-hidden': true,
  };

  if (isHome) {
    return (
      <svg {...props}>
        <path d="M3 10.5 12 3l9 7.5" />
        <path d="M5 9.5V20a1 1 0 0 0 1 1h4v-6h4v6h4a1 1 0 0 0 1-1V9.5" />
      </svg>
    );
  }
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
      <circle cx="12" cy="12" r="9" />
      <path d="M12 8v4l2.5 2.5" />
    </svg>
  );
}

function titoloPagina(pathname, navigazione) {
  if (!navigazione) {
    return 'I-Need';
  }
  const esatta = navigazione.voci.find((voce) => voce.percorso === pathname);
  if (esatta) {
    return esatta.percorso === navigazione.home
      ? `I-Need — Home ${navigazione.etichetta}`
      : `I-Need — ${esatta.etichetta}`;
  }
  const corrispondenza = [...navigazione.voci]
    .filter((voce) => voce.percorso !== navigazione.home && pathname.startsWith(voce.percorso))
    .sort((a, b) => b.percorso.length - a.percorso.length)[0];
  return corrispondenza ? `I-Need — ${corrispondenza.etichetta}` : `I-Need — ${navigazione.etichetta}`;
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
    document.title = titoloPagina(location.pathname, navigazione);
  }, [location.pathname, navigazione]);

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
              <IconaVoce percorso={voce.percorso} isHome={voce.percorso === navigazione.home} />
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
