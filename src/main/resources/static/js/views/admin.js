import { api } from '../api.js';
import { confirmAction, html, toast } from '../ui.js';
import { accountNumber, date, label, money, signedMoney, time } from '../format.js';

const badge = (text, kind) => html`<span class="badge ${kind}">${text}</span>`;

const userRow = user => html`
    <tr>
        <td class="main"><strong>${user.fullName}</strong><small>${user.email}</small></td>
        <td class="wide">${label(user.role)}</td>
        <td class="wide">${date(user.createdAt)}</td>
        <td>${user.enabled ? badge('Active', 'active') : badge('Disabled', 'frozen')}</td>
        <td class="number">${user.role !== 'ADMIN' && html`
            <button class="button small" type="button" data-user="${user.id}">${user.enabled ? 'Disable' : 'Enable'}</button>`}</td>
    </tr>`;

const accountRow = account => html`
    <tr>
        <td class="main"><strong>${account.ownerName}</strong><small>${accountNumber(account.accountNumber)}</small></td>
        <td class="wide">${label(account.type)}</td>
        <td class="number wide">${money(account.balance)}</td>
        <td>${badge(label(account.status), account.status.toLowerCase())}</td>
        <td class="number">
            <button class="button small" type="button" data-account="${account.accountNumber}">${account.status === 'ACTIVE' ? 'Freeze' : 'Unfreeze'}</button></td>
    </tr>`;

const transactionRow = transaction => html`
    <tr>
        <td class="main"><strong>${transaction.customerName}</strong><small>${label(transaction.type)}</small></td>
        <td class="wide">${accountNumber(transaction.accountNumber)}</td>
        <td class="wide">${date(transaction.createdAt)} <small>${time(transaction.createdAt)}</small></td>
        <td class="number amount">${signedMoney(transaction)}</td>
    </tr>`;

export async function adminView(page, { refresh }) {
    const [overview, users, accounts, transactions] = await Promise.all([
        api.get('/api/admin/overview'),
        api.get('/api/admin/users'),
        api.get('/api/admin/accounts'),
        api.get('/api/admin/transactions'),
    ]);

    page.innerHTML = html`
        <header class="page-header"><h1>Administration</h1></header>
        <section class="card">
            <dl class="stats">
                <div><dt>Money held</dt><dd>${money(overview.totalDeposits)}</dd></div>
                <div><dt>Customers</dt><dd>${overview.customers}</dd></div>
                <div><dt>Accounts</dt><dd>${overview.accounts}</dd></div>
                <div><dt>Transactions</dt><dd>${overview.transactions.toLocaleString('en-US')}</dd></div>
            </dl>
        </section>
        <section class="card">
            <h2>Users</h2>
            <table>
                <thead><tr><th>Name</th><th class="wide">Role</th><th class="wide">Joined</th><th>Status</th><th></th></tr></thead>
                <tbody>${users.map(userRow)}</tbody>
            </table>
        </section>
        <section class="card">
            <h2>Accounts</h2>
            <table>
                <thead><tr><th>Owner</th><th class="wide">Type</th><th class="number wide">Balance</th><th>Status</th><th></th></tr></thead>
                <tbody>${accounts.map(accountRow)}</tbody>
            </table>
        </section>
        <section class="card">
            <h2>Latest transactions</h2>
            <table>
                <thead><tr><th>Customer</th><th class="wide">Account</th><th class="wide">Date</th><th class="number">Amount</th></tr></thead>
                <tbody>${transactions.map(transactionRow)}</tbody>
            </table>
        </section>`;

    page.querySelectorAll('[data-user]').forEach(button => button.addEventListener('click', () => {
        const user = users.find(item => item.id === Number(button.dataset.user));
        confirmAction({
            title: `${user.enabled ? 'Disable' : 'Enable'} ${user.fullName}?`,
            text: user.enabled
                ? 'They are signed out immediately and cannot sign in until you enable them again.'
                : 'They will be able to sign in again.',
            confirmLabel: user.enabled ? 'Disable user' : 'Enable user',
            action: async () => {
                await api.patch(`/api/admin/users/${user.id}`, { enabled: !user.enabled });
                toast(`${user.fullName} is now ${user.enabled ? 'disabled' : 'enabled'}`);
                refresh();
            },
        });
    }));

    page.querySelectorAll('[data-account]').forEach(button => button.addEventListener('click', () => {
        const account = accounts.find(item => item.accountNumber === button.dataset.account);
        const freezing = account.status === 'ACTIVE';
        confirmAction({
            title: `${freezing ? 'Freeze' : 'Unfreeze'} this account?`,
            text: freezing
                ? `No money can enter or leave ${account.ownerName}'s account until you unfreeze it.`
                : `${account.ownerName} will be able to use the account again.`,
            confirmLabel: freezing ? 'Freeze account' : 'Unfreeze account',
            action: async () => {
                await api.patch(`/api/admin/accounts/${account.accountNumber}`, { status: freezing ? 'FROZEN' : 'ACTIVE' });
                toast(`Account ${freezing ? 'frozen' : 'unfrozen'}`);
                refresh();
            },
        });
    }));
}
