import { useCallback, useEffect, useMemo, useState } from 'react';
import { ContestoAutenticazione } from '../hooks/useAutenticazione.js';
import { impostaGestoreNonAutenticato } from '../services/apiClient.js';
import { login, logout, utenteAutenticato } from '../services/autenticazioneService.js';
import { cancellaSessione, leggiToken, leggiUtente, salvaSessione } from '../services/sessione.js';

/**
 * Gestisce lo stato di accesso per tutta l'applicazione. All'avvio, se nel
 * browser è presente un token, lo verifica con il backend (GET /auth/utente):
 * ruolo e dati dell'utente provengono sempre dal server. Una risposta 401 a
 * qualsiasi richiesta chiude la sessione.
 */
export default function AutenticazioneProvider({ children }) {
  const [stato, setStato] = useState(() => (leggiToken() ? 'verifica' : 'anonimo'));
  const [utente, setUtente] = useState(() => (leggiToken() ? leggiUtente() : null));

  const terminaSessione = useCallback(() => {
    cancellaSessione();
    setUtente(null);
    setStato('anonimo');
  }, []);

  useEffect(() => {
    impostaGestoreNonAutenticato(terminaSessione);
    return () => impostaGestoreNonAutenticato(null);
  }, [terminaSessione]);

  useEffect(() => {
    if (stato !== 'verifica') {
      return undefined;
    }
    let attivo = true;
    utenteAutenticato()
      .then((datiUtente) => {
        if (!attivo) {
          return;
        }
        salvaSessione(leggiToken(), datiUtente);
        setUtente(datiUtente);
        setStato('autenticato');
      })
      .catch(() => {
        if (attivo) {
          terminaSessione();
        }
      });
    return () => {
      attivo = false;
    };
  }, [stato, terminaSessione]);

  const accedi = useCallback(async (email, password) => {
    const risposta = await login(email, password);
    salvaSessione(risposta.token, risposta.utente);
    setUtente(risposta.utente);
    setStato('autenticato');
    return risposta.utente;
  }, []);

  const esci = useCallback(async () => {
    try {
      await logout();
    } catch {
      // La sessione viene chiusa comunque lato client.
    } finally {
      terminaSessione();
    }
  }, [terminaSessione]);

  const valore = useMemo(() => ({ stato, utente, accedi, esci }), [stato, utente, accedi, esci]);

  return <ContestoAutenticazione.Provider value={valore}>{children}</ContestoAutenticazione.Provider>;
}
