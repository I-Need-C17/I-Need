import apiClient from './apiClient.js';

export async function recuperaRichiesteAttive() {
  const risposta = await apiClient.get('/matching/richieste');
  return risposta.data;
}

export async function cercaHostIdonei(codiceRichiesta) {
  const risposta = await apiClient.get(
    `/matching/richieste/${encodeURIComponent(codiceRichiesta)}/host-idonei`
  );
  return risposta.data;
}

export async function recuperaDettaglioHost(codiceRichiesta, idHost) {
  const risposta = await apiClient.get(
    `/matching/richieste/${encodeURIComponent(codiceRichiesta)}/host/${encodeURIComponent(idHost)}`
  );
  return risposta.data;
}

export async function inviaProposta(codiceRichiesta, idHost) {
  const risposta = await apiClient.post('/matching/proposte', { codiceRichiesta, idHost });
  return risposta.data;
}
