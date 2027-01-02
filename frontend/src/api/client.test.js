import { afterEach, expect, test, vi } from 'vitest';
import { api } from './client';

afterEach(() => vi.unstubAllGlobals());

function stub(response) {
    const fetch = vi.fn().mockResolvedValue(response);
    vi.stubGlobal('fetch', fetch);
    vi.stubGlobal('document', { cookie: 'XSRF-TOKEN=abc' });
    vi.stubGlobal('window', new EventTarget());
    return fetch;
}

test('um POST envia o token CSRF', async () => {
    const fetch = stub(new Response(null, { status: 204 }));
    await api('/auth/logout', { method: 'POST' });
    expect(fetch.mock.calls[0][0]).toBe('/api/auth/logout');
    expect(fetch.mock.calls[0][1].headers['X-XSRF-TOKEN']).toBe('abc');
});

test('um erro traz o status, a mensagem e avisa no 401', async () => {
    stub(new Response('{"message":"Please log in."}', { status: 401 }));
    const onUnauthorized = vi.fn();
    window.addEventListener('api:unauthorized', onUnauthorized);
    await expect(api('/auth/me')).rejects.toMatchObject({ status: 401, message: 'Please log in.' });
    expect(onUnauthorized).toHaveBeenCalled();
});

test('um ficheiro segue tal como está, sem ser convertido em JSON', async () => {
    const fetch = stub(new Response(null, { status: 204 }));
    const form = new FormData();
    form.append('file', new Blob(['x']), 'x.png');
    await api('/projects/1/images', { method: 'POST', body: form });
    expect(fetch.mock.calls[0][1].body).toBe(form);
    // The browser adds the multipart boundary itself.
    expect(fetch.mock.calls[0][1].headers['Content-Type']).toBeUndefined();
});
