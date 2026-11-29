import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import App from './App.jsx';
import apiClient from './services/apiClient.js';

describe('Bootstrap tecnico frontend', () => {
  it('renderizza la shell tecnica iniziale', () => {
    render(
      <MemoryRouter>
        <App />
      </MemoryRouter>
    );
    expect(screen.getByRole('heading', { name: /I-Need/i })).toBeInTheDocument();
  });

  it('configura il client REST con il prefisso /api/v1', () => {
    expect(apiClient.defaults.baseURL).toBe('/api/v1');
  });
});
