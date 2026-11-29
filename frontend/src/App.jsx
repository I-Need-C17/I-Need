import { Route, Routes } from 'react-router-dom';

function StatusPage() {
  return (
    <main className="container py-5">
      <div className="p-4 border rounded bg-light">
        <h1 className="h3 mb-2">I-Need — Ambiente pronto</h1>
        <p className="text-muted mb-0">
          Bootstrap tecnico completato (React, Bootstrap, React Router).
        </p>
      </div>
    </main>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<StatusPage />} />
    </Routes>
  );
}
