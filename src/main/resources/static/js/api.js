/** Thin wrapper around fetch: JSON in, JSON out, CSRF header and one error type. */

export class ApiError extends Error {
    constructor(status, detail, fieldErrors = {}) {
        super(detail);
        this.status = status;
        this.fieldErrors = fieldErrors;
    }
}

function csrfToken() {
    const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
    return match ? decodeURIComponent(match[1]) : '';
}

async function send(method, path, body) {
    const headers = { Accept: 'application/json' };
    if (method !== 'GET') headers['X-XSRF-TOKEN'] = csrfToken();
    if (body && !(body instanceof URLSearchParams)) {
        headers['Content-Type'] = 'application/json';
        body = JSON.stringify(body);
    }

    let response;
    try {
        response = await fetch(path, { method, headers, body });
    } catch {
        // The request may have arrived even though the answer did not, so never suggest repeating a payment.
        const uncertain = method !== 'GET' && !path.startsWith('/api/auth/');
        throw new ApiError(0, uncertain
            ? 'We could not confirm this request. Check your transactions before trying again.'
            : 'The server cannot be reached. Please try again.');
    }

    const isJson = (response.headers.get('Content-Type') ?? '').includes('json');
    const data = isJson ? await response.json() : null;
    if (!response.ok) {
        if (response.status === 401 && path !== '/api/auth/login') dispatchEvent(new Event('session-ended'));
        // Signing out in another tab also removes the CSRF token. This check tells that apart from a real 403.
        if (response.status === 403 && method !== 'GET') await send('GET', '/api/auth/me');
        throw new ApiError(response.status, data?.detail ?? 'Something went wrong. Please try again.', data?.errors);
    }
    return data;
}

export const api = {
    get: path => send('GET', path),
    post: (path, body) => send('POST', path, body),
    patch: (path, body) => send('PATCH', path, body),
    login: (email, password) => send('POST', '/api/auth/login', new URLSearchParams({ email, password })),
    logout: () => send('POST', '/api/auth/logout'),
};
