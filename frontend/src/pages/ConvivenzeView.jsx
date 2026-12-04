import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import AreaMessaggi from '../components/AreaMessaggi.jsx';
import Caricamento from '../components/Caricamento.jsx';
import { NAVIGAZIONE } from '../navigazione.js';
import { messaggioErrore } from '../services/apiClient.js';
import { recuperaConvivenze } from '../services/convivenzeService.js';

const FILTRI_VUOTI = {
  stato: '',
  inizioDa: '',
  inizioA: '',
  fineDa: '',
  fineA: '',
  nominativoHost: '',
  nominativoGuest: '',
};

function dataItaliana(data) {
  return data ? new Intl.DateTimeFormat('it-IT', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(`${data}T00:00:00`)) : '';
}

function nominativo(nome, cognome) {
  return [nome, cognome].filter(Boolean).join(' ');
}

function etichettaStato(stato) {
  return { ATTIVA: 'Attiva', CONCLUSA: 'Conclusa' }[stato] ?? stato;
}

export default function ConvivenzeView() {
  const [filtri, setFiltri] = useState(FILTRI_VUOTI);
  const [convivenze, setConvivenze] = useState(null);
  const [caricamento, setCaricamento] = useState(true);
  const [errore, setErrore] = useState('');
  const [nessunRisultato, setNessunRisultato] = useState(false);

  const cerca = useCallback(async (criteri, richiestaAttiva = () => true) => {
    if (richiestaAttiva()) {
      setCaricamento(true);
      setErrore('');
      setNessunRisultato(false);
    }
    try {
      const risultato = await recuperaConvivenze(criteri);
      if (richiestaAttiva()) {
        setConvivenze(risultato);
        setNessunRisultato(risultato.length === 0);
      }
    } catch (eccezione) {
      if (richiestaAttiva()) {
        setErrore(messaggioErrore(
          eccezione,
          'Impossibile caricare le convivenze. Riprova più tardi.'
        ));
        if (eccezione?.response?.status !== 400) {
          setConvivenze(null);
        }
      }
    } finally {
      if (richiestaAttiva()) {
        setCaricamento(false);
      }
    }
  }, []);

  useEffect(() => {
    let attivo = true;
    cerca(FILTRI_VUOTI, () => attivo);
    return () => {
      attivo = false;
    };
  }, [cerca]);

  function aggiornaFiltro(evento) {
    const { name, value } = evento.target;
    setFiltri((correnti) => ({ ...correnti, [name]: value }));
  }

  function applicaFiltri(evento) {
    evento.preventDefault();
    cerca(filtri);
  }

  function reimpostaFiltri() {
    setFiltri(FILTRI_VUOTI);
    cerca(FILTRI_VUOTI);
  }

  return (
    <>
      <h1 className="fw-bold mb-4">Convivenze</h1>
      <span className="visually-hidden" data-uc="UC_GC_1">UC_GC_1</span>
      <form className="card mb-4" onSubmit={applicaFiltri} aria-label="Filtri convivenze">
        <div className="card-body">
          <h2 className="h5">Filtra convivenze</h2>
          <div className="row g-3">
            <div className="col-md-4 col-lg-3">
              <label className="form-label" htmlFor="filtro-stato">Stato</label>
              <select id="filtro-stato" className="form-select" name="stato" value={filtri.stato} onChange={aggiornaFiltro}>
                <option value="">Tutti</option>
                <option value="ATTIVA">Attiva</option>
                <option value="CONCLUSA">Conclusa</option>
              </select>
            </div>
            <div className="col-md-4 col-lg-3">
              <label className="form-label" htmlFor="filtro-inizio-da">Periodo di inizio – dal</label>
              <input id="filtro-inizio-da" className="form-control" type="date" name="inizioDa" value={filtri.inizioDa} onChange={aggiornaFiltro} />
            </div>
            <div className="col-md-4 col-lg-3">
              <label className="form-label" htmlFor="filtro-inizio-a">Periodo di inizio – al</label>
              <input id="filtro-inizio-a" className="form-control" type="date" name="inizioA" value={filtri.inizioA} onChange={aggiornaFiltro} />
            </div>
            <div className="col-md-4 col-lg-3">
              <label className="form-label" htmlFor="filtro-fine-da">Periodo di fine – dal</label>
              <input id="filtro-fine-da" className="form-control" type="date" name="fineDa" value={filtri.fineDa} onChange={aggiornaFiltro} />
            </div>
            <div className="col-md-4 col-lg-3">
              <label className="form-label" htmlFor="filtro-fine-a">Periodo di fine – al</label>
              <input id="filtro-fine-a" className="form-control" type="date" name="fineA" value={filtri.fineA} onChange={aggiornaFiltro} />
            </div>
            <div className="col-md-4 col-lg-3">
              <label className="form-label" htmlFor="filtro-host">Host</label>
              <input id="filtro-host" className="form-control" type="text" name="nominativoHost" value={filtri.nominativoHost} onChange={aggiornaFiltro} />
            </div>
            <div className="col-md-4 col-lg-3">
              <label className="form-label" htmlFor="filtro-guest">Guest</label>
              <input id="filtro-guest" className="form-control" type="text" name="nominativoGuest" value={filtri.nominativoGuest} onChange={aggiornaFiltro} />
            </div>
          </div>
          <div className="d-flex flex-wrap gap-2 mt-3">
            <button type="submit" className="btn btn-primary" disabled={caricamento}>Applica filtri</button>
            <button type="button" className="btn btn-outline-secondary" onClick={reimpostaFiltri} disabled={caricamento}>Reimposta filtri</button>
          </div>
        </div>
      </form>

      <AreaMessaggi tipo="errore" testo={errore} />
      {nessunRisultato && (
        <AreaMessaggi
          tipo="info"
          testo="Nessuna convivenza trovata per i criteri selezionati. Modifica i filtri e riprova."
        />
      )}
      {caricamento ? (
        <Caricamento testo="Caricamento delle convivenze…" />
      ) : convivenze !== null && (
        <section aria-label="Elenco convivenze">
          <div className="table-responsive">
            <table className="table table-striped align-middle">
              <thead>
                <tr>
                  <th scope="col">Codice</th>
                  <th scope="col">Host</th>
                  <th scope="col">Guest</th>
                  <th scope="col">Periodo</th>
                  <th scope="col">Stato</th>
                  <th scope="col">Operazioni</th>
                </tr>
              </thead>
              <tbody>
                {convivenze.map((convivenza) => (
                  <tr key={convivenza.codice}>
                    <td>{convivenza.codice}</td>
                    <td>{nominativo(convivenza.nomeHost, convivenza.cognomeHost)}</td>
                    <td>{nominativo(convivenza.nomeGuest, convivenza.cognomeGuest)}</td>
                    <td>
                      Dal {dataItaliana(convivenza.dataInizio)} al {dataItaliana(convivenza.dataFinePrevista)}
                    </td>
                    <td>{etichettaStato(convivenza.stato)}</td>
                    <td>
                      <Link
                        className="btn btn-dark btn-sm"
                        to={`${NAVIGAZIONE.OPERATOR.home}/convivenze/${encodeURIComponent(convivenza.codice)}`}
                      >
                        Visualizza dettaglio
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}
    </>
  );
}
