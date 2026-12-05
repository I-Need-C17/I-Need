import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from '../App.jsx';
import AutenticazioneProvider from '../components/AutenticazioneProvider.jsx';
import { login, logout, utenteAutenticato } from '../services/autenticazioneService.js';
import {
  elencaAree,
  presentaRichiesta,
  recuperaRichieste,
  verificaPresentabilita,
} from '../services/richiesteAbitativeService.js';
import { recuperaRichiesteAttive } from '../services/matchingService.js';
import { leggiToken, salvaSessione } from '../services/sessione.js';

vi.mock('../services/autenticazioneService.js', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  utenteAutenticato: vi.fn(),
}));

vi.mock('../services/richiesteAbitativeService.js', () => ({
  elencaAree: vi.fn(),
  presentaRichiesta: vi.fn(),
  recuperaRichieste: vi.fn(),
  verificaPresentabilita: vi.fn(),
}));

vi.mock('../services/matchingService.js', () => ({
  recuperaRichiesteAttive: vi.fn(),
  cercaHostIdonei: vi.fn(),
  recuperaDettaglioHost: vi.fn(),
  inviaProposta: vi.fn(),
}));

const ACCOUNT = {
  GUEST: { idUtente: 'U-GUEST-01', nome: 'Marco', cognome: 'Rossi', email: 'marco.rossi@test.ineed.example', ruolo: 'GUEST' },
  HOST: { idUtente: 'U-HOST-01', nome: 'Emanuele', cognome: 'Russo', email: 'emanuele.russo@test.ineed.example', ruolo: 'HOST' },
  OPERATOR: { idUtente: 'U-OP-01', nome: 'Luigi', cognome: '', email: 'luigi@test.ineed.example', ruolo: 'OPERATOR' },
};

function apri(percorso) {
  return render(
    <MemoryRouter initialEntries={[percorso]}>
      <AutenticazioneProvider>
        <App />
      </AutenticazioneProvider>
    </MemoryRouter>
  );
}

function conAccesso(ruolo) {
  salvaSessione(`token-${ruolo}`, ACCOUNT[ruolo]);
  utenteAutenticato.mockResolvedValue(ACCOUNT[ruolo]);
}

function preparaServiziRichieste() {
  elencaAree.mockResolvedValue([{ id: 'AREA-MI-NAV', citta: 'Milano', zona: 'Navigli' }]);
  presentaRichiesta.mockResolvedValue({
    codice: 'RA-2027-0099',
    area: { id: 'AREA-MI-NAV', citta: 'Milano', zona: 'Navigli' },
    dataInizio: '2027-02-01',
    dataFine: '2027-06-30',
    stato: 'ATTIVA',
  });
  recuperaRichieste.mockResolvedValue([]);
  verificaPresentabilita.mockResolvedValue({ consentita: true, motivo: null });
  recuperaRichiesteAttive.mockResolvedValue([]);
}

async function apriNuovaRichiesta() {
  conAccesso('GUEST');
  apri('/guest/richieste');
  await screen.findByRole('heading', { name: 'Le mie richieste abitative' });
  fireEvent.click(screen.getByRole('link', { name: 'Nuova richiesta' }));
  await screen.findByRole('heading', { name: 'Crea richiesta abitativa' });
}

function compilaRichiesta({ zona = 'Navigli', inizio = '2027-02-01', fine = '2027-06-30' } = {}) {
  fireEvent.change(screen.getByLabelText('Città'), { target: { value: 'Milano' } });
  if (zona) {
    fireEvent.change(screen.getByLabelText('Zona o quartiere'), { target: { value: zona } });
  }
  fireEvent.change(screen.getByLabelText('Data di inizio permanenza'), { target: { value: inizio } });
  fireEvent.change(screen.getByLabelText('Data di fine permanenza'), { target: { value: fine } });
}

function compilaEAccedi(email, password) {
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: email } });
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: password } });
  fireEvent.click(screen.getByRole('button', { name: 'Accedi' }));
}

describe('Accesso (RF_GU_3, RF_GU_4)', () => {
  beforeEach(() => {
    sessionStorage.clear();
    vi.resetAllMocks();
    logout.mockResolvedValue(undefined);
    preparaServiziRichieste();
  });

  afterEach(() => {
    cleanup();
  });

  it('mostra il form di accesso a chi non ha effettuato l\'accesso', async () => {
    apri('/');
    expect(await screen.findByRole('heading', { name: 'I-Need' })).toBeInTheDocument();
    expect(screen.getByLabelText('Email')).toBeInTheDocument();
    expect(screen.getByLabelText('Password')).toBeInTheDocument();
  });

  it('con credenziali corrette apre la home del ruolo e conserva il token', async () => {
    login.mockResolvedValue({ token: 'token-guest', tipo: 'Bearer', utente: ACCOUNT.GUEST });
    apri('/login');

    compilaEAccedi('marco.rossi@test.ineed.example', 'Test.Ineed2027');

    expect(await screen.findByRole('heading', { name: 'Home Guest' })).toBeInTheDocument();
    expect(login).toHaveBeenCalledWith('marco.rossi@test.ineed.example', 'Test.Ineed2027');
    expect(leggiToken()).toBe('token-guest');
  });

  it('con credenziali errate mostra il messaggio e non registra l\'accesso', async () => {
    login.mockRejectedValue({ response: { status: 401 } });
    apri('/login');

    compilaEAccedi('marco.rossi@test.ineed.example', 'Sbagliata1');

    expect(await screen.findByRole('alert')).toHaveTextContent('Email o password non corretti.');
    expect(leggiToken()).toBeNull();
  });

  it('con campi vuoti segnala i dati mancanti senza contattare il backend', async () => {
    apri('/login');

    fireEvent.click(screen.getByRole('button', { name: 'Accedi' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Inserire email e password.');
    expect(login).not.toHaveBeenCalled();
  });

  it('dopo l\'accesso torna alla sezione richiesta se appartiene al ruolo', async () => {
    login.mockResolvedValue({ token: 'token-host', tipo: 'Bearer', utente: ACCOUNT.HOST });
    apri('/host/proposte');

    expect(await screen.findByRole('heading', { name: 'I-Need' })).toBeInTheDocument();
    compilaEAccedi('emanuele.russo@test.ineed.example', 'Test.Ineed2027');

    expect(await screen.findByRole('heading', { name: 'Proposte di abbinamento' })).toBeInTheDocument();
  });

  it('l\'uscita revoca il token e riporta al login', async () => {
    conAccesso('GUEST');
    apri('/guest');
    expect(await screen.findByRole('heading', { name: 'Home Guest' })).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Esci' }));

    expect(await screen.findByRole('heading', { name: 'I-Need' })).toBeInTheDocument();
    expect(logout).toHaveBeenCalledTimes(1);
    expect(leggiToken()).toBeNull();
  });

  it('un token non più valido chiude la sessione', async () => {
    salvaSessione('token-revocato', ACCOUNT.GUEST);
    utenteAutenticato.mockRejectedValue({ response: { status: 401 } });
    apri('/guest');

    expect(await screen.findByRole('heading', { name: 'I-Need' })).toBeInTheDocument();
    expect(leggiToken()).toBeNull();
  });
});

describe('Navigazione per ruolo (mockup MU_GUEST, MU_HOST, MU_OPERATOR; RNF_A_1)', () => {
  beforeEach(() => {
    sessionStorage.clear();
    vi.resetAllMocks();
    preparaServiziRichieste();
  });

  afterEach(() => {
    cleanup();
  });

  it.each([
    ['GUEST', 'Home Guest', 'Guest', ['Home', 'Le mie richieste', 'Proposte di abbinamento']],
    ['HOST', 'Home Host', 'Host', ['Home', 'La mia abitazione', 'Proposte di abbinamento']],
    ['OPERATOR', 'Home Operator', 'Operator', ['Home', 'Richieste abitative', 'Convivenze']],
  ])('%s vede la propria home e il proprio menu', async (ruolo, titolo, etichetta, voci) => {
    conAccesso(ruolo);
    apri('/');

    expect(await screen.findByRole('heading', { name: titolo })).toBeInTheDocument();
    const menu = screen.getByRole('navigation');
    expect(within(menu).getAllByRole('link').map((voce) => voce.textContent)).toEqual(voci);
    expect(screen.getByTestId('ruolo-utente')).toHaveTextContent(etichetta);
    for (const voce of voci.slice(1)) {
      expect(screen.getAllByRole('link', { name: voce })).toHaveLength(2);
    }
  });

  it.each(['/operator/convivenze', '/host/abitazione/nuova'])(
    'senza accesso %s porta al login',
    async (percorso) => {
      apri(percorso);
      expect(await screen.findByRole('heading', { name: 'I-Need' })).toBeInTheDocument();
    }
  );

  it.each([
    ['GUEST', '/operator/convivenze'],
    ['GUEST', '/host/abitazione'],
    ['GUEST', '/host/abitazione/nuova'],
    ['HOST', '/guest/richieste'],
    ['OPERATOR', '/guest/proposte'],
  ])('%s non accede a %s', async (ruolo, percorso) => {
    conAccesso(ruolo);
    apri(percorso);
    expect(await screen.findByRole('heading', { name: 'Accesso non consentito' })).toBeInTheDocument();
  });

  it.each([
    ['GUEST', '/guest/richieste', 'Le mie richieste abitative', null],
    ['HOST', '/host/abitazione', 'La mia abitazione', 'UC_GA_1'],
    ['OPERATOR', '/operator/richieste', 'Richieste abitative attive', null],
    ['HOST', '/host/proposte/PA-2027-0006', 'Dettaglio proposta di abbinamento', 'UC_GM_2'],
    ['OPERATOR', '/operator/convivenze', 'Convivenze', 'UC_GC_1'],
  ])('%s raggiunge il punto di integrazione %s', async (ruolo, percorso, titolo, uc) => {
    conAccesso(ruolo);
    apri(percorso);
    expect(await screen.findByRole('heading', { name: titolo })).toBeInTheDocument();
    if (uc && uc !== 'UC_GA_1') {
      expect(screen.getByText(new RegExp(uc))).toBeInTheDocument();
    }
  });

  it('TC_GR_1.8: completa la richiesta in sette azioni e mostra la conferma', async () => {
    conAccesso('GUEST');
    apri('/');

    await screen.findByRole('heading', { name: 'Home Guest' });
    fireEvent.click(
      within(screen.getByRole('navigation')).getAllByRole('link', { name: 'Le mie richieste' })[0]
    );
    await screen.findByRole('heading', { name: 'Le mie richieste abitative' });

    fireEvent.click(screen.getByRole('link', { name: 'Nuova richiesta' }));
    await screen.findByRole('heading', { name: 'Crea richiesta abitativa' });
    compilaRichiesta();
    fireEvent.click(screen.getByRole('button', { name: 'Conferma richiesta' }));

    expect(await screen.findByText(/Richiesta abitativa creata con successo/i)).toBeInTheDocument();
    expect(presentaRichiesta).toHaveBeenCalledWith({
      areaId: 'AREA-MI-NAV',
      dataInizio: '2027-02-01',
      dataFine: '2027-06-30',
    });
    expect(screen.getAllByText(/Milano.*Navigli/).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/Attiva/i).length).toBeGreaterThan(0);
  });

  it('TC_GR_1.1: blocca la nuova richiesta quando il Guest ha già una richiesta attiva', async () => {
    verificaPresentabilita.mockResolvedValue({
      consentita: false,
      motivo: 'Esiste già una richiesta abitativa attiva',
    });
    conAccesso('GUEST');
    apri('/guest/richieste');

    expect(await screen.findByRole('heading', { name: 'Le mie richieste abitative' })).toBeInTheDocument();
    expect(await screen.findByText('Esiste già una richiesta abitativa attiva')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Nuova richiesta' })).toHaveAttribute('aria-disabled', 'true');
    fireEvent.click(screen.getByRole('link', { name: 'Nuova richiesta' }));
    expect(screen.getByRole('heading', { name: 'Le mie richieste abitative' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Crea richiesta abitativa' })).not.toBeInTheDocument();
    expect(presentaRichiesta).not.toHaveBeenCalled();
  });

  it('TC_GR_1.3: mantiene il modulo e non invia una richiesta senza zona', async () => {
    await apriNuovaRichiesta();
    compilaRichiesta({ zona: '' });
    fireEvent.click(screen.getByRole('button', { name: 'Conferma richiesta' }));

    expect(await screen.findByText('Selezionare una zona o quartiere.')).toBeInTheDocument();
    expect(screen.getByLabelText('Zona o quartiere')).toHaveClass('is-invalid');
    expect(screen.getByLabelText('Zona o quartiere')).toHaveValue('');
    expect(screen.getByLabelText('Città')).toHaveValue('Milano');
    expect(screen.getByLabelText('Data di inizio permanenza')).toHaveValue('2027-02-01');
    expect(screen.getByLabelText('Data di fine permanenza')).toHaveValue('2027-06-30');
    expect(presentaRichiesta).not.toHaveBeenCalled();
  });

  it('TC_GR_1.4: evidenzia entrambe le date, conserva i valori e consente la correzione e il reinvio', async () => {
    await apriNuovaRichiesta();
    compilaRichiesta({ inizio: '2027-06-30', fine: '2027-02-01' });
    fireEvent.click(screen.getByRole('button', { name: 'Conferma richiesta' }));

    expect(await screen.findAllByText(
      'La data di fine permanenza deve essere successiva alla data di inizio permanenza.'
    )).toHaveLength(2);
    expect(screen.getByRole('alert')).toHaveTextContent(
      'Impossibile creare la richiesta: la data di fine permanenza deve essere successiva alla data di inizio '
      + 'permanenza. Correggi le date e riprova.'
    );
    expect(screen.getByLabelText('Città')).toHaveValue('Milano');
    expect(screen.getByLabelText('Zona o quartiere')).toHaveValue('Navigli');
    expect(screen.getByLabelText('Data di inizio permanenza')).toHaveValue('2027-06-30');
    expect(screen.getByLabelText('Data di inizio permanenza')).toHaveClass('is-invalid');
    expect(screen.getByLabelText('Data di fine permanenza')).toHaveValue('2027-02-01');
    expect(screen.getByLabelText('Data di fine permanenza')).toHaveClass('is-invalid');
    expect(presentaRichiesta).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText('Data di inizio permanenza'), { target: { value: '2027-02-01' } });
    fireEvent.change(screen.getByLabelText('Data di fine permanenza'), { target: { value: '2027-06-30' } });
    fireEvent.click(screen.getByRole('button', { name: 'Conferma richiesta' }));

    expect(await screen.findByText(/Richiesta abitativa creata con successo/i)).toBeInTheDocument();
    expect(presentaRichiesta).toHaveBeenCalledTimes(1);
    expect(presentaRichiesta).toHaveBeenCalledWith({
      areaId: 'AREA-MI-NAV',
      dataInizio: '2027-02-01',
      dataFine: '2027-06-30',
    });
  });

  it('TC_GR_1.5: evidenzia entrambe le date quando coincidono e non invia la richiesta', async () => {
    await apriNuovaRichiesta();
    compilaRichiesta({ inizio: '2027-02-01', fine: '2027-02-01' });
    fireEvent.click(screen.getByRole('button', { name: 'Conferma richiesta' }));

    expect(await screen.findAllByText(
      'La data di fine permanenza deve essere successiva alla data di inizio permanenza.'
    )).toHaveLength(2);
    expect(screen.getByRole('alert')).toHaveTextContent(
      'la data di fine permanenza deve essere successiva alla data di inizio permanenza'
    );
    expect(screen.getByLabelText('Data di inizio permanenza')).toHaveValue('2027-02-01');
    expect(screen.getByLabelText('Data di inizio permanenza')).toHaveClass('is-invalid');
    expect(screen.getByLabelText('Data di fine permanenza')).toHaveValue('2027-02-01');
    expect(screen.getByLabelText('Data di fine permanenza')).toHaveClass('is-invalid');
    expect(presentaRichiesta).not.toHaveBeenCalled();
  });

  it("TC_GR_1.6 segnala l'errore tecnico senza mostrare una conferma", async () => {
    presentaRichiesta.mockRejectedValue(new Error('database non disponibile'));
    await apriNuovaRichiesta();
    compilaRichiesta();
    fireEvent.click(screen.getByRole('button', { name: 'Conferma richiesta' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(/riprov/i);
    expect(screen.getByRole('heading', { name: 'Crea richiesta abitativa' })).toBeInTheDocument();
    expect(screen.queryByText(/Richiesta abitativa creata con successo/i)).not.toBeInTheDocument();
  });

  it('TC_GR_1.7: annulla la compilazione senza inviare dati e torna alle richieste', async () => {
    await apriNuovaRichiesta();
    compilaRichiesta();
    fireEvent.click(screen.getByRole('button', { name: 'Annulla' }));

    expect(await screen.findByText(/Non hai ancora inserito richieste abitative/i)).toBeInTheDocument();
    expect(presentaRichiesta).not.toHaveBeenCalled();
  });

  it('un percorso sconosciuto riporta alla home del ruolo', async () => {
    conAccesso('OPERATOR');
    apri('/percorso/inesistente');
    expect(await screen.findByRole('heading', { name: 'Home Operator' })).toBeInTheDocument();
  });
});
