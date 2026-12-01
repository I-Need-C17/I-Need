import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from '../App.jsx';
import AutenticazioneProvider from '../components/AutenticazioneProvider.jsx';
import { login, logout, utenteAutenticato } from '../services/autenticazioneService.js';
import { leggiToken, salvaSessione } from '../services/sessione.js';

vi.mock('../services/autenticazioneService.js', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  utenteAutenticato: vi.fn(),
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
    ['GUEST', '/guest/richieste', 'Le mie richieste abitative', 'UC_GR_1'],
    ['HOST', '/host/abitazione', 'La mia abitazione', 'UC_GA_1'],
    ['OPERATOR', '/operator/richieste', 'Richieste abitative', 'UC_GM_1'],
    ['HOST', '/host/proposte/PA-2027-0006', 'Dettaglio proposta di abbinamento', 'UC_GM_2'],
    ['OPERATOR', '/operator/convivenze', 'Convivenze', 'UC_GC_1'],
  ])('%s raggiunge il punto di integrazione %s', async (ruolo, percorso, titolo, uc) => {
    conAccesso(ruolo);
    apri(percorso);
    expect(await screen.findByRole('heading', { name: titolo })).toBeInTheDocument();
    if (uc !== 'UC_GA_1') {
      expect(screen.getByText(new RegExp(uc))).toBeInTheDocument();
    }
  });

  it('un percorso sconosciuto riporta alla home del ruolo', async () => {
    conAccesso('OPERATOR');
    apri('/percorso/inesistente');
    expect(await screen.findByRole('heading', { name: 'Home Operator' })).toBeInTheDocument();
  });
});
