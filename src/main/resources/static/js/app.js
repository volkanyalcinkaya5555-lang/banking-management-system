import { api, ApiError } from './api.js';
import { emptyState, html, icon } from './ui.js';
import { overviewView } from './views/overview.js';
import { accountsView } from './views/accounts.js';
import { transferView } from './views/transfer.js';
import { transactionsView } from './views/transactions.js';
import { insightsView } from './views/insights.js';
import { adminView } from './views/admin.js';

/** Every view is an async function that loads its data and fills the given element. */
const CUSTOMER_ROUTES = {
    overview: { title: 'Overview', icon: 'overview', view: overviewView },
    accounts: { title: 'Accounts', icon: 'accounts', view: accountsView },
    transfer: { title: 'Transfer', icon: 'transfer', view: transferView },
    transactions: { title: 'Transactions', icon: 'history', view: transactionsView },
    insights: { title: 'Insights', icon: 'insights', view: insightsView },
};
const ADMIN_ROUTES = {
    admin: { title: 'Administration', icon: 'admin', view: adminView },
};

const container = document.getElementById('view');
const navigation = document.getElementById('navigation');
let user;
let routes;
let renderCount = 0;

function leave(expired) {
    localStorage.removeItem('signed-in');
    location.replace(expired ? '/?expired' : '/');
}

async function render() {
    const [name, query] = location.hash.slice(1).split('?');
    const key = routes[name] ? name : Object.keys(routes)[0];
    const route = routes[key];
    const current = ++renderCount;

    document.title = `${route.title} · Aldervale Bank`;
    navigation.querySelectorAll('a').forEach(link => {
        if (link.dataset.route === key) link.setAttribute('aria-current', 'page');
        else link.removeAttribute('aria-current');
    });

    // Built off-screen: a slow response can never overwrite a page the user has opened since.
    const page = document.createElement('div');
    page.className = `page page-${key}`;
    container.setAttribute('aria-busy', 'true');
    try {
        await route.view(page, { user, params: new URLSearchParams(query), refresh: render });
    } catch (error) {
        if (error.status === 401) return;
        if (!(error instanceof ApiError)) console.error(error);
        page.innerHTML = emptyState('This page could not be loaded', error.message,
            html`<button class="button" type="button" data-retry>Try again</button>`);
        page.querySelector('[data-retry]').addEventListener('click', render);
    }
    if (current !== renderCount) return;
    container.replaceChildren(page);
    container.removeAttribute('aria-busy');
}

async function start() {
    try {
        user = await api.get('/api/auth/me');
    } catch (error) {
        if (error.status === 401) return leave(false);
        container.innerHTML = emptyState('The bank cannot be reached', error.message);
        return;
    }
    routes = user.role === 'ADMIN' ? ADMIN_ROUTES : CUSTOMER_ROUTES;

    document.getElementById('profile-name').textContent = user.fullName;
    document.getElementById('profile-email').textContent = user.email;
    navigation.innerHTML = html`${Object.entries(routes).map(([key, route]) =>
        html`<a href="#${key}" data-route="${key}">${icon(route.icon)}<span>${route.title}</span></a>`)}`;

    const logout = document.getElementById('logout');
    logout.innerHTML = icon('logout');
    logout.addEventListener('click', () => api.logout().finally(() => leave(false)));

    addEventListener('session-ended', () => leave(true));
    addEventListener('hashchange', async () => {
        document.getElementById('dialog').close();
        await render();
        scrollTo(0, 0);
        container.focus({ preventScroll: true });
    });
    await render();
}

start();
