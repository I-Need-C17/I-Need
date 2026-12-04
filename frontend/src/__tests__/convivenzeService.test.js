import { beforeEach, describe, expect, it, vi } from 'vitest';
import apiClient from '../services/apiClient.js';
import { recuperaConvivenze } from '../services/convivenzeService.js';

vi.mock('../services/apiClient.js', () => ({
  default: {
    get: vi.fn(),
  },
}));

describe('convivenzeService', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it('non invia come parametri i filtri vuoti', async () => {
    apiClient.get.mockResolvedValue({ data: [] });

    await expect(recuperaConvivenze({
      stato: '',
      inizioDa: '',
      inizioA: '',
      fineDa: '',
      fineA: '',
      nominativoHost: 'Marta Verdi',
      nominativoGuest: '',
    })).resolves.toEqual([]);

    expect(apiClient.get).toHaveBeenCalledWith('/convivenze', {
      params: { nominativoHost: 'Marta Verdi' },
    });
  });
});
