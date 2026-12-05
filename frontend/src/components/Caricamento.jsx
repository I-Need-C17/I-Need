export default function Caricamento({ testo = 'Caricamento…', pienaPagina = false }) {
  return (
    <div
      className={`d-flex justify-content-center align-items-center gap-2 ${pienaPagina ? 'min-vh-100' : 'py-5'}`}
      role="status"
    >
      <div
        className={`spinner-border text-secondary${pienaPagina ? '' : ' spinner-border-sm'}`}
        aria-hidden="true"
      />
      <span className="text-muted">{testo}</span>
    </div>
  );
}
