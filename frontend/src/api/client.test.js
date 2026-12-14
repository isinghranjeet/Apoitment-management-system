import { afterEach, describe, expect, it, vi } from 'vitest';
import { api, setUnauthorizedHandler } from './client.js';

afterEach(() => {
  sessionStorage.clear();
  setUnauthorizedHandler(undefined);
});

describe('Spring API client', () => {
  it('does not send a stale JWT to public login or directory endpoints', async () => {
    sessionStorage.setItem('hospital.accessToken', 'expired.token.value');
    const requests = [];
    const adapter = async (config) => {
      requests.push(config);
      return { data: [], status: 200, statusText: 'OK', headers: {}, config };
    };

    await api.post('/auth/login', {}, { adapter });
    await api.get('/doctors', { adapter });
    await api.get('/specializations', { adapter });

    expect(requests).toHaveLength(3);
    requests.forEach((config) => expect(config.headers.Authorization).toBeUndefined());
  });

  it('does not treat an invalid public login as an expired protected session', async () => {
    sessionStorage.setItem('hospital.accessToken', 'expired.token.value');
    const unauthorizedHandler = vi.fn();
    setUnauthorizedHandler(unauthorizedHandler);

    await expect(api.post('/auth/login', {}, {
      adapter: async (config) => {
        const response = { data: {}, status: 401, statusText: 'Unauthorized', headers: {}, config };
        throw Object.assign(new Error('Unauthorized'), { config, response });
      },
    })).rejects.toThrow('Unauthorized');

    expect(unauthorizedHandler).not.toHaveBeenCalled();
  });

  it('attaches the session JWT to protected API requests', async () => {
    sessionStorage.setItem('hospital.accessToken', 'header.payload.signature');
    let requestConfig;

    await api.get('/patients/me', {
      adapter: async (config) => {
        requestConfig = config;
        return { data: { id: 8 }, status: 200, statusText: 'OK', headers: {}, config };
      },
    });

    expect(requestConfig.baseURL).toBe('/api/v1');
    expect(requestConfig.url).toBe('/patients/me');
    expect(requestConfig.headers.Authorization).toBe('Bearer header.payload.signature');
  });
});
