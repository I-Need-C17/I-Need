const CLASSI = {
  successo: 'alert-success',
  errore: 'alert-danger',
  info: 'alert-info',
};

/**
 * Area messaggi comune delle schermate (mockup: «Area messaggi»; RNF_U_2):
 * mostra l'esito delle operazioni. I messaggi di errore delle API si ottengono
 * con messaggioErrore() di services/apiClient.js.
 */
export default function AreaMessaggi({ tipo = 'info', testo, onChiudi }) {
  if (!testo) {
    return null;
  }
  return (
    <div
      className={`alert ${CLASSI[tipo] ?? CLASSI.info} d-flex justify-content-between align-items-start`}
      role={tipo === 'errore' ? 'alert' : 'status'}
    >
      <span>{testo}</span>
      {onChiudi && <button type="button" className="btn-close ms-3" aria-label="Chiudi messaggio" onClick={onChiudi} />}
    </div>
  );
}
