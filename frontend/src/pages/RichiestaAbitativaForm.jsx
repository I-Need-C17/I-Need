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

const MESSAGGIO_DATE_CAMPO = 'La data di fine permanenza deve essere successiva alla data di inizio permanenza.';
const MESSAGGIO_DATE_NON_COERENTI = 'Impossibile creare la richiesta: la data di fine permanenza deve essere '
  + 'successiva alla data di inizio permanenza. Correggi le date e riprova.';
const MESSAGGIO_CAMPI_MANCANTI = 'Selezionare città e zona e inserire entrambe le date.';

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
  const [erroriCampi, setErroriCampi] = useState({});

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
    const errori = {};
    const area = zoneDisponibili.find((elemento) => elemento.zona === zona);
    if (!citta) {
      errori.citta = 'Selezionare una città.';
    }
    if (!zona || !area) {
      errori.zona = 'Selezionare una zona o quartiere.';
    }
    if (!dataInizio) {
      errori.dataInizio = 'Inserire la data di inizio.';
    }
    if (!dataFine) {
      errori.dataFine = 'Inserire la data di fine.';
    }
    const campiMancanti = Object.keys(errori).length > 0;
    if (dataInizio && dataFine && dataFine <= dataInizio) {
      errori.dataInizio = MESSAGGIO_DATE_CAMPO;
      errori.dataFine = MESSAGGIO_DATE_CAMPO;
    }
    setErroriCampi(errori);
    if (Object.keys(errori).length > 0) {
      // UC_GR_1 flusso 5.b, SC_GR_2: messaggio specifico quando l'unico errore è il periodo.
      setErrore(campiMancanti ? MESSAGGIO_CAMPI_MANCANTI : MESSAGGIO_DATE_NON_COERENTI);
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
                  className={`form-select${erroriCampi.citta ? ' is-invalid' : ''}`}
                  value={citta}
                  onChange={(evento) => {
                    setCitta(evento.target.value);
                    setZona('');
                    setErroriCampi((precedenti) => ({ ...precedenti, citta: undefined, zona: undefined }));
                  }}
                  required
                >
                  <option value="">Seleziona una città</option>
                  {cittaDisponibili.map((valore) => <option key={valore} value={valore}>{valore}</option>)}
                </select>
                {erroriCampi.citta && <div className="invalid-feedback">{erroriCampi.citta}</div>}
              </div>
              <div className="col-md-6">
                <label htmlFor="zona" className="form-label">Zona o quartiere</label>
                <select
                  id="zona"
                  className={`form-select${erroriCampi.zona ? ' is-invalid' : ''}`}
                  value={zona}
                  onChange={(evento) => {
                    setZona(evento.target.value);
                    setErroriCampi((precedenti) => ({ ...precedenti, zona: undefined }));
                  }}
                  disabled={!citta}
                  required
                >
                  <option value="">Seleziona una zona</option>
                  {zoneDisponibili.map((area) => <option key={area.id} value={area.zona}>{area.zona}</option>)}
                </select>
                {erroriCampi.zona && <div className="invalid-feedback">{erroriCampi.zona}</div>}
              </div>
              <div className="col-md-6">
                <label htmlFor="dataInizio" className="form-label">Data di inizio</label>
                <input
                  id="dataInizio"
                  type="date"
                  className={`form-control${erroriCampi.dataInizio ? ' is-invalid' : ''}`}
                  value={dataInizio}
                  onChange={(evento) => {
                    setDataInizio(evento.target.value);
                    setErroriCampi((precedenti) => ({
                      ...precedenti,
                      dataInizio: undefined,
                      dataFine: undefined,
                    }));
                  }}
                  required
                />
                {erroriCampi.dataInizio && <div className="invalid-feedback">{erroriCampi.dataInizio}</div>}
              </div>
              <div className="col-md-6">
                <label htmlFor="dataFine" className="form-label">Data di fine</label>
                <input
                  id="dataFine"
                  type="date"
                  className={`form-control${erroriCampi.dataFine ? ' is-invalid' : ''}`}
                  value={dataFine}
                  onChange={(evento) => {
                    setDataFine(evento.target.value);
                    setErroriCampi((precedenti) => ({
                      ...precedenti,
                      dataInizio: undefined,
                      dataFine: undefined,
                    }));
                  }}
                  required
                />
                {erroriCampi.dataFine && <div className="invalid-feedback">{erroriCampi.dataFine}</div>}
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
