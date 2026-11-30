import axios from 'axios';
import { leggiToken } from './sessione.js';

/**
 * Client REST comune a tutti i casi d'uso (SDD §3.3): prefisso /api/v1, token
 * JWT nell'header Authorization e gestione centralizzata delle risposte 401.
 * I servizi dei singoli UC in src/services/ usano questo client e non
 * gestiscono token o sessione.
 */
const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  headers: {
    'Content-Type': 'application/json',
  },
});

let gestoreNonAutenticato = null;

/**
 * Registra la funzione da eseguire quando il backend risponde 401 a una
 * richiesta autenticata (token scaduto, revocato o non valido).
 */
export function impostaGestoreNonAutenticato(gestore) {
  gestoreNonAutenticato = gestore;
}

apiClient.interceptors.request.use((config) => {
  const token = leggiToken();
  if (token) {
    const valore = `Bearer ${token}`;
    if (typeof config.headers?.set === 'function') {
      config.headers.set('Authorization', valore);
    } else {
      config.headers = { ...config.headers, Authorization: valore };
    }
  }
  return config;
});

apiClient.interceptors.response.use(
  (risposta) => risposta,
  (errore) => {
    const stato = errore?.response?.status;
    if (stato === 401 && !errore?.config?.saltaGestione401 && gestoreNonAutenticato) {
      gestoreNonAutenticato();
    }
    return Promise.reject(errore);
  }
);

/**
 * Messaggio da mostrare nell'area messaggi (RNF_U_2): quello restituito dal
 * backend nel campo "messaggio" oppure il testo predefinito.
 */
export function messaggioErrore(errore, predefinito) {
  const messaggio = errore?.response?.data?.messaggio;
  return typeof messaggio === 'string' && messaggio.trim() ? messaggio : predefinito;
}

export function checkHealth() {
  return apiClient.get('/health');
}

export default apiClient;
