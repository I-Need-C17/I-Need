import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import DettaglioHostView from '../pages/DettaglioHostView.jsx';
import ElencoRichiesteAbitativeView from '../pages/ElencoRichiesteAbitativeView.jsx';
import GraduatoriaHostView from '../pages/GraduatoriaHostView.jsx';
import {
  cercaHostIdonei,
  inviaProposta,
  recuperaDettaglioHost,
  recuperaRichiesteAttive,
} from '../services/matchingService.js';

vi.mock('../services/matchingService.js', () => ({
  cercaHostIdonei: vi.fn(),
  inviaProposta: vi.fn(),
  recuperaDettaglioHost: vi.fn(),
  recuperaRichiesteAttive: vi.fn(),
}));

const RICHIESTA = {
  codice: 'RA-2027-0001',
  idGuest: 'U-GUEST-01',
  nomeGuest: 'Marco',
  cognomeGuest: 'Rossi',
  idArea: 'AREA-MI-NAV',
  citta: 'Milano',
  zona: 'Navigli',
  dataInizioPermanenza: '2027-02-01',
  dataFinePermanenza: '2027-06-30',
  stato: 'ATTIVA',
};

const HOSTS = [
  {
    idHost: 'U-HOST-01',
    nome: 'Emanuele',
    cognome: 'Russo',
    codiceAlloggio: 'AL-2027-0001',
    citta: 'Milano',
    zona: 'Navigli',
    tipologia: 'Stanza singola',
    punteggio: 0.87,
  },
  {
    idHost: 'U-HOST-05',
    nome: 'Paolo',
    cognome: 'Ferri',
    codiceAlloggio: 'AL-2027-0005',
    citta: 'Milano',
    zona: 'Navigli',
    tipologia: 'Monolocale',
    punteggio: 0.72,
  },
];

const GRADUATORIA = { richiesta: RICHIESTA, hostIdonei: HOSTS };
const DETTAGLIO = {
  idHost: 'U-HOST-05',
  nome: 'Paolo',
  cognome: 'Ferri',
  email: 'paolo.ferri@example.test',
  dataNascita: '1990-05-14',
  alloggio: {
    codice: 'AL-2027-0005',
    indirizzo: 'Via dei Navigli 5',
    tipologia: 'Monolocale',
    citta: 'Milano',
    zona: 'Navigli',
    dataInizioDisponibilita: '2027-02-01',
    dataFineDisponibilita: '2027-06-30',
  },
  preferenze: [
    { idDomanda: 'D-01', testoDomanda: 'Abitudine al fumo', valore: 'Non fumatore' },
    { idDomanda: 'D-02', testoDomanda: 'Orari di quiete', valore: 'Dopo le 22:00' },
    { idDomanda: 'D-03', testoDomanda: 'Spazi comuni', valore: 'Disponibile' },
  ],
};

function apri(percorso, initialEntries = [percorso]) {
  return render(
    <MemoryRouter initialEntries={initialEntries}>
      <Routes>
        <Route path="/operator/richieste" element={<ElencoRichiesteAbitativeView />} />
        <Route path="/operator/richieste/:codice" element={<GraduatoriaHostView />} />
        <Route path="/operator/richieste/:codice/host/:idHost" element={<DettaglioHostView />} />
      </Routes>
    </MemoryRouter>
  );
}

function erroreHttp(messaggio) {
  return { response: { data: { messaggio } } };
}

describe('Avvio proposta di abbinamento (UC_GM_1, TC_GM_1.1–TC_GM_1.11)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    recuperaRichiesteAttive.mockResolvedValue([RICHIESTA]);
    cercaHostIdonei.mockResolvedValue(GRADUATORIA);
    recuperaDettaglioHost.mockResolvedValue(DETTAGLIO);
    inviaProposta.mockResolvedValue({ codice: 'PA-2027-0006' });
  });

  afterEach(cleanup);

  it('flusso principale (passi 1–3): elenca le richieste attive e apre la ricerca della richiesta scelta', async () => {
    apri('/operator/richieste');

    expect(await screen.findByRole('heading', { name: 'Richieste abitative attive' }))
      .toBeInTheDocument();
    expect(screen.getByText('RA-2027-0001')).toBeInTheDocument();
    expect(screen.getByText('Marco Rossi')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('link', { name: 'Cerca Host idonei' }));

    expect(await screen.findByRole('heading', { name: 'Graduatoria Host idonei' }))
      .toBeInTheDocument();
    expect(cercaHostIdonei).toHaveBeenCalledWith('RA-2027-0001');
  });

  it.each(['TC_GM_1.2 HI1', 'TC_GM_1.3 HI2'])(
    '%s mostra graduatoria vuota e inibisce l’invio',
    async () => {
      cercaHostIdonei.mockResolvedValue({ richiesta: RICHIESTA, hostIdonei: [] });
      apri('/operator/richieste/RA-2027-0001');

      expect(await screen.findByText('Non sono stati trovati Host idonei per questa richiesta.'))
        .toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Invia proposta di abbinamento' }))
        .not.toBeInTheDocument();
      expect(inviaProposta).not.toHaveBeenCalled();
    }
  );

  it('TC_GM_1.9: invia la proposta quando è presente un solo Host idoneo', async () => {
    cercaHostIdonei.mockResolvedValue({ richiesta: RICHIESTA, hostIdonei: [HOSTS[0]] });
    apri('/operator/richieste/RA-2027-0001');

    const rigaHost = (await screen.findAllByRole('row'))[1];
    expect(within(rigaHost).getByText('Emanuele Russo')).toBeInTheDocument();
    fireEvent.click(within(rigaHost).getByRole('button', {
      name: 'Invia proposta di abbinamento',
    }));

    expect(await screen.findByText(/Proposta PA-2027-0006 inviata con successo/))
      .toBeInTheDocument();
    expect(inviaProposta).toHaveBeenCalledWith('RA-2027-0001', 'U-HOST-01');
  });

  it('TC_GM_1.10: consulta il dettaglio del primo Host con i fattori di compatibilità e gli invia la proposta', async () => {
    const dettaglioPrimoHost = {
      ...DETTAGLIO,
      idHost: 'U-HOST-01',
      nome: 'Emanuele',
      cognome: 'Russo',
      email: 'emanuele.russo@example.test',
      alloggio: { ...DETTAGLIO.alloggio, codice: 'AL-2027-0001', tipologia: 'Stanza singola' },
    };
    recuperaDettaglioHost.mockResolvedValue(dettaglioPrimoHost);
    apri('/operator/richieste/RA-2027-0001');

    const righe = await screen.findAllByRole('row');
    expect(within(righe[1]).getByText('Emanuele Russo')).toBeInTheDocument();
    expect(within(righe[1]).getByText('0.87')).toBeInTheDocument();
    expect(within(righe[2]).getByText('Paolo Ferri')).toBeInTheDocument();
    expect(within(righe[2]).getByText('0.72')).toBeInTheDocument();

    fireEvent.click(within(righe[1]).getByRole('link', { name: 'Visualizza dettaglio' }));
    expect(await screen.findByText('Emanuele Russo')).toBeInTheDocument();
    expect(screen.getByText('Alloggio AL-2027-0001')).toBeInTheDocument();
    expect(screen.getByText('Milano, Navigli')).toBeInTheDocument();
    const compatibilita = screen.getByRole('region', { name: 'Compatibilità con la richiesta' });
    expect(within(compatibilita).getByText('0.87')).toBeInTheDocument();
    expect(within(compatibilita).getByText('Posizione in graduatoria: 1 di 2')).toBeInTheDocument();
    expect(screen.getByText('Non fumatore')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Invia proposta di abbinamento' }));
    expect(await screen.findByText(/Proposta PA-2027-0006 inviata con successo/))
      .toBeInTheDocument();
    expect(inviaProposta).toHaveBeenCalledTimes(1);
    expect(inviaProposta).toHaveBeenCalledWith('RA-2027-0001', 'U-HOST-01');
  });

  // Test aggiuntivo, fuori CP: dettaglio aperto senza passare dalla graduatoria (per esempio dopo un ricaricamento).
  it('dettaglio Host senza graduatoria: indica dove consultare il punteggio di compatibilità', async () => {
    apri('/operator/richieste/RA-2027-0001/host/U-HOST-05');

    const compatibilita = await screen.findByRole('region', { name: 'Compatibilità con la richiesta' });
    expect(within(compatibilita)
      .getByText('Il punteggio di compatibilità è disponibile nella graduatoria degli Host idonei.'))
      .toBeInTheDocument();
  });

  it('TC_GM_1.11: consulta il dettaglio del primo Host, torna alla graduatoria e invia la proposta al secondo Host dal suo dettaglio', async () => {
    const dettaglioPrimoHost = {
      ...DETTAGLIO,
      idHost: 'U-HOST-01',
      nome: 'Emanuele',
      cognome: 'Russo',
      email: 'emanuele.russo@example.test',
      alloggio: { ...DETTAGLIO.alloggio, codice: 'AL-2027-0001', tipologia: 'Stanza singola' },
    };
    recuperaDettaglioHost.mockImplementation((codice, idHost) => Promise.resolve(
      idHost === 'U-HOST-01' ? dettaglioPrimoHost : DETTAGLIO
    ));
    apri('/operator/richieste/RA-2027-0001');

    const righe = await screen.findAllByRole('row');
    expect(within(righe[1]).getByText('Emanuele Russo')).toBeInTheDocument();
    expect(within(righe[1]).getByText('0.87')).toBeInTheDocument();
    expect(within(righe[2]).getByText('Paolo Ferri')).toBeInTheDocument();
    expect(within(righe[2]).getByText('0.72')).toBeInTheDocument();

    fireEvent.click(within(righe[1]).getByRole('link', { name: 'Visualizza dettaglio' }));
    expect(await screen.findByRole('heading', { name: 'Dettaglio Host' })).toBeInTheDocument();
    expect(await screen.findByText('Emanuele Russo')).toBeInTheDocument();
    expect(screen.getByText('Alloggio AL-2027-0001')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Torna alla graduatoria' }));
    const righeRipristinate = await screen.findAllByRole('row');
    expect(within(righeRipristinate[1]).getByText('Emanuele Russo')).toBeInTheDocument();
    expect(within(righeRipristinate[1]).getByText('0.87')).toBeInTheDocument();
    expect(within(righeRipristinate[2]).getByText('Paolo Ferri')).toBeInTheDocument();
    expect(within(righeRipristinate[2]).getByText('0.72')).toBeInTheDocument();

    fireEvent.click(within(righeRipristinate[2]).getByRole('link', { name: 'Visualizza dettaglio' }));
    expect(await screen.findByText('Paolo Ferri')).toBeInTheDocument();
    expect(screen.getByText('Alloggio AL-2027-0005')).toBeInTheDocument();
    expect(screen.getByText('Abitudine al fumo')).toBeInTheDocument();
    expect(screen.getByText('Orari di quiete')).toBeInTheDocument();
    expect(screen.getByText('Spazi comuni')).toBeInTheDocument();
    expect(screen.queryByText(/D-04|D-05/)).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Invia proposta di abbinamento' }));
    expect(await screen.findByText(/Proposta PA-2027-0006 inviata con successo/))
      .toBeInTheDocument();
    expect(recuperaDettaglioHost).toHaveBeenCalledWith('RA-2027-0001', 'U-HOST-01');
    expect(recuperaDettaglioHost).toHaveBeenCalledWith('RA-2027-0001', 'U-HOST-05');
    expect(inviaProposta).toHaveBeenCalledTimes(1);
    expect(inviaProposta).toHaveBeenCalledWith('RA-2027-0001', 'U-HOST-05');
  });

  it('TC_GM_1.8: consulta il dettaglio Host e torna alle richieste senza inviare una proposta', async () => {
    apri('/operator/richieste/RA-2027-0001');
    await screen.findByRole('heading', { name: 'Graduatoria Host idonei' });

    const rigaHost = (await screen.findAllByRole('row'))[1];
    fireEvent.click(within(rigaHost).getByRole('link', { name: 'Visualizza dettaglio' }));
    expect(await screen.findByRole('heading', { name: 'Dettaglio Host' }))
      .toBeInTheDocument();

    fireEvent.click(screen.getByRole('link', { name: 'Torna alle richieste' }));

    expect(await screen.findByRole('heading', { name: 'Richieste abitative attive' }))
      .toBeInTheDocument();
    expect(inviaProposta).not.toHaveBeenCalled();
  });

  // Test aggiuntivo: variante del frame AF2 (flusso 7.b) avviata dal dettaglio Host, non associata a una scheda.
  it('flusso 7.b dal dettaglio Host: torna alle richieste senza inviare una proposta', async () => {
    apri('/operator/richieste/RA-2027-0001/host/U-HOST-05', [{
      pathname: '/operator/richieste/RA-2027-0001/host/U-HOST-05',
      state: { graduatoria: GRADUATORIA },
    }]);
    await screen.findByRole('heading', { name: 'Dettaglio Host' });

    fireEvent.click(screen.getByRole('link', { name: 'Torna alle richieste' }));

    expect(await screen.findByRole('heading', { name: 'Richieste abitative attive' }))
      .toBeInTheDocument();
    expect(inviaProposta).not.toHaveBeenCalled();
  });

  it('TC_GM_1.6 MA2: mostra l’errore di matching e non rende una graduatoria vuota ingannevole', async () => {
    cercaHostIdonei.mockRejectedValue(erroreHttp('Servizio AI non disponibile; riprovare.'));
    apri('/operator/richieste/RA-2027-0001');

    expect(await screen.findByRole('alert')).toHaveTextContent('Servizio AI non disponibile; riprovare.');
    expect(screen.queryByText('Non sono stati trovati Host idonei per questa richiesta.'))
      .not.toBeInTheDocument();
  });

  it.each([
    { frame: 'TC_GM_1.4 IP2', messaggio: 'Host non disponibile' },
    { frame: 'TC_GM_1.5 IP3', messaggio: 'Guest non disponibile' },
    { frame: 'TC_GM_1.7 ST2', messaggio: 'Errore tecnico, riprovare' },
  ])('$frame comunica il rifiuto della proposta senza confermarne l’invio', async ({ messaggio }) => {
    inviaProposta.mockRejectedValue(erroreHttp(messaggio));
    apri('/operator/richieste/RA-2027-0001');
    const riga = (await screen.findAllByRole('row'))[1];
    fireEvent.click(within(riga).getByRole('button', { name: 'Invia proposta di abbinamento' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(messaggio);
    expect(screen.queryByText(/inviata con successo/)).not.toBeInTheDocument();
  });
});
