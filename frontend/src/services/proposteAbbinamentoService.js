import apiClient from './apiClient.js';

export async function recuperaProposteRicevute() {
  const risposta = await apiClient.get('/matching/proposte/ricevute');
  return risposta.data;
}

export async function recuperaDettaglioProposta(codice) {
  const risposta = await apiClient.get(`/matching/proposte/${encodeURIComponent(codice)}`);
  return risposta.data;
}

export async function accettaProposta(codice) {
  const risposta = await apiClient.post(
    `/matching/proposte/${encodeURIComponent(codice)}/accetta`
  );
  return risposta.data;
}

export async function rifiutaProposta(codice) {
  const risposta = await apiClient.post(
    `/matching/proposte/${encodeURIComponent(codice)}/rifiuta`
  );
  return risposta.data;
}
