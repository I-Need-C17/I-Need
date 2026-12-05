import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import DettaglioPropostaView from '../pages/DettaglioPropostaView.jsx';
import ProposteAbbinamentoView from '../pages/ProposteAbbinamentoView.jsx';
import { useAutenticazione } from '../hooks/useAutenticazione.js';
import {
  accettaProposta,
  recuperaDettaglioProposta,
  recuperaProposteRicevute,
  rifiutaProposta,
} from '../services/proposteAbbinamentoService.js';

vi.mock('../hooks/useAutenticazione.js', () => ({
  useAutenticazione: vi.fn(),
}));

vi.mock('../services/proposteAbbinamentoService.js', () => ({
  accettaProposta: vi.fn(),
  recuperaDettaglioProposta: vi.fn(),
  recuperaProposteRicevute: vi.fn(),
  rifiutaProposta: vi.fn(),
}));

const UTENTE = {
  idUtente: 'U-GUEST-01',
  nome: 'Luca',
  cognome: 'Rossi',
  email: 'luca.rossi@example.test',
  ruolo: 'GUEST',
};

const UTENTE_HOST = {
  idUtente: 'U-HOST-01',
  nome: 'Emanuele',
  cognome: 'Russo',
  email: 'emanuele.russo@example.test',
  ruolo: 'HOST',
};

const PROPOSTA_RICEVUTA = {
  codice: 'PA-2027-0005',
  nomeHost: 'Giulia',
  cognomeHost: 'Bianchi',
  stato: 'IN_ATTESA_RISPOSTA',
};

const PROPOSTA_RICEVUTA_HOST = {
  codice: 'PA-2027-0005',
  nomeGuest: 'Marco',
  cognomeGuest: 'Verdi',
  stato: 'IN_ATTESA_RISPOSTA',
};

const DETTAGLIO_PROPOSTA = {
  proposta: {
    ...PROPOSTA_RICEVUTA,
    codiceRichiesta: 'RA-2027-0004',
    esitoHost: 'ACCETTATA',
    esitoGuest: 'IN_ATTESA',
  },
  controparte: {
    nome: 'Giulia',
    cognome: 'Bianchi',
    ruolo: 'HOST',
  },
  dataInizio: '2027-02-01',
  dataFine: '2027-06-30',
  preferenze: [],
  alloggio: {
    tipologia: 'Stanza singola',
    indirizzo: 'Via Giovanni Pacini 14',
    citta: 'Milano',
    zona: 'Città Studi',
    dataInizioDisponibilita: '2027-02-01',
    dataFineDisponibilita: '2027-06-30',
  },
  puoRispondere: true,
};

const DETTAGLIO_PROPOSTA_HOST = {
  ...DETTAGLIO_PROPOSTA,
  proposta: {
    ...DETTAGLIO_PROPOSTA.proposta,
    ...PROPOSTA_RICEVUTA_HOST,
  },
  controparte: {
    nome: 'Marco',
    cognome: 'Verdi',
    ruolo: 'GUEST',
  },
};

function apriProposte(utente = UTENTE) {
  const percorso = utente.ruolo === 'HOST' ? '/host/proposte' : '/guest/proposte';
  return render(
    <MemoryRouter initialEntries={[percorso]}>
      <Routes>
        <Route path="/guest/proposte" element={<ProposteAbbinamentoView />} />
        <Route path="/guest/proposte/:codice" element={<DettaglioPropostaView />} />
        <Route path="/host/proposte" element={<ProposteAbbinamentoView />} />
        <Route path="/host/proposte/:codice" element={<DettaglioPropostaView />} />
      </Routes>
    </MemoryRouter>
  );
}

async function apriDettaglio(utente = UTENTE) {
  apriProposte(utente);
  const rigaProposta = (await screen.findAllByRole('row'))[1];
  fireEvent.click(within(rigaProposta).getByRole('link', { name: 'Visualizza dettaglio' }));
  await screen.findByRole('heading', { name: 'Dettaglio proposta di abbinamento' });
}

describe('Risposta alla proposta di abbinamento (UC_GM_2)', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    useAutenticazione.mockReturnValue({ utente: UTENTE });
    recuperaProposteRicevute.mockResolvedValue([PROPOSTA_RICEVUTA]);
    recuperaDettaglioProposta.mockResolvedValue(DETTAGLIO_PROPOSTA);
    accettaProposta.mockResolvedValue({});
    rifiutaProposta.mockResolvedValue({});
  });

  afterEach(cleanup);

  it('TC_GM_2.5 (RE3): annulla il rifiuto senza inviare risposte né alterare la proposta', async () => {
    await apriDettaglio();

    fireEvent.click(screen.getByRole('button', { name: 'Rifiuta proposta' }));
    const dialogo = screen.getByRole('dialog');
    expect(within(dialogo).getByRole('heading', {
      name: 'Conferma rifiuto proposta',
      exact: true,
    })).toBeInTheDocument();
    expect(dialogo).toHaveTextContent('PA-2027-0005');
    expect(dialogo).toHaveTextContent('Giulia Bianchi');
    expect(dialogo).toHaveTextContent(
      "Sei sicuro di voler rifiutare la proposta PA-2027-0005 dell'Host Giulia Bianchi?"
    );
    expect(within(dialogo).getByRole('button', { name: 'Conferma', exact: true }))
      .toBeInTheDocument();

    fireEvent.click(within(dialogo).getByRole('button', { name: 'Annulla' }));

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.getByText('In attesa delle risposte')).toBeInTheDocument();
    const informazioni = screen.getByRole('region', { name: 'Informazioni sulla proposta' });
    expect(within(informazioni).getByText('Accettata')).toBeInTheDocument();
    expect(within(informazioni).getByText('In attesa')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Accetta proposta' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Rifiuta proposta' })).toBeInTheDocument();
    expect(rifiutaProposta).not.toHaveBeenCalled();
    expect(accettaProposta).not.toHaveBeenCalled();
  });

  it('TC_GM_2.6 (RE4): torna all’elenco senza registrare una risposta', async () => {
    await apriDettaglio();

    fireEvent.click(screen.getByRole('link', { name: 'Torna all’elenco' }));

    expect(await screen.findByRole('heading', { name: 'Proposte di abbinamento' }))
      .toBeInTheDocument();
    expect(screen.getByText('PA-2027-0005')).toBeInTheDocument();
    expect(screen.getByText('In attesa delle risposte')).toBeInTheDocument();
    expect(accettaProposta).not.toHaveBeenCalled();
    expect(rifiutaProposta).not.toHaveBeenCalled();
  });

  it('TC_GM_2.7: il Guest accetta per primo e la proposta resta in attesa della risposta dell’Host', async () => {
    const dettaglioHostInAttesa = {
      ...DETTAGLIO_PROPOSTA,
      proposta: { ...DETTAGLIO_PROPOSTA.proposta, esitoHost: 'IN_ATTESA', esitoGuest: 'IN_ATTESA' },
    };
    recuperaDettaglioProposta.mockResolvedValue(dettaglioHostInAttesa);
    accettaProposta.mockResolvedValue({
      convivenzaAttivata: false,
      dettaglio: {
        ...dettaglioHostInAttesa,
        proposta: { ...dettaglioHostInAttesa.proposta, esitoGuest: 'ACCETTATA' },
        puoRispondere: false,
      },
      riepilogoConvivenza: null,
    });

    await apriDettaglio(UTENTE);
    fireEvent.click(screen.getByRole('button', { name: 'Accetta proposta' }));

    expect(await screen.findByText(
      'Accettazione registrata. È ancora necessaria la risposta dell’altra parte.'
    )).toBeInTheDocument();
    expect(screen.queryByRole('region', { name: 'Riepilogo convivenza attivata' }))
      .not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Accetta proposta' })).not.toBeInTheDocument();
    expect(accettaProposta).toHaveBeenCalledTimes(1);
    expect(accettaProposta).toHaveBeenCalledWith('PA-2027-0005');
    expect(rifiutaProposta).not.toHaveBeenCalled();
  });

  it('TC_GM_2.9: il Guest accetta la proposta già accettata dall’Host e la convivenza viene attivata', async () => {
    accettaProposta.mockResolvedValue({
      convivenzaAttivata: true,
      dettaglio: {
        ...DETTAGLIO_PROPOSTA,
        proposta: { ...DETTAGLIO_PROPOSTA.proposta, stato: 'ACCETTATA', esitoGuest: 'ACCETTATA' },
        puoRispondere: false,
      },
      riepilogoConvivenza: {
        codice: 'CV-2027-0005',
        stato: 'ATTIVA',
        dataInizio: '2027-02-01',
        dataFinePrevista: '2027-06-30',
      },
    });

    await apriDettaglio(UTENTE);
    fireEvent.click(screen.getByRole('button', { name: 'Accetta proposta' }));

    expect(await screen.findByText(
      'Proposta di abbinamento accettata con successo. Entrambi i conviventi hanno accettato la proposta e la convivenza è stata attivata.'
    )).toBeInTheDocument();
    const riepilogo = screen.getByRole('region', { name: 'Riepilogo convivenza attivata' });
    expect(riepilogo).toHaveTextContent('CV-2027-0005');
    expect(riepilogo).toHaveTextContent('dal 01/02/2027 al 30/06/2027');
    expect(screen.queryByRole('button', { name: 'Accetta proposta' })).not.toBeInTheDocument();
    expect(accettaProposta).toHaveBeenCalledTimes(1);
    expect(accettaProposta).toHaveBeenCalledWith('PA-2027-0005');
    expect(rifiutaProposta).not.toHaveBeenCalled();
  });

  it.each([
    {
      // Frame RC1-SP1-EX1-RE2-ST1: l’Host non ha ancora risposto.
      titolo: 'TC_GM_2.8: il Guest rifiuta per primo la proposta e torna all’elenco con il messaggio previsto',
      utente: UTENTE,
      proposta: PROPOSTA_RICEVUTA,
      dettaglio: {
        ...DETTAGLIO_PROPOSTA,
        proposta: { ...DETTAGLIO_PROPOSTA.proposta, esitoHost: 'IN_ATTESA', esitoGuest: 'IN_ATTESA' },
      },
      messaggio: 'Proposta di abbinamento rifiutata con successo. La tua richiesta abitativa è nuovamente disponibile per futuri abbinamenti.',
    },
    {
      // Frame RC1-SP1-EX2-RE2-ST1: l’Host ha già accettato.
      titolo: 'TC_GM_2.10: il Guest rifiuta la proposta già accettata dall’Host e torna all’elenco con il messaggio previsto',
      utente: UTENTE,
      proposta: PROPOSTA_RICEVUTA,
      dettaglio: DETTAGLIO_PROPOSTA,
      messaggio: 'Proposta di abbinamento rifiutata con successo. La tua richiesta abitativa è nuovamente disponibile per futuri abbinamenti.',
    },
    {
      // Variante di rifiuto del frame [single] RC2 (Host destinatario), coperto dalla scheda
      // TC_GM_2.4 con l’accettazione: test aggiuntivo, non associato a una scheda TCS.
      titolo: 'RC2 (variante): l’Host rifiuta la proposta ricevuta e torna all’elenco con il messaggio previsto',
      utente: UTENTE_HOST,
      proposta: PROPOSTA_RICEVUTA_HOST,
      dettaglio: {
        ...DETTAGLIO_PROPOSTA_HOST,
        proposta: {
          ...DETTAGLIO_PROPOSTA_HOST.proposta,
          esitoHost: 'IN_ATTESA',
          esitoGuest: 'IN_ATTESA',
        },
      },
      messaggio: 'Hai rifiutato la proposta di abbinamento ricevuta da Marco Verdi (Guest).',
    },
  ])('$titolo', async ({
    utente,
    proposta,
    dettaglio,
    messaggio,
  }) => {
    useAutenticazione.mockReturnValue({ utente });
    recuperaProposteRicevute.mockResolvedValueOnce([proposta]);
    recuperaDettaglioProposta.mockResolvedValue(dettaglio);

    await apriDettaglio(utente);

    fireEvent.click(screen.getByRole('button', { name: 'Rifiuta proposta' }));
    const dialogo = screen.getByRole('dialog');
    expect(within(dialogo).getByRole('heading', {
      name: 'Conferma rifiuto proposta',
      exact: true,
    })).toBeInTheDocument();
    expect(dialogo).toHaveTextContent('PA-2027-0005');
    expect(dialogo).toHaveTextContent(
      `${dettaglio.controparte.nome} ${dettaglio.controparte.cognome}`
    );
    const riferimentoAtteso = dettaglio.controparte.ruolo === 'HOST' ? "dell'Host" : 'del Guest';
    expect(dialogo).toHaveTextContent(
      `Sei sicuro di voler rifiutare la proposta ${proposta.codice} ${riferimentoAtteso} `
      + `${dettaglio.controparte.nome} ${dettaglio.controparte.cognome}?`
    );
    recuperaProposteRicevute.mockResolvedValueOnce([{ ...proposta, stato: 'RIFIUTATA' }]);
    fireEvent.click(within(dialogo).getByRole('button', { name: 'Conferma', exact: true }));

    expect(await screen.findByText(messaggio)).toBeInTheDocument();
    expect(await screen.findByRole('heading', { name: 'Proposte di abbinamento' }))
      .toBeInTheDocument();
    expect(screen.getByText(proposta.codice)).toBeInTheDocument();
    expect(screen.getByText('Rifiutata')).toBeInTheDocument();
    expect(rifiutaProposta).toHaveBeenCalledTimes(1);
    expect(rifiutaProposta).toHaveBeenCalledWith('PA-2027-0005');
    expect(accettaProposta).not.toHaveBeenCalled();
  });
});
