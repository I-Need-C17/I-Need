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
const AREE = [
  AREA,
  { idArea: 'AREA-MI-CS', citta: 'Milano', zona: 'Città Studi' },
  { idArea: 'AREA-TO-CEN', citta: 'Torino', zona: 'Centro' },
];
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
        <Route path="/host/abitazione" element={<AbitazioneView />} />
      </Routes>
    </MemoryRouter>
  );
}

async function compilaModulo({ indirizzo = ALLOGGIO.indirizzo, inizio = ALLOGGIO.dataInizioDisponibilita,
  fine = ALLOGGIO.dataFineDisponibilita } = {}) {
  await screen.findByRole('option', { name: AREA.citta, exact: true });
  fireEvent.change(screen.getByLabelText(/citt/i), { target: { value: AREA.citta } });
  fireEvent.change(screen.getByLabelText(/zona o quartiere/i), { target: { value: AREA.idArea } });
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
    recuperaAree.mockResolvedValue({ data: AREE });
    recuperaAlloggio.mockResolvedValue({ status: 204, data: null });
  });

  afterEach(cleanup);

  it('TC_GA_1.1: mostra l’alloggio esistente senza offrire una seconda registrazione', async () => {
    recuperaAlloggio.mockResolvedValue({ status: 200, data: ALLOGGIO });
    render(<MemoryRouter><AbitazioneView /></MemoryRouter>);

    expect(await screen.findByText(ALLOGGIO.codice)).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /inserisci abitazione/i })).not.toBeInTheDocument();
  });

  it('non mostra dati alternativi quando il backend restituisce 204', async () => {
    render(
      <MemoryRouter
        initialEntries={[{
          pathname: '/host/abitazione',
          state: { alloggio: ALLOGGIO },
        }]}
      >
        <AbitazioneView />
      </MemoryRouter>
    );

    expect(await screen.findByText('Non hai ancora inserito un’abitazione')).toBeInTheDocument();
    expect(screen.queryByText(ALLOGGIO.codice)).not.toBeInTheDocument();
    expect(screen.queryByText(ALLOGGIO.indirizzo)).not.toBeInTheDocument();
  });

  it('TC_GA_1.2: segnala l’indirizzo mancante senza inviare la registrazione', async () => {
    apriModulo();
    await compilaModulo({ indirizzo: '' });
    fireEvent.click(screen.getByRole('button', { name: 'Conferma inserimento' }));

    const riferimentiIndirizzo = await screen.findAllByText(/indirizzo/i);
    expect(riferimentiIndirizzo.length).toBeGreaterThan(1);
    expect(screen.getByLabelText(/indirizzo/i)).toHaveClass('is-invalid');
    expect(screen.getByLabelText(/citt/i)).toHaveValue(AREA.citta);
    expect(screen.getByLabelText(/zona o quartiere/i)).toHaveValue(AREA.idArea);
    expect(screen.getByLabelText(/tipologia di alloggio/i)).toHaveValue(ALLOGGIO.tipologia);
    expect(screen.getByLabelText(/data di inizio disponibilit/i)).toHaveValue(ALLOGGIO.dataInizioDisponibilita);
    expect(screen.getByLabelText(/data di fine disponibilit/i)).toHaveValue(ALLOGGIO.dataFineDisponibilita);
    expect(registraAlloggio).not.toHaveBeenCalled();
  });

  it('TC_GA_1.3: corregge le date, rimuove l’errore e invia di nuovo', async () => {
    recuperaAlloggio.mockResolvedValue({ status: 200, data: ALLOGGIO });
    registraAlloggio.mockResolvedValue({ status: 201, data: ALLOGGIO });
    apriModulo();
    await compilaModulo({ inizio: '2027-06-30', fine: '2027-02-01' });
    fireEvent.click(screen.getByRole('button', { name: 'Conferma inserimento' }));

    expect(await screen.findByText(/data di fine deve essere successiva/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/data di inizio disponibilit/i)).toHaveClass('is-invalid');
    expect(screen.getByLabelText(/data di fine disponibilit/i)).toHaveClass('is-invalid');
    expect(registraAlloggio).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText(/data di inizio disponibilit/i), {
      target: { value: '2027-02-01' },
    });
    fireEvent.change(screen.getByLabelText(/data di fine disponibilit/i), {
      target: { value: '2027-06-30' },
    });

    expect(screen.queryByText(/data di fine deve essere successiva/i)).not.toBeInTheDocument();
    expect(screen.getByLabelText(/data di inizio disponibilit/i)).not.toHaveClass('is-invalid');
    expect(screen.getByLabelText(/data di fine disponibilit/i)).not.toHaveClass('is-invalid');

    fireEvent.click(screen.getByRole('button', { name: 'Conferma inserimento' }));
    expect(await screen.findByRole('heading', { name: ALLOGGIO.codice })).toBeInTheDocument();
    expect(recuperaAlloggio).toHaveBeenCalledTimes(1);
    expect(registraAlloggio).toHaveBeenCalledWith({
      idArea: AREA.idArea,
      indirizzo: ALLOGGIO.indirizzo,
      tipologia: ALLOGGIO.tipologia,
      dataInizioDisponibilita: ALLOGGIO.dataInizioDisponibilita,
      dataFineDisponibilita: ALLOGGIO.dataFineDisponibilita,
    });
  });

  it('TC_GA_1.4: rifiuta date uguali senza inviare la registrazione', async () => {
    apriModulo();
    await compilaModulo({ inizio: '2027-02-01', fine: '2027-02-01' });
    fireEvent.click(screen.getByRole('button', { name: 'Conferma inserimento' }));

    expect(await screen.findByText(/data di fine deve essere successiva/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/data di inizio disponibilit/i)).toHaveClass('is-invalid');
    expect(screen.getByLabelText(/data di fine disponibilit/i)).toHaveClass('is-invalid');
    expect(screen.getByLabelText(/citt/i)).toHaveValue(AREA.citta);
    expect(screen.getByLabelText(/zona o quartiere/i)).toHaveValue(AREA.idArea);
    expect(screen.getByLabelText(/indirizzo/i)).toHaveValue(ALLOGGIO.indirizzo);
    expect(screen.getByLabelText(/tipologia di alloggio/i)).toHaveValue(ALLOGGIO.tipologia);
    expect(screen.getByLabelText(/data di inizio disponibilit/i)).toHaveValue('2027-02-01');
    expect(screen.getByLabelText(/data di fine disponibilit/i)).toHaveValue('2027-02-01');
    expect(registraAlloggio).not.toHaveBeenCalled();
  });

  it('presenta menu distinti per città e zona, filtrando le zone per città', async () => {
    apriModulo();

    const menuCitta = await screen.findByLabelText(/citt/i);
    const menuZona = screen.getByLabelText(/zona o quartiere/i);
    expect(menuCitta).toBeInTheDocument();
    expect(menuZona).toBeInTheDocument();

    fireEvent.change(menuCitta, { target: { value: 'Milano' } });
    expect(screen.getByRole('option', { name: 'Navigli' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Città Studi' })).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: 'Centro' })).not.toBeInTheDocument();

    fireEvent.change(menuCitta, { target: { value: 'Torino' } });
    expect(screen.getByRole('option', { name: 'Centro' })).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: 'Navigli' })).not.toBeInTheDocument();
    expect(screen.queryByRole('option', { name: 'Città Studi' })).not.toBeInTheDocument();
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
    expect(await screen.findByText('Non hai ancora inserito un’abitazione')).toBeInTheDocument();
    expect(registraAlloggio).not.toHaveBeenCalled();
  });

  it('TC_GA_1.7: registra, conferma e reindirizza a La mia abitazione', async () => {
    registraAlloggio.mockResolvedValue({ status: 201, data: ALLOGGIO });
    recuperaAlloggio.mockResolvedValue({ status: 200, data: ALLOGGIO });
    apriModulo();
    await compilaModulo();
    fireEvent.click(screen.getByRole('button', { name: 'Conferma inserimento' }));

    expect(await screen.findByRole('heading', { name: 'La mia abitazione' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: ALLOGGIO.codice })).toBeInTheDocument();
    expect(screen.getByText(/Abitazione inserita con successo/)).toBeInTheDocument();
    expect(recuperaAlloggio).toHaveBeenCalledTimes(1);
    expect(registraAlloggio).toHaveBeenCalledWith({
      idArea: AREA.idArea,
      indirizzo: ALLOGGIO.indirizzo,
      tipologia: ALLOGGIO.tipologia,
      dataInizioDisponibilita: ALLOGGIO.dataInizioDisponibilita,
      dataFineDisponibilita: ALLOGGIO.dataFineDisponibilita,
    });
  });
});
