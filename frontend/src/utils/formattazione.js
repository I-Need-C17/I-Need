/**
 * Restituisce la classe CSS semantica per gli stati di proposte e risposte.
 */
export function classeBadgeProposta(valore) {
  if (valore === 'ACCETTATA') {
    return 'ineed-badge-success';
  }
  if (valore === 'RIFIUTATA') {
    return 'ineed-badge-danger';
  }
  if (valore === 'IN_ATTESA' || valore === 'IN_ATTESA_RISPOSTA') {
    return 'ineed-badge-warning';
  }
  return 'ineed-badge-neutral';
}

/**
 * Converte una data ISO (`YYYY-MM-DD`) in formato italiano (`DD/MM/YYYY`).
 */
export function dataItaliana(data) {
  if (!data) {
    return '';
  }
  const parti = String(data).split('-');
  return parti.length === 3 ? `${parti[2]}/${parti[1]}/${parti[0]}` : data;
}
