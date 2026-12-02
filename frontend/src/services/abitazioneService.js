import apiClient from './apiClient.js';

export function recuperaAree() {
  return apiClient.get('/abitazione/aree');
}

export function recuperaAlloggio() {
  return apiClient.get('/abitazione');
}

export function registraAlloggio(dati) {
  return apiClient.post('/abitazione', dati);
}
