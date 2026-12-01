import apiClient from './apiClient.js';

export async function elencaAree() {
  const risposta = await apiClient.get('/richieste-abitative/aree');
  return risposta.data;
}

export async function verificaPresentabilita() {
  const risposta = await apiClient.get('/richieste-abitative/presentabilita');
  return risposta.data;
}

export async function recuperaRichieste() {
  const risposta = await apiClient.get('/richieste-abitative');
  return risposta.data;
}

export async function presentaRichiesta(payload) {
  const risposta = await apiClient.post('/richieste-abitative', payload);
  return risposta.data;
}
