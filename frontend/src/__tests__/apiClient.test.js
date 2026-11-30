import { AxiosError } from 'axios';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import apiClient, { impostaGestoreNonAutenticato, messaggioErrore } from '../services/apiClient.js';
import { salvaSessione } from '../services/sessione.js';

const leggiAuthorization = async (config) => ({
  data: config.headers?.Authorization ?? null,
  status: 200,
  statusText: 'OK',
  headers: {},
  config,
});

const rispondiCon = (stato) => async (config) => {
  throw new AxiosError('Errore', 'ERR_BAD_RESPONSE', config, null, {
    status: stato,
    statusText: String(stato),
    data: { messaggio: 'Messaggio dal backend' },
    headers: {},
    config,
  });
};

describe('apiClient: gestione comune di token e risposte', () => {
  beforeEach(() => {
    sessionStorage.clear();
  });

  afterEach(() => {
    impostaGestoreNonAutenticato(null);
  });

  it('invia il token JWT nell\'header Authorization quando è presente un accesso', async () => {
    salvaSessione('token-di-prova', { ruolo: 'GUEST' });
    const risposta = await apiClient.get('/prova', { adapter: leggiAuthorization });
    expect(risposta.data).toBe('Bearer token-di-prova');
  });

  it('non invia l\'header Authorization senza accesso', async () => {
    const risposta = await apiClient.get('/prova', { adapter: leggiAuthorization });
    expect(risposta.data).toBeNull();
  });

  it('su 401 avvisa il gestore della sessione', async () => {
    const gestore = vi.fn();
    impostaGestoreNonAutenticato(gestore);
    await expect(apiClient.get('/prova', { adapter: rispondiCon(401) })).rejects.toBeInstanceOf(AxiosError);
    expect(gestore).toHaveBeenCalledTimes(1);
  });

  it('non avvisa il gestore per il 401 delle credenziali errate al login né per altri errori', async () => {
    const gestore = vi.fn();
    impostaGestoreNonAutenticato(gestore);
    await expect(
      apiClient.post('/auth/login', {}, { adapter: rispondiCon(401), saltaGestione401: true })
    ).rejects.toBeInstanceOf(AxiosError);
    await expect(apiClient.get('/prova', { adapter: rispondiCon(403) })).rejects.toBeInstanceOf(AxiosError);
    await expect(apiClient.get('/prova', { adapter: rispondiCon(500) })).rejects.toBeInstanceOf(AxiosError);
    expect(gestore).not.toHaveBeenCalled();
  });

  it('estrae il messaggio d\'errore del backend per l\'area messaggi', async () => {
    const errore = await apiClient.get('/prova', { adapter: rispondiCon(403) }).catch((e) => e);
    expect(messaggioErrore(errore, 'Predefinito')).toBe('Messaggio dal backend');
    expect(messaggioErrore(new Error('rete'), 'Predefinito')).toBe('Predefinito');
    expect(messaggioErrore(undefined, 'Predefinito')).toBe('Predefinito');
  });
});
