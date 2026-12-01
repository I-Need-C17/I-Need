/**
 * Navigazione per ruolo (RAD: NP_GUEST, NP_HOST, NP_OPERATOR; mockup MU_*):
 * voci del menu, home e sezioni di ogni ruolo. Le sezioni sono i punti di
 * integrazione delle schermate dei cinque casi d'uso: ogni Issue di UC
 * sostituisce il segnaposto della propria sezione con la pagina realizzata.
 */
export const RUOLI = Object.freeze({ GUEST: 'GUEST', HOST: 'HOST', OPERATOR: 'OPERATOR' });

export const NAVIGAZIONE = Object.freeze({
  GUEST: {
    etichetta: 'Guest',
    home: '/guest',
    voci: [
      { etichetta: 'Home', percorso: '/guest' },
      { etichetta: 'Le mie richieste', percorso: '/guest/richieste' },
      { etichetta: 'Proposte di abbinamento', percorso: '/guest/proposte' },
    ],
  },
  HOST: {
    etichetta: 'Host',
    home: '/host',
    voci: [
      { etichetta: 'Home', percorso: '/host' },
      { etichetta: 'La mia abitazione', percorso: '/host/abitazione' },
      { etichetta: 'Proposte di abbinamento', percorso: '/host/proposte' },
    ],
  },
  OPERATOR: {
    etichetta: 'Operator',
    home: '/operator',
    voci: [
      { etichetta: 'Home', percorso: '/operator' },
      { etichetta: 'Richieste abitative', percorso: '/operator/richieste' },
      { etichetta: 'Convivenze', percorso: '/operator/convivenze' },
    ],
  },
});

/**
 * Sezioni dei cinque UC: percorso relativo all'area del ruolo, titolo della
 * pagina (mockup), caso d'uso e oggetto boundary del RAD da realizzare.
 */
export const SEZIONI = Object.freeze({
  GUEST: [
    { percorso: 'richieste', titolo: 'Le mie richieste abitative', uc: 'UC_GR_1', boundary: 'RichiesteAbitativeView' },
    { percorso: 'richieste/nuova', titolo: 'Crea richiesta abitativa', uc: 'UC_GR_1', boundary: 'RichiestaAbitativaForm' },
    { percorso: 'proposte', titolo: 'Proposte di abbinamento', uc: 'UC_GM_2', boundary: 'ProposteAbbinamentoView' },
    { percorso: 'proposte/:codice', titolo: 'Dettaglio proposta di abbinamento', uc: 'UC_GM_2', boundary: 'DettaglioPropostaView' },
  ],
  HOST: [
    { percorso: 'abitazione', titolo: 'La mia abitazione', uc: 'UC_GA_1', boundary: 'AbitazioneView' },
    { percorso: 'abitazione/nuova', titolo: 'Inserisci abitazione', uc: 'UC_GA_1', boundary: 'AlloggioForm' },
    { percorso: 'proposte', titolo: 'Proposte di abbinamento', uc: 'UC_GM_2', boundary: 'ProposteAbbinamentoView' },
    { percorso: 'proposte/:codice', titolo: 'Dettaglio proposta di abbinamento', uc: 'UC_GM_2', boundary: 'DettaglioPropostaView' },
  ],
  OPERATOR: [
    { percorso: 'richieste', titolo: 'Richieste abitative', uc: 'UC_GM_1', boundary: 'ElencoRichiesteAbitativeView' },
    { percorso: 'richieste/:codice', titolo: 'Dettaglio richiesta abitativa', uc: 'UC_GM_1', boundary: 'GraduatoriaHostView' },
    { percorso: 'richieste/:codice/host/:idHost', titolo: 'Dettaglio Host', uc: 'UC_GM_1', boundary: 'DettaglioHostView' },
    { percorso: 'convivenze', titolo: 'Convivenze', uc: 'UC_GC_1', boundary: 'ConvivenzeView' },
    { percorso: 'convivenze/:codice', titolo: 'Dettaglio convivenza', uc: 'UC_GC_1', boundary: 'DettaglioConvivenzaView' },
  ],
});

export function homeDelRuolo(ruolo) {
  return NAVIGAZIONE[ruolo]?.home ?? '/login';
}

export function etichettaRuolo(ruolo) {
  return NAVIGAZIONE[ruolo]?.etichetta ?? '';
}

/** Indica se il percorso appartiene all'area del ruolo (usato per il ritorno dopo il login). */
export function percorsoDelRuolo(ruolo, percorso) {
  const home = NAVIGAZIONE[ruolo]?.home;
  return Boolean(home && percorso && (percorso === home || percorso.startsWith(`${home}/`)));
}
