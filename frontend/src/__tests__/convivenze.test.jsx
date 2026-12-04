import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ConvivenzeView from '../pages/ConvivenzeView.jsx';
import DettaglioConvivenzaView from '../pages/DettaglioConvivenzaView.jsx';
import {
  recuperaConvivenze,
  recuperaDettaglioConvivenza,
} from '../services/convivenzeService.js';

vi.mock('../services/convivenzeService.js', () => ({
  recuperaConvivenze: vi.fn(),
  recuperaDettaglioConvivenza: vi.fn(),
}));

const CONVIVENZA = {
  codice: 'CV-2027-0001',
  idHost: 'U-HOST-03',
  nomeHost: 'Marta',
  cognomeHost: 'Verdi',
  idGuest: 'U-GUEST-04',
  nomeGuest: 'Andrea',
  cognomeGuest: 'Neri',
  dataInizio: '2027-02-01',
  dataFinePrevista: '2027-07-31',
  stato: 'ATTIVA',
};

const DETTAGLIO = {
  convivenza: CONVIVENZA,
  alloggio: {
    codice: 'AL-2027-0003',
    indirizzo: 'Via Vigevano 8',
    tipologia: 'Stanza singola',
    citta: 'Milano',
    zona: 'Navigli',
  },
};

describe('Consultazione stato convivenze (UC_GC_1, TC_GC_1.1–TC_GC_1.8)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  afterEach(cleanup);

  it('TC_GC_1.5: con una ricerca senza risultati mantiene i filtri, mostra il messaggio e consente di reimpostarli', async () => {
    recuperaConvivenze
      .mockResolvedValueOnce([CONVIVENZA])
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([CONVIVENZA]);
    render(
      <MemoryRouter initialEntries={['/operator/convivenze']}>
        <ConvivenzeView />
      </MemoryRouter>
    );

    expect(await screen.findByText(CONVIVENZA.codice)).toBeInTheDocument();
    expect(screen.getByText('Marta Verdi')).toBeInTheDocument();
    expect(screen.getByText('Andrea Neri')).toBeInTheDocument();
    expect(within(screen.getByRole('table')).getByText('Attiva')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/^host$/i), { target: { value: 'Marta Verdi' } });
    fireEvent.click(screen.getByRole('button', { name: /applica filtri/i }));

    expect(await screen.findByText(
      'Nessuna convivenza trovata per i criteri selezionati. Modifica i filtri e riprova.'
    )).toBeInTheDocument();
    expect(screen.getByLabelText(/^host$/i)).toHaveValue('Marta Verdi');
    expect(recuperaConvivenze).toHaveBeenLastCalledWith(
      expect.objectContaining({ nominativoHost: 'Marta Verdi' })
    );

    fireEvent.click(screen.getByRole('button', { name: /reimposta filtri/i }));

    expect(await screen.findByText(CONVIVENZA.codice)).toBeInTheDocument();
    expect(screen.getByLabelText(/^host$/i)).toHaveValue('');
    expect(recuperaConvivenze).toHaveBeenLastCalledWith({
      stato: '',
      inizioDa: '',
      inizioA: '',
      fineDa: '',
      fineA: '',
      nominativoHost: '',
      nominativoGuest: '',
    });
  });

  it('TC_GC_1.1: mostra i criteri non validi senza sostituire i risultati precedenti', async () => {
    const messaggio = 'Periodo di inizio non valido: la data «al» non può precedere la data «dal».';
    recuperaConvivenze
      .mockResolvedValueOnce([CONVIVENZA])
      .mockRejectedValueOnce({ response: { status: 400, data: { messaggio } } });
    render(
      <MemoryRouter initialEntries={['/operator/convivenze']}>
        <ConvivenzeView />
      </MemoryRouter>
    );

    expect(await screen.findByText(CONVIVENZA.codice)).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText(/^host$/i), { target: { value: 'Marta Verdi' } });
    fireEvent.click(screen.getByRole('button', { name: /applica filtri/i }));

    expect(await screen.findByText(messaggio)).toBeInTheDocument();
    expect(screen.getByText(CONVIVENZA.codice)).toBeInTheDocument();
    expect(screen.getByLabelText(/^host$/i)).toHaveValue('Marta Verdi');
    expect(recuperaConvivenze).toHaveBeenCalledTimes(2);
  });

  it('TC_GC_1.2: mostra l’errore tecnico senza presentare una lista vuota come esito valido', async () => {
    const messaggio = "Si è verificato un errore tecnico: impossibile completare l'operazione. Riprova più tardi.";
    recuperaConvivenze.mockRejectedValue({
      response: { data: { messaggio } },
    });
    render(
      <MemoryRouter initialEntries={['/operator/convivenze']}>
        <ConvivenzeView />
      </MemoryRouter>
    );

    expect(await screen.findByText(messaggio)).toBeInTheDocument();
    expect(screen.queryByText(
      'Nessuna convivenza trovata per i criteri selezionati. Modifica i filtri e riprova.'
    )).not.toBeInTheDocument();
    expect(recuperaConvivenze).toHaveBeenCalledTimes(1);
  });

  it('TC_GC_1.6: mostra il dettaglio dell’abitazione, del periodo e dello stato', async () => {
    recuperaDettaglioConvivenza.mockResolvedValue(DETTAGLIO);
    render(
      <MemoryRouter initialEntries={['/operator/convivenze/CV-2027-0001']}>
        <Routes>
          <Route
            path="/operator/convivenze/:codice"
            element={<DettaglioConvivenzaView />}
          />
        </Routes>
      </MemoryRouter>
    );

    expect(await screen.findByText('CV-2027-0001')).toBeInTheDocument();
    expect(screen.getByText('Marta Verdi')).toBeInTheDocument();
    expect(screen.getByText('Andrea Neri')).toBeInTheDocument();
    expect(screen.getByText('Via Vigevano 8')).toBeInTheDocument();
    expect(screen.getByText(/Milano\s*–\s*Navigli/)).toBeInTheDocument();
    expect(screen.getByText('Stanza singola')).toBeInTheDocument();
    expect(screen.getByText('Data di inizio').nextElementSibling).toHaveTextContent('01/02/2027');
    expect(screen.getByText('Data di fine prevista').nextElementSibling).toHaveTextContent('31/07/2027');
    expect(screen.getByText('Attiva')).toBeInTheDocument();
    expect(recuperaDettaglioConvivenza).toHaveBeenCalledWith('CV-2027-0001');
  });
});
