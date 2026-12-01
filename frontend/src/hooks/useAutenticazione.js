import { createContext, useContext } from 'react';

/**
 * Stato di accesso condiviso: stato ('verifica' | 'autenticato' | 'anonimo'),
 * utente autenticato ({ idUtente, nome, cognome, email, ruolo }) e le azioni
 * accedi(email, password) ed esci().
 */
export const ContestoAutenticazione = createContext(null);

export function useAutenticazione() {
  const contesto = useContext(ContestoAutenticazione);
  if (!contesto) {
    throw new Error('useAutenticazione deve essere usato dentro AutenticazioneProvider');
  }
  return contesto;
}
