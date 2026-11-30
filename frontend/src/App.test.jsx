import { cleanup, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it } from 'vitest';
import App from './App.jsx';
import AutenticazioneProvider from './components/AutenticazioneProvider.jsx';
import apiClient from './services/apiClient.js';

describe('Bootstrap tecnico frontend', () => {
  afterEach(() => {
    cleanup();
  });

  // Aggiornato con la issue #42: la pagina iniziale non è più la shell tecnica ma,
  // senza un accesso attivo, il form di login dell'applicazione.
  it('renderizza la pagina iniziale dell\'applicazione', async () => {
    sessionStorage.clear();
    render(
      <MemoryRouter>
        <AutenticazioneProvider>
          <App />
        </AutenticazioneProvider>
      </MemoryRouter>
    );
    expect(await screen.findByRole('heading', { name: /I-Need/i })).toBeInTheDocument();
  });

  it('configura il client REST con il prefisso /api/v1', () => {
    expect(apiClient.defaults.baseURL).toBe('/api/v1');
  });
});
