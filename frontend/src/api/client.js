function csrfToken() {
    const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
    return match ? decodeURIComponent(match[1]) : null;
}

export async function api(path, { method = 'GET', body } = {}) {
    // The server sets the CSRF cookie on any response, so fetch one before the first write.
    if (method !== 'GET' && !csrfToken()) {
        await fetch('/api/projects', { credentials: 'same-origin' });
    }

    const headers = {};
    // A file upload goes as it is; the browser sets its Content-Type.
    const isForm = body instanceof FormData;
    if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json';
    if (method !== 'GET') headers['X-XSRF-TOKEN'] = csrfToken() ?? '';

    const response = await fetch(`/api${path}`, {
        method,
        headers,
        credentials: 'same-origin',
        body: body === undefined || isForm ? body : JSON.stringify(body)
    });
    const text = await response.text();
    let data;
    try {
        data = text ? JSON.parse(text) : null;
    } catch {
        data = null;
    }

    if (!response.ok) {
        if (response.status === 401) window.dispatchEvent(new Event('api:unauthorized'));
        const error = new Error(data?.message || 'Request failed.');
        error.status = response.status;
        throw error;
    }
    return data;
}
