import apiClient from './apiClient.js';

export async function recuperaConvivenze(filtri = {}) {
  const params = Object.fromEntries(
    Object.entries(filtri).filter(([, valore]) => valore !== '')
  );
  const risposta = await apiClient.get('/convivenze', { params });
  return risposta.data;
}

export async function recuperaDettaglioConvivenza(codice) {
  const risposta = await apiClient.get(`/convivenze/${encodeURIComponent(codice)}`);
  return risposta.data;
}
