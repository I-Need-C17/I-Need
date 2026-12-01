import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import {
  elencaAree,
  presentaRichiesta,
  verificaPresentabilita,
} from '../services/richiesteAbitativeService.js';

export default function RichiestaAbitativaForm() {
  const navigate = useNavigate();
  const [aree, setAree] = useState([]);
  const [citta, setCitta] = useState('');
  const [zona, setZona] = useState('');
  const [dataInizio, setDataInizio] = useState('');
  const [dataFine, setDataFine] = useState('');
  const [presentabilita, setPresentabilita] = useState(null);
  const [caricamento, setCaricamento] = useState(true);
  const [invio, setInvio] = useState(false);
  const [errore, setErrore] = useState('');

  const cittaDisponibili = useMemo(
    () => [...new Set(aree.map((area) => area.citta))],
    [aree]
  );
  const zoneDisponibili = useMemo(
    () => aree.filter((area) => area.citta === citta),
    [aree, citta]
  );

  useEffect(() => {
    let attivo = true;
    Promise.all([elencaAree(), verificaPresentabilita()])
      .then(([elencoAree, statoPresentabilita]) => {
        if (attivo) {
          setAree(elencoAree);
          setPresentabilita(statoPresentabilita);
        }
      })
      .catch((eccezione) => {
        if (attivo) {
          setErrore(messaggioErrore(eccezione, 'Impossibile caricare il modulo. Riprova più tardi.'));
        }
      })
      .finally(() => {
        if (attivo) {
          setCaricamento(false);
        }
      });
    return () => {
      attivo = false;
    };
  }, []);

  const gestisciInvio = async (evento) => {
    evento.preventDefault();
    setErrore('');
    const area = zoneDisponibili.find((elemento) => elemento.zona === zona);
    if (!area || !dataInizio || !dataFine) {
      setErrore('Selezionare città e zona e inserire entrambe le date.');
      return;
    }
    if (dataFine <= dataInizio) {
      setErrore('La data di fine deve essere successiva alla data di inizio.');
      return;
    }

    setInvio(true);
    try {
      const conferma = await presentaRichiesta({
        areaId: area.id,
        dataInizio,
        dataFine,
      });
      navigate('/guest/richieste', { replace: true, state: { conferma } });
    } catch (eccezione) {
      setErrore(messaggioErrore(eccezione, 'Impossibile registrare la richiesta. Riprova più tardi.'));
      setInvio(false);
    }
  };

  if (caricamento) {
    return <Caricamento testo="Caricamento del modulo…" />;
  }

  return (
    <>
      <h1 className="fw-bold mb-4">Crea richiesta abitativa</h1>
      {errore && <AreaMessaggi tipo="errore" testo={errore} />}
      {presentabilita?.consentita !== true ? (
        <>
          {presentabilita && <AreaMessaggi tipo="info" testo={presentabilita.motivo} />}
          <button type="button" className="btn btn-outline-secondary" onClick={() => navigate('/guest/richieste')}>
            Torna alle richieste
          </button>
        </>
      ) : (
        <form onSubmit={gestisciInvio} noValidate>
          <fieldset disabled={invio}>
            <legend className="h5 mb-3">Area geografica e periodo di permanenza</legend>
            <div className="row g-3 mb-4">
              <div className="col-md-6">
                <label htmlFor="citta" className="form-label">Città</label>
                <select
                  id="citta"
                  className="form-select"
                  value={citta}
                  onChange={(evento) => {
                    setCitta(evento.target.value);
                    setZona('');
                  }}
                  required
                >
                  <option value="">Seleziona una città</option>
                  {cittaDisponibili.map((valore) => <option key={valore} value={valore}>{valore}</option>)}
                </select>
              </div>
              <div className="col-md-6">
                <label htmlFor="zona" className="form-label">Zona o quartiere</label>
                <select
                  id="zona"
                  className="form-select"
                  value={zona}
                  onChange={(evento) => setZona(evento.target.value)}
                  disabled={!citta}
                  required
                >
                  <option value="">Seleziona una zona</option>
                  {zoneDisponibili.map((area) => <option key={area.id} value={area.zona}>{area.zona}</option>)}
                </select>
              </div>
              <div className="col-md-6">
                <label htmlFor="dataInizio" className="form-label">Data di inizio</label>
                <input
                  id="dataInizio"
                  type="date"
                  className="form-control"
                  value={dataInizio}
                  onChange={(evento) => setDataInizio(evento.target.value)}
                  required
                />
              </div>
              <div className="col-md-6">
                <label htmlFor="dataFine" className="form-label">Data di fine</label>
                <input
                  id="dataFine"
                  type="date"
                  className="form-control"
                  value={dataFine}
                  onChange={(evento) => setDataFine(evento.target.value)}
                  required
                />
              </div>
            </div>
            <button type="submit" className="btn btn-dark me-2" disabled={invio}>
              {invio ? 'Registrazione in corso…' : 'Conferma richiesta'}
            </button>
            <button
              type="button"
              className="btn btn-outline-secondary"
              disabled={invio}
              onClick={() => navigate('/guest/richieste')}
            >
              Annulla
            </button>
          </fieldset>
        </form>
      )}
    </>
  );
}
