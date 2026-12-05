const CLASSI = {
  successo: 'alert-success',
  errore: 'alert-danger',
  info: 'alert-info',
  avviso: 'alert-warning',
};

function IconaMessaggio({ tipo }) {
  const props = {
    width: 18,
    height: 18,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth: 1.85,
    strokeLinecap: 'round',
    strokeLinejoin: 'round',
    className: 'flex-shrink-0 mt-1',
    'aria-hidden': true,
  };

  if (tipo === 'successo') {
    return (
      <svg {...props}>
        <circle cx="12" cy="12" r="9" />
        <path d="m8.5 12.5 2.5 2.5 4.5-5" />
      </svg>
    );
  }
  if (tipo === 'errore') {
    return (
      <svg {...props}>
        <circle cx="12" cy="12" r="9" />
        <path d="M12 8v5" />
        <path d="M12 16.5h.01" />
      </svg>
    );
  }
  return (
    <svg {...props}>
      <circle cx="12" cy="12" r="9" />
      <path d="M12 11v5" />
      <path d="M12 8h.01" />
    </svg>
  );
}

/**
 * Area messaggi compatta per esiti di successo, errore o informazione.
 */
export default function AreaMessaggi({ tipo = 'info', testo, onChiudi }) {
  if (!testo) {
    return null;
  }
  return (
    <div
      className={`alert ineed-alert ${CLASSI[tipo] ?? CLASSI.info} mb-4`}
      role={tipo === 'errore' ? 'alert' : 'status'}
    >
      <div className="d-flex align-items-start gap-2">
        <IconaMessaggio tipo={tipo} />
        <span>{testo}</span>
      </div>
      {onChiudi && (
        <button type="button" className="btn-close ms-2" aria-label="Chiudi messaggio" onClick={onChiudi} />
      )}
    </div>
  );
}
