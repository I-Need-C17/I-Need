import apiClient from './apiClient.js';

/** Chiamate REST del sottosistema Autenticazione (RF_GU_3, RF_GU_4). */

export async function login(email, password) {
  const { data } = await apiClient.post('/auth/login', { email, password }, { saltaGestione401: true });
  return data;
}

export async function logout() {
  await apiClient.post('/auth/logout', null, { saltaGestione401: true });
}

export async function utenteAutenticato() {
  const { data } = await apiClient.get('/auth/utente');
  return data;
}
