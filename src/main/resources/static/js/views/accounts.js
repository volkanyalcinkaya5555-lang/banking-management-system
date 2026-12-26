import { api } from '../api.js';
import { emptyState, html, icon } from '../ui.js';
import { accountNumber, date, label, money } from '../format.js';
import { openAccountDialog, openCashDialog } from './shared.js';

export async function accountsView(page, { refresh }) {
    const accounts = await api.get('/api/accounts');

    page.innerHTML = html`
        <header class="page-header">
            <h1>Accounts</h1>
            <button class="button primary" type="button" id="open-account">${icon('plus')}Open account</button>
        </header>
        ${accounts.length === 0
            ? html`<section class="card">${emptyState('No accounts yet', 'Open a checking or savings account to get started.')}</section>`
            : html`<div class="account-cards">${accounts.map(account => html`
                <section class="card account-card">
                    <div class="card-header">
                        <h2>${label(account.type)}</h2>
                        <span class="badge ${account.status.toLowerCase()}">${label(account.status)}</span>
                    </div>
                    <p class="figure">${money(account.balance)}</p>
                    <dl class="details">
                        <div><dt>Account number</dt><dd>${accountNumber(account.accountNumber)}</dd></div>
                        <div><dt>Opened</dt><dd>${date(account.createdAt)}</dd></div>
                    </dl>
                    ${account.status === 'FROZEN'
                        ? html`<p class="muted">This account is frozen. Please contact support.</p>`
                        : html`<div class="button-row">
                            <button class="button" type="button" data-cash="deposit" data-account="${account.accountNumber}">Deposit</button>
                            <button class="button" type="button" data-cash="withdraw" data-account="${account.accountNumber}">Withdraw</button>
                            <a class="button" href="#transfer?from=${account.accountNumber}">Transfer</a>
                        </div>`}
                </section>`)}</div>`}`;

    page.querySelector('#open-account').addEventListener('click', () => openAccountDialog(refresh));
    page.querySelectorAll('[data-cash]').forEach(button => button.addEventListener('click', () =>
        openCashDialog(button.dataset.cash, accounts, refresh, button.dataset.account)));
}
