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

  useEffect(() => {
    recuperaAree()
      .then((risposta) => setAree(risposta.data))
      .catch((e) => {
        setTipoMessaggio('errore');
        setMessaggio(messaggioErrore(e, 'Impossibile caricare le aree geografiche.'));
      });
  }, []);

  const aggiorna = (evento) => {
    setDati((precedente) => ({ ...precedente, [evento.target.name]: evento.target.value }));
  };

  const conferma = async (evento) => {
    evento.preventDefault();
    setMessaggio('');
    if (!dati.idArea || !dati.indirizzo.trim() || !dati.tipologia
        || !dati.dataInizioDisponibilita || !dati.dataFineDisponibilita) {
      setTipoMessaggio('errore');
      setMessaggio('Valorizzare tutti i campi dell\'abitazione.');
      return;
    }
    if (dati.dataFineDisponibilita <= dati.dataInizioDisponibilita) {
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
          <select className="form-select" id="idArea" name="idArea" value={dati.idArea} onChange={aggiorna}>
            <option value="">Seleziona un'area</option>
            {aree.map((area) => (
              <option key={area.idArea} value={area.idArea}>{area.citta} - {area.zona}</option>
            ))}
          </select>
        </div>
        <div className="col-md-6">
          <label className="form-label" htmlFor="indirizzo">Indirizzo</label>
          <input className="form-control" id="indirizzo" name="indirizzo" value={dati.indirizzo} onChange={aggiorna} />
        </div>
        <div className="col-md-6">
          <label className="form-label" htmlFor="tipologia">Tipologia di alloggio</label>
          <select className="form-select" id="tipologia" name="tipologia" value={dati.tipologia} onChange={aggiorna}>
            <option value="">Seleziona una tipologia</option>
            {TIPOLOGIE.map((tipologia) => <option key={tipologia} value={tipologia}>{tipologia}</option>)}
          </select>
        </div>
        <div className="col-md-3">
          <label className="form-label" htmlFor="dataInizioDisponibilita">Data di inizio disponibilita</label>
          <input className="form-control" type="date" id="dataInizioDisponibilita" name="dataInizioDisponibilita" value={dati.dataInizioDisponibilita} onChange={aggiorna} />
        </div>
        <div className="col-md-3">
          <label className="form-label" htmlFor="dataFineDisponibilita">Data di fine disponibilita</label>
          <input className="form-control" type="date" id="dataFineDisponibilita" name="dataFineDisponibilita" value={dati.dataFineDisponibilita} onChange={aggiorna} />
        </div>
        <div className="col-12 d-flex gap-2">
          <button type="submit" className="btn btn-primary">Conferma inserimento</button>
          <button type="button" className="btn btn-outline-secondary" onClick={() => navigate('/host/abitazione')}>Annulla</button>
        </div>
      </form>
    </>
  );
}
