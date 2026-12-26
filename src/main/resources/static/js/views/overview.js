import { api } from '../api.js';
import { cashFlowChart } from '../charts.js';
import { emptyState, html, icon } from '../ui.js';
import { label, lastFour, money } from '../format.js';
import { openAccountDialog, openCashDialog, transactionTable } from './shared.js';

function balanceFigure(total) {
    const [whole, cents] = money(total).split('.');
    return html`<p class="hero-figure">${whole}<span>.${cents}</span></p>`;
}

export async function overviewView(page, { user, refresh }) {
    const [accounts, cashFlow, history] = await Promise.all([
        api.get('/api/accounts'),
        api.get('/api/analytics/cash-flow?months=6'),
        api.get('/api/transactions?size=6'),
    ]);
    const firstName = user.fullName.split(' ')[0];

    if (accounts.length === 0) {
        page.innerHTML = html`
            <header class="page-header"><h1>Welcome, ${firstName}</h1></header>
            <section class="card">${emptyState('Open your first account',
                'You need an account before you can deposit or send money. It only takes a moment.',
                html`<button class="button primary" type="button" id="open-account">Open an account</button>`)}</section>`;
        page.querySelector('#open-account').addEventListener('click', () => openAccountDialog(refresh));
        return;
    }

    // Summed in cents, so the total is exact.
    const total = accounts.reduce((sum, account) => sum + Math.round(account.balance * 100), 0) / 100;
    const thisMonth = cashFlow.at(-1);
    const hasUsableAccount = accounts.some(account => account.status === 'ACTIVE');

    page.innerHTML = html`
        <header class="page-header">
            <h1>Welcome, ${firstName}</h1>
            <div class="button-row">
                <a class="button primary" href="#transfer">${icon('transfer')}Transfer</a>
                <button class="button" type="button" data-cash="deposit" ${!hasUsableAccount && 'disabled'}>${icon('deposit')}Deposit</button>
                <button class="button" type="button" data-cash="withdraw" ${!hasUsableAccount && 'disabled'}>${icon('withdraw')}Withdraw</button>
            </div>
        </header>
        <div class="overview-grid">
            <section class="card balance-card">
                <h2>Total balance</h2>
                ${balanceFigure(total)}
                <dl>
                    <div><dt>Income this month</dt><dd>${money(thisMonth.income)}</dd></div>
                    <div><dt>Spending this month</dt><dd>${money(thisMonth.expenses)}</dd></div>
                </dl>
            </section>
            <section class="card">
                <div class="card-header"><h2>Accounts</h2><a href="#accounts">Manage</a></div>
                <ul class="account-list">${accounts.map(account => html`
                    <li>
                        <a href="#transactions?account=${account.accountNumber}">
                            <span><strong>${label(account.type)}</strong>
                                <small>${lastFour(account.accountNumber)}${account.status === 'FROZEN' && ' · Frozen'}</small></span>
                            <b>${money(account.balance)}</b>
                        </a>
                    </li>`)}</ul>
            </section>
            <section class="card">
                <div class="card-header"><h2>Income and spending</h2><a href="#insights">Insights</a></div>
                <div id="cash-flow"></div>
            </section>
            <section class="card">
                <div class="card-header"><h2>Recent transactions</h2><a href="#transactions">View all</a></div>
                ${history.content.length > 0
                    ? transactionTable(history.content)
                    : emptyState('No transactions yet', 'Make a deposit to see your first one here.')}
            </section>
        </div>`;

    cashFlowChart(page.querySelector('#cash-flow'), cashFlow);
    page.querySelectorAll('[data-cash]').forEach(button =>
        button.addEventListener('click', () => openCashDialog(button.dataset.cash, accounts, refresh)));
}
