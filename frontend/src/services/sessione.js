/**
 * Stato di accesso persistito nel browser: token JWT e dati essenziali
 * dell'utente autenticato. Si usa sessionStorage, che si svuota alla chiusura
 * della scheda: il token non resta salvato tra sessioni diverse del browser.
 */
const CHIAVE_TOKEN = 'ineed.token';
const CHIAVE_UTENTE = 'ineed.utente';

function archivio() {
  try {
    return window.sessionStorage;
  } catch {
    return null;
  }
}

export function leggiToken() {
  return archivio()?.getItem(CHIAVE_TOKEN) ?? null;
}

export function leggiUtente() {
  try {
    const valore = archivio()?.getItem(CHIAVE_UTENTE);
    return valore ? JSON.parse(valore) : null;
  } catch {
    return null;
  }
}

export function salvaSessione(token, utente) {
  const memoria = archivio();
  if (!memoria) {
    return;
  }
  memoria.setItem(CHIAVE_TOKEN, token);
  memoria.setItem(CHIAVE_UTENTE, JSON.stringify(utente));
}

export function cancellaSessione() {
  const memoria = archivio();
  memoria?.removeItem(CHIAVE_TOKEN);
  memoria?.removeItem(CHIAVE_UTENTE);
}
