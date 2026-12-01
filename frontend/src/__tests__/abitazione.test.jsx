import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import AbitazioneView from '../pages/AbitazioneView.jsx';
import AlloggioForm from '../pages/AlloggioForm.jsx';
import { recuperaAlloggio, recuperaAree, registraAlloggio } from '../services/abitazioneService.js';

vi.mock('../services/abitazioneService.js', () => ({
  recuperaAree: vi.fn(),
  recuperaAlloggio: vi.fn(),
  registraAlloggio: vi.fn(),
}));

const AREA = { idArea: 'AREA-MI-NAV', citta: 'Milano', zona: 'Navigli' };
const ALLOGGIO = {
  codice: 'AL-2027-0001',
  citta: AREA.citta,
  zona: AREA.zona,
  indirizzo: 'Via Ripa di Porta Ticinese 25',
  tipologia: 'Stanza singola in appartamento condiviso',
  dataInizioDisponibilita: '2027-02-01',
  dataFineDisponibilita: '2027-06-30',
};

function apriModulo() {
  return render(
    <MemoryRouter initialEntries={['/host/abitazione/nuova']}>
      <Routes>
        <Route path="/host/abitazione/nuova" element={<AlloggioForm />} />
        <Route path="/host/abitazione" element={<h1>La mia abitazione</h1>} />
      </Routes>
    </MemoryRouter>
  );
}

async function compilaModulo({ indirizzo = ALLOGGIO.indirizzo, inizio = ALLOGGIO.dataInizioDisponibilita,
  fine = ALLOGGIO.dataFineDisponibilita } = {}) {
  await screen.findByRole('option', { name: `${AREA.citta} - ${AREA.zona}` });
  fireEvent.change(screen.getByLabelText(/citt/i), { target: { value: AREA.idArea } });
  fireEvent.change(screen.getByLabelText(/indirizzo/i), { target: { value: indirizzo } });
  fireEvent.change(screen.getByLabelText(/tipologia di alloggio/i), {
    target: { value: ALLOGGIO.tipologia },
  });
  fireEvent.change(screen.getByLabelText(/data di inizio disponibilit/i), { target: { value: inizio } });
  fireEvent.change(screen.getByLabelText(/data di fine disponibilit/i), { target: { value: fine } });
}

describe('Registrazione alloggio (UC_GA_1, TC_GA_1.1–TC_GA_1.7)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    recuperaAree.mockResolvedValue({ data: [AREA] });
    recuperaAlloggio.mockResolvedValue({ status: 204, data: null });
  });

  afterEach(cleanup);

  it('TC_GA_1.1: mostra l’alloggio esistente senza offrire una seconda registrazione', async () => {
    recuperaAlloggio.mockResolvedValue({ status: 200, data: ALLOGGIO });
    render(<MemoryRouter><AbitazioneView /></MemoryRouter>);

    expect(await screen.findByText(ALLOGGIO.codice)).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /inserisci abitazione/i })).not.toBeInTheDocument();
  });

  it('TC_GA_1.2: segnala l’indirizzo mancante senza inviare la registrazione', async () => {
    apriModulo();
    await compilaModulo({ indirizzo: '' });
    fireEvent.click(screen.getByRole('button', { name: 'Conferma inserimento' }));

    const riferimentiIndirizzo = await screen.findAllByText(/indirizzo/i);
    expect(riferimentiIndirizzo.length).toBeGreaterThan(1);
    expect(registraAlloggio).not.toHaveBeenCalled();
  });

  it.each([
    ['TC_GA_1.3', '2027-06-30', '2027-02-01'],
    ['TC_GA_1.4', '2027-02-01', '2027-02-01'],
  ])('%s: rifiuta un periodo non valido senza inviare la registrazione', async (_tc, inizio, fine) => {
    apriModulo();
    await compilaModulo({ inizio, fine });
    fireEvent.click(screen.getByRole('button', { name: 'Conferma inserimento' }));

    expect(await screen.findByText(/data di fine deve essere successiva/i)).toBeInTheDocument();
    expect(registraAlloggio).not.toHaveBeenCalled();
  });

  it('TC_GA_1.5: comunica il fallimento tecnico e permette di riprovare', async () => {
    registraAlloggio.mockRejectedValue(new Error('Impossibile completare la registrazione. Riprova.'));
    apriModulo();
    await compilaModulo();
    fireEvent.click(screen.getByRole('button', { name: 'Conferma inserimento' }));

    expect(await screen.findByText(/impossibile completare la registrazione|riprova/i)).toBeInTheDocument();
    expect(registraAlloggio).toHaveBeenCalledTimes(1);
  });

  it('TC_GA_1.6: annulla e torna alla gestione dell’abitazione senza registrare', async () => {
    apriModulo();
    await compilaModulo();
    fireEvent.click(screen.getByRole('button', { name: 'Annulla' }));

    expect(await screen.findByRole('heading', { name: 'La mia abitazione' })).toBeInTheDocument();
    expect(registraAlloggio).not.toHaveBeenCalled();
  });

  it('TC_GA_1.7: conferma la registrazione valida con il codice restituito', async () => {
    registraAlloggio.mockResolvedValue({ status: 201, data: ALLOGGIO });
    apriModulo();
    await compilaModulo();
    fireEvent.click(screen.getByRole('button', { name: 'Conferma inserimento' }));

    expect(await screen.findByText(new RegExp(ALLOGGIO.codice))).toBeInTheDocument();
    expect(registraAlloggio).toHaveBeenCalledWith({
      idArea: AREA.idArea,
      indirizzo: ALLOGGIO.indirizzo,
      tipologia: ALLOGGIO.tipologia,
      dataInizioDisponibilita: ALLOGGIO.dataInizioDisponibilita,
      dataFineDisponibilita: ALLOGGIO.dataFineDisponibilita,
    });
  });
});
