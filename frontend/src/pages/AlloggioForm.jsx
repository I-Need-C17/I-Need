import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaAree, registraAlloggio } from '../services/abitazioneService.js';

const TIPOLOGIE = [
  'Stanza singola in appartamento condiviso',
  'Stanza doppia in appartamento condiviso',
  'Appartamento intero',
];

const MESSAGGIO_PERIODO_NON_VALIDO = 'Il periodo di disponibilità non è valido: la data di fine deve essere successiva alla data di inizio. Correggi le date per proseguire';

function dataItaliana(data) {
  const [anno, mese, giorno] = data.split('-');
  return `${giorno}/${mese}/${anno}`;
}

export default function AlloggioForm() {
  const navigate = useNavigate();
  const [aree, setAree] = useState([]);
  const [citta, setCitta] = useState('');
  const [dati, setDati] = useState({
    idArea: '',
    indirizzo: '',
    tipologia: '',
    dataInizioDisponibilita: '',
    dataFineDisponibilita: '',
  });
  const [messaggio, setMessaggio] = useState('');
  const [tipoMessaggio, setTipoMessaggio] = useState('info');
  const [errori, setErrori] = useState({});

  useEffect(() => {
    recuperaAree()
      .then((risposta) => setAree(risposta.data))
      .catch((e) => {
        setTipoMessaggio('errore');
        setMessaggio(messaggioErrore(e, 'Impossibile caricare le aree geografiche.'));
      });
  }, []);

  const aggiorna = (evento) => {
    const { name, value } = evento.target;
    setDati((precedente) => ({ ...precedente, [name]: value }));
    setErrori((precedenti) => {
      const aggiornati = { ...precedenti, [name]: '' };
      if (name === 'dataInizioDisponibilita' || name === 'dataFineDisponibilita') {
        const inizio = name === 'dataInizioDisponibilita' ? value : dati.dataInizioDisponibilita;
        const fine = name === 'dataFineDisponibilita' ? value : dati.dataFineDisponibilita;
        if (inizio && fine && fine > inizio) {
          delete aggiornati.periodo;
        }
      }
      return aggiornati;
    });
  };

  const aggiornaCitta = (evento) => {
    const nuovaCitta = evento.target.value;
    const areeCitta = aree.filter((area) => area.citta === nuovaCitta);
    setCitta(nuovaCitta);
    setDati((precedente) => ({
      ...precedente,
      idArea: areeCitta.length === 1 ? areeCitta[0].idArea : '',
    }));
    setErrori((precedenti) => ({ ...precedenti, citta: '', idArea: '' }));
  };

  const aggiornaZona = (evento) => {
    setDati((precedente) => ({ ...precedente, idArea: evento.target.value }));
    setErrori((precedenti) => ({ ...precedenti, idArea: '' }));
  };

  const conferma = async (evento) => {
    evento.preventDefault();
    setMessaggio('');
    const erroriValidazione = {};
    if (!citta) erroriValidazione.citta = 'Selezionare una città.';
    if (!dati.idArea) erroriValidazione.idArea = 'Selezionare una zona o un quartiere.';
    if (!dati.indirizzo.trim()) erroriValidazione.indirizzo = 'Inserire l\'indirizzo.';
    if (!dati.tipologia) erroriValidazione.tipologia = 'Selezionare una tipologia.';
    if (!dati.dataInizioDisponibilita) erroriValidazione.dataInizioDisponibilita = 'Inserire la data di inizio.';
    if (!dati.dataFineDisponibilita) erroriValidazione.dataFineDisponibilita = 'Inserire la data di fine.';
    setErrori(erroriValidazione);
    if (Object.keys(erroriValidazione).length > 0) {
      setTipoMessaggio('errore');
      setMessaggio('Compilare tutti i campi obbligatori dell\'abitazione.');
      return;
    }
    if (dati.dataFineDisponibilita <= dati.dataInizioDisponibilita) {
      setErrori({ periodo: MESSAGGIO_PERIODO_NON_VALIDO });
      return;
    }
    try {
      const risposta = await registraAlloggio(dati);
      const alloggio = risposta.data;
      const riepilogo = `Abitazione inserita con successo: ${alloggio.codice} – ${alloggio.citta}, ${alloggio.zona}, ${alloggio.indirizzo} – ${alloggio.tipologia} – Dal ${dataItaliana(alloggio.dataInizioDisponibilita)} al ${dataItaliana(alloggio.dataFineDisponibilita)} – Stato: Disponibile`;
      navigate('/host/abitazione', {
        replace: true,
        state: { alloggio, messaggioSuccesso: riepilogo },
      });
    } catch (e) {
      setTipoMessaggio('errore');
      setMessaggio(messaggioErrore(e, 'Impossibile completare la registrazione. Riprova.'));
    }
  };

  return (
    <>
      <div className="ineed-page-header">
        <h1 className="ineed-page-title">Inserisci abitazione</h1>
      </div>
      <AreaMessaggi tipo={tipoMessaggio} testo={messaggio} />
      <div className="ineed-card p-4">
        <form className="row g-3" onSubmit={conferma} data-uc="UC_GA_1" data-boundary="AlloggioForm">
          <div className="col-md-6">
            <label className="form-label" htmlFor="idCitta">Città</label>
            <select
              className={`form-select${errori.citta ? ' is-invalid' : ''}`}
              id="idCitta"
              name="citta"
              value={citta}
              onChange={aggiornaCitta}
              aria-invalid={Boolean(errori.citta)}
              aria-describedby={errori.citta ? 'errore-citta' : undefined}
            >
              <option value="">Seleziona una città</option>
              {[...new Set(aree.map((area) => area.citta))].map((nomeCitta) => (
                <option key={nomeCitta} value={nomeCitta}>{nomeCitta}</option>
              ))}
            </select>
            {errori.citta && <div id="errore-citta" className="invalid-feedback">{errori.citta}</div>}
          </div>
          <div className="col-md-6">
            <label className="form-label" htmlFor="idZona">Zona o quartiere</label>
            <select
              className={`form-select${errori.idArea ? ' is-invalid' : ''}`}
              id="idZona"
              name="idArea"
              value={dati.idArea}
              onChange={aggiornaZona}
              disabled={!citta}
              aria-invalid={Boolean(errori.idArea)}
              aria-describedby={
                [errori.idArea ? 'errore-idArea' : null, !citta ? 'aiuto-idZona' : null]
                  .filter(Boolean)
                  .join(' ') || undefined
              }
            >
              <option value="">Seleziona una zona o un quartiere</option>
              {aree.filter((area) => area.citta === citta).map((area) => (
                <option key={area.idArea} value={area.idArea}>{area.zona}</option>
              ))}
            </select>
            {errori.idArea && <div id="errore-idArea" className="invalid-feedback">{errori.idArea}</div>}
            {!citta && <div id="aiuto-idZona" className="form-text">Seleziona prima una città per abilitare le zone.</div>}
          </div>
          <div className="col-md-6">
            <label className="form-label" htmlFor="indirizzo">Indirizzo</label>
            <input
              className={`form-control${errori.indirizzo ? ' is-invalid' : ''}`}
              id="indirizzo"
              name="indirizzo"
              value={dati.indirizzo}
              onChange={aggiorna}
              aria-invalid={Boolean(errori.indirizzo)}
              aria-describedby={errori.indirizzo ? 'errore-indirizzo' : undefined}
            />
            {errori.indirizzo && <div id="errore-indirizzo" className="invalid-feedback">{errori.indirizzo}</div>}
          </div>
          <div className="col-md-6">
            <label className="form-label" htmlFor="tipologia">Tipologia di alloggio</label>
            <select
              className={`form-select${errori.tipologia ? ' is-invalid' : ''}`}
              id="tipologia"
              name="tipologia"
              value={dati.tipologia}
              onChange={aggiorna}
              aria-invalid={Boolean(errori.tipologia)}
              aria-describedby={errori.tipologia ? 'errore-tipologia' : undefined}
            >
              <option value="">Seleziona una tipologia</option>
              {TIPOLOGIE.map((tipologia) => <option key={tipologia} value={tipologia}>{tipologia}</option>)}
            </select>
            {errori.tipologia && <div id="errore-tipologia" className="invalid-feedback">{errori.tipologia}</div>}
          </div>
          <div className="col-md-6 col-lg-3">
            <label className="form-label" htmlFor="dataInizioDisponibilita">Data di inizio disponibilità</label>
            <input
              className={`form-control${errori.dataInizioDisponibilita || errori.periodo ? ' is-invalid' : ''}`}
              type="date"
              id="dataInizioDisponibilita"
              name="dataInizioDisponibilita"
              value={dati.dataInizioDisponibilita}
              onChange={aggiorna}
              aria-invalid={Boolean(errori.dataInizioDisponibilita || errori.periodo)}
              aria-describedby={
                errori.dataInizioDisponibilita
                  ? 'errore-dataInizioDisponibilita'
                  : errori.periodo
                    ? 'errore-periodo'
                    : undefined
              }
            />
            {errori.dataInizioDisponibilita && (
              <div id="errore-dataInizioDisponibilita" className="invalid-feedback">
                {errori.dataInizioDisponibilita}
              </div>
            )}
          </div>
          <div className="col-md-6 col-lg-3">
            <label className="form-label" htmlFor="dataFineDisponibilita">Data di fine disponibilità</label>
            <input
              className={`form-control${errori.dataFineDisponibilita || errori.periodo ? ' is-invalid' : ''}`}
              type="date"
              id="dataFineDisponibilita"
              name="dataFineDisponibilita"
              value={dati.dataFineDisponibilita}
              onChange={aggiorna}
              aria-invalid={Boolean(errori.dataFineDisponibilita || errori.periodo)}
              aria-describedby={
                [
                  errori.dataFineDisponibilita ? 'errore-dataFineDisponibilita' : null,
                  errori.periodo ? 'errore-periodo' : null,
                ]
                  .filter(Boolean)
                  .join(' ') || undefined
              }
            />
            {errori.dataFineDisponibilita && (
              <div id="errore-dataFineDisponibilita" className="invalid-feedback">
                {errori.dataFineDisponibilita}
              </div>
            )}
            {errori.periodo && <div id="errore-periodo" className="invalid-feedback">{errori.periodo}</div>}
          </div>
          <div className="col-12 d-flex flex-wrap gap-2 pt-2">
            <button type="submit" className="btn btn-primary">Conferma inserimento</button>
            <button type="button" className="btn btn-outline-secondary" onClick={() => navigate('/host/abitazione')}>
              Annulla
            </button>
          </div>
        </form>
      </div>
    </>
  );
}
