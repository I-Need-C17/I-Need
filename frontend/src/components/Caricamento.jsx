export default function Caricamento({ testo = 'Caricamento…' }) {
  return (
    <div className="d-flex justify-content-center align-items-center min-vh-100" role="status">
      <div className="spinner-border text-secondary me-2" aria-hidden="true" />
      <span>{testo}</span>
    </div>
  );
}
