/**
 * Segnaposto di una sezione di caso d'uso. È il punto di integrazione della
 * schermata: l'Issue dell'UC sostituisce questo componente con la pagina
 * realizzata (oggetto boundary del RAD), nella route definita in navigazione.js.
 */
export default function SezioneInPreparazione({ titolo, uc, boundary }) {
  return (
    <>
      <h1 className="fw-bold mb-4">{titolo}</h1>
      <div className="p-4 bg-light border rounded-3 text-muted" data-uc={uc} data-boundary={boundary}>
        Sezione in fase di realizzazione ({uc}).
      </div>
    </>
  );
}
