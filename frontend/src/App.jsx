import { Navigate, Route, Routes } from 'react-router-dom';
import Caricamento from './components/Caricamento.jsx';
import Layout from './components/Layout.jsx';
import RottaProtetta from './components/RottaProtetta.jsx';
import { useAutenticazione } from './hooks/useAutenticazione.js';
import { NAVIGAZIONE, RUOLI, SEZIONI, homeDelRuolo } from './navigazione.js';
import HomePage from './pages/HomePage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import RichiestaAbitativaForm from './pages/RichiestaAbitativaForm.jsx';
import RichiesteAbitativeView from './pages/RichiesteAbitativeView.jsx';
import SezioneInPreparazione from './pages/SezioneInPreparazione.jsx';
import AbitazioneView from './pages/AbitazioneView.jsx';
import AlloggioForm from './pages/AlloggioForm.jsx';
import ElencoRichiesteAbitativeView from './pages/ElencoRichiesteAbitativeView.jsx';
import GraduatoriaHostView from './pages/GraduatoriaHostView.jsx';
import DettaglioHostView from './pages/DettaglioHostView.jsx';
import ProposteAbbinamentoView from './pages/ProposteAbbinamentoView.jsx';
import DettaglioPropostaView from './pages/DettaglioPropostaView.jsx';
import ConvivenzeView from './pages/ConvivenzeView.jsx';
import DettaglioConvivenzaView from './pages/DettaglioConvivenzaView.jsx';

/** Reindirizza alla home del ruolo, o al login se non c'è un accesso attivo. */
function VersoHome() {
  const { stato, utente } = useAutenticazione();
  if (stato === 'verifica') {
    return <Caricamento testo="Verifica dell'accesso in corso…" pienaPagina />;
  }
  return <Navigate to={utente ? homeDelRuolo(utente.ruolo) : '/login'} replace />;
}

/**
 * Routing per ruolo: /guest, /host e /operator, ciascuna area protetta dal
 * proprio ruolo e con la struttura comune (Layout). Le sezioni dei cinque UC
 * sono definite in navigazione.js (SEZIONI).
 */
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      {Object.values(RUOLI).map((ruolo) => (
        <Route key={ruolo} path={NAVIGAZIONE[ruolo].home} element={<RottaProtetta ruolo={ruolo} />}>
          <Route element={<Layout />}>
            <Route index element={<HomePage />} />
            {SEZIONI[ruolo].map((sezione) => (
              <Route
                key={sezione.percorso}
                path={sezione.percorso}
                element={
                  sezione.boundary === 'AbitazioneView'
                    ? <AbitazioneView />
                    : sezione.boundary === 'AlloggioForm'
                      ? <AlloggioForm />
                      : sezione.boundary === 'RichiesteAbitativeView'
                        ? <RichiesteAbitativeView />
                        : sezione.boundary === 'RichiestaAbitativaForm'
                          ? <RichiestaAbitativaForm />
                          : sezione.boundary === 'ElencoRichiesteAbitativeView'
                            ? <ElencoRichiesteAbitativeView />
                            : sezione.boundary === 'GraduatoriaHostView'
                              ? <GraduatoriaHostView />
                              : sezione.boundary === 'DettaglioHostView'
                                ? <DettaglioHostView />
                                : sezione.boundary === 'ProposteAbbinamentoView'
                                  ? <ProposteAbbinamentoView />
                                  : sezione.boundary === 'DettaglioPropostaView'
                                    ? <DettaglioPropostaView />
                                    : sezione.boundary === 'ConvivenzeView'
                                      ? <ConvivenzeView />
                                      : sezione.boundary === 'DettaglioConvivenzaView'
                                        ? <DettaglioConvivenzaView />
                                        : <SezioneInPreparazione
                                            titolo={sezione.titolo}
                                            uc={sezione.uc}
                                            boundary={sezione.boundary}
                                          />
                }
              />
            ))}
          </Route>
        </Route>
      ))}
      <Route path="*" element={<VersoHome />} />
    </Routes>
  );
}
