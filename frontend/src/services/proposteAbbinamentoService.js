import apiClient from './apiClient.js';

export async function recuperaProposte() {
  const risposta = await apiClient.get('/proposte');
  return risposta.data;
}

export async function recuperaDettaglioProposta(codice) {
  const risposta = await apiClient.get(`/proposte/${encodeURIComponent(codice)}`);
  return risposta.data;
}

export async function accettaProposta(codice) {
  const risposta = await apiClient.post(`/proposte/${encodeURIComponent(codice)}/accetta`);
  return risposta.data;
}

export async function rifiutaProposta(codice) {
  const risposta = await apiClient.post(`/proposte/${encodeURIComponent(codice)}/rifiuta`);
  return risposta.data;
}
