import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaAree, registraAlloggio } from '../services/abitazioneService.js';

const TIPOLOGIE = [
  'Stanza singola',
  'Stanza singola in appartamento condiviso',
  'Stanza singola con bagno privato',
  'Monolocale',
  'Appartamento',
];

export default function AlloggioForm() {
  const navigate = useNavigate();
  const [aree, setAree] = useState([]);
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
    setErrori((precedenti) => ({ ...precedenti, [name]: '' }));
  };

  const conferma = async (evento) => {
    evento.preventDefault();
    setMessaggio('');
    const erroriValidazione = {};
    if (!dati.idArea) erroriValidazione.idArea = 'Selezionare un\'area geografica.';
    if (!dati.indirizzo.trim()) erroriValidazione.indirizzo = 'Inserire l\'indirizzo.';
    if (!dati.tipologia) erroriValidazione.tipologia = 'Selezionare una tipologia.';
    if (!dati.dataInizioDisponibilita) erroriValidazione.dataInizioDisponibilita = 'Inserire la data di inizio.';
    if (!dati.dataFineDisponibilita) erroriValidazione.dataFineDisponibilita = 'Inserire la data di fine.';
    setErrori(erroriValidazione);
    if (Object.keys(erroriValidazione).length > 0) {
      setTipoMessaggio('errore');
      setMessaggio('Valorizzare tutti i campi dell\'abitazione.');
      return;
    }
    if (dati.dataFineDisponibilita <= dati.dataInizioDisponibilita) {
      setErrori({ dataFineDisponibilita: 'La data di fine deve essere successiva alla data di inizio.' });
      setTipoMessaggio('errore');
      setMessaggio('La data di fine deve essere successiva alla data di inizio.');
      return;
    }
    try {
      const risposta = await registraAlloggio(dati);
      const alloggio = risposta.data;
      setTipoMessaggio('successo');
      setMessaggio(`Abitazione inserita con successo: ${alloggio.codice} - ${alloggio.citta}, ${alloggio.zona}, ${alloggio.indirizzo} - ${alloggio.tipologia} - Dal ${alloggio.dataInizioDisponibilita} al ${alloggio.dataFineDisponibilita} - Stato: Disponibile`);
    } catch (e) {
      setTipoMessaggio('errore');
      setMessaggio(messaggioErrore(e, 'Impossibile completare la registrazione. Riprova.'));
    }
  };

  return (
    <>
      <h1 className="fw-bold mb-4">Inserisci abitazione</h1>
      <AreaMessaggi tipo={tipoMessaggio} testo={messaggio} />
      <form className="row g-3" onSubmit={conferma} data-uc="UC_GA_1" data-boundary="AlloggioForm">
        <div className="col-md-6">
          <label className="form-label" htmlFor="idArea">Citta</label>
          <select className={`form-select${errori.idArea ? ' is-invalid' : ''}`} id="idArea" name="idArea"
            value={dati.idArea} onChange={aggiorna} aria-invalid={Boolean(errori.idArea)}>
            <option value="">Seleziona un'area</option>
            {aree.map((area) => (
              <option key={area.idArea} value={area.idArea}>{area.citta} - {area.zona}</option>
            ))}
          </select>
          {errori.idArea && <div className="invalid-feedback">{errori.idArea}</div>}
        </div>
        <div className="col-md-6">
          <label className="form-label" htmlFor="indirizzo">Indirizzo</label>
          <input className={`form-control${errori.indirizzo ? ' is-invalid' : ''}`} id="indirizzo" name="indirizzo"
            value={dati.indirizzo} onChange={aggiorna} aria-invalid={Boolean(errori.indirizzo)} />
          {errori.indirizzo && <div className="invalid-feedback">{errori.indirizzo}</div>}
        </div>
        <div className="col-md-6">
          <label className="form-label" htmlFor="tipologia">Tipologia di alloggio</label>
          <select className={`form-select${errori.tipologia ? ' is-invalid' : ''}`} id="tipologia" name="tipologia"
            value={dati.tipologia} onChange={aggiorna} aria-invalid={Boolean(errori.tipologia)}>
            <option value="">Seleziona una tipologia</option>
            {TIPOLOGIE.map((tipologia) => <option key={tipologia} value={tipologia}>{tipologia}</option>)}
          </select>
          {errori.tipologia && <div className="invalid-feedback">{errori.tipologia}</div>}
        </div>
        <div className="col-md-3">
          <label className="form-label" htmlFor="dataInizioDisponibilita">Data di inizio disponibilita</label>
          <input className={`form-control${errori.dataInizioDisponibilita ? ' is-invalid' : ''}`} type="date"
            id="dataInizioDisponibilita" name="dataInizioDisponibilita" value={dati.dataInizioDisponibilita}
            onChange={aggiorna} aria-invalid={Boolean(errori.dataInizioDisponibilita)} />
          {errori.dataInizioDisponibilita && <div className="invalid-feedback">{errori.dataInizioDisponibilita}</div>}
        </div>
        <div className="col-md-3">
          <label className="form-label" htmlFor="dataFineDisponibilita">Data di fine disponibilita</label>
          <input className={`form-control${errori.dataFineDisponibilita ? ' is-invalid' : ''}`} type="date"
            id="dataFineDisponibilita" name="dataFineDisponibilita" value={dati.dataFineDisponibilita}
            onChange={aggiorna} aria-invalid={Boolean(errori.dataFineDisponibilita)} />
          {errori.dataFineDisponibilita && <div className="invalid-feedback">{errori.dataFineDisponibilita}</div>}
        </div>
        <div className="col-12 d-flex gap-2">
          <button type="submit" className="btn btn-primary">Conferma inserimento</button>
          <button type="button" className="btn btn-outline-secondary" onClick={() => navigate('/host/abitazione')}>Annulla</button>
        </div>
      </form>
    </>
  );
}
