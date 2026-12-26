import { api } from '../api.js';
import { emptyState, html, options } from '../ui.js';
import { accountName } from '../format.js';
import { transactionTable } from './shared.js';

const PAGE_SIZE = 12;
const TYPES = [['', 'All types'], ['DEPOSIT', 'Deposits'], ['WITHDRAWAL', 'Withdrawals'],
    ['TRANSFER_IN', 'Incoming transfers'], ['TRANSFER_OUT', 'Outgoing transfers']];

export async function transactionsView(page, { params }) {
    const accounts = await api.get('/api/accounts');
    const filter = { account: params.get('account') ?? '', type: '', page: 0 };

    page.innerHTML = html`
        <header class="page-header">
            <h1>Transactions</h1>
            <div class="filters">
                <select name="account" aria-label="Account">${options([['', 'All accounts'],
                    ...accounts.map(account => [account.accountNumber, accountName(account)])], filter.account)}</select>
                <select name="type" aria-label="Type">${options(TYPES)}</select>
            </div>
        </header>
        <section class="card" id="results"></section>`;
    const results = page.querySelector('#results');
    let requestCount = 0;

    async function load() {
        const current = ++requestCount;
        const query = new URLSearchParams({ page: filter.page, size: PAGE_SIZE });
        if (filter.account) query.set('accountNumber', filter.account);
        if (filter.type) query.set('type', filter.type);
        const history = await api.get(`/api/transactions?${query}`);
        if (current !== requestCount) return;

        if (history.totalElements === 0) {
            results.innerHTML = emptyState('No transactions found', 'Deposits, withdrawals and transfers appear here.');
            return;
        }
        const first = history.page * history.size + 1;
        results.innerHTML = html`
            ${transactionTable(history.content, { showBalance: true })}
            <footer class="pagination">
                <span>${first}–${first + history.content.length - 1} of ${history.totalElements}</span>
                <div class="button-row">
                    <button class="button" type="button" data-step="-1" ${history.page === 0 && 'disabled'}>Previous</button>
                    <button class="button" type="button" data-step="1" ${history.page + 1 >= history.totalPages && 'disabled'}>Next</button>
                </div>
            </footer>`;
        const buttons = [...results.querySelectorAll('[data-step]')];
        buttons.forEach(button => button.addEventListener('click', async () => {
            const step = button.dataset.step;
            buttons.forEach(item => { item.disabled = true; });
            filter.page = history.page + Number(step);
            await reload();
            // The buttons were replaced, so give keyboard users their place back.
            (results.querySelector(`[data-step="${step}"]:enabled`)
                ?? results.querySelector('[data-step]:enabled'))?.focus();
        }));
    }

    function reload() {
        return load().catch(error => {
            results.innerHTML = emptyState('Transactions could not be loaded', error.message);
        });
    }

    page.querySelectorAll('.filters select').forEach(select => select.addEventListener('change', () => {
        filter[select.name] = select.value;
        filter.page = 0;
        reload();
    }));
    await load();
}
