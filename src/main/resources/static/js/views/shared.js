import { api } from '../api.js';
import { amountField, bindForm, html, openDialog, options, parseAmount, toast } from '../ui.js';
import { accountName, date, isIncoming, label, lastFour, money, signedMoney, time } from '../format.js';

export const EXPENSE_CATEGORIES = ['GROCERIES', 'HOUSING', 'UTILITIES', 'TRANSPORT', 'DINING', 'SHOPPING',
    'ENTERTAINMENT', 'HEALTH', 'OTHER_EXPENSE'];
const INCOME_CATEGORIES = ['SALARY', 'OTHER_INCOME'];

export const categoryOptions = (categories, selected) =>
    options(categories.map(category => [category, label(category)]), selected);

function describe(transaction) {
    const incoming = isIncoming(transaction);
    if (transaction.counterpartyName) {
        return {
            title: transaction.category === 'OWN_TRANSFER'
                ? `${incoming ? 'From' : 'To'} own account ${lastFour(transaction.counterpartyAccountNumber)}`
                : `${incoming ? 'From' : 'To'} ${transaction.counterpartyName}`,
            note: transaction.description ?? label(transaction.category),
        };
    }
    return { title: transaction.description ?? label(transaction.type), note: label(transaction.category) };
}

/** Transactions as a table. Small screens show only the first and the last column. */
export function transactionTable(transactions, { showBalance = false } = {}) {
    return html`
        <table class="transactions">
            <thead><tr>
                <th>Description</th><th class="wide">Account</th><th class="wide">Date</th>
                <th class="number">Amount</th>${showBalance && html`<th class="number wide">Balance</th>`}
            </tr></thead>
            <tbody>${transactions.map(transaction => {
                const { title, note } = describe(transaction);
                return html`<tr>
                    <td class="main"><strong>${title}</strong>
                        <small><span class="narrow">${date(transaction.createdAt)} · </span>${note}</small></td>
                    <td class="wide">${lastFour(transaction.accountNumber)}</td>
                    <td class="wide">${date(transaction.createdAt)} <small>${time(transaction.createdAt)}</small></td>
                    <td class="number amount ${isIncoming(transaction) && 'incoming'}">${signedMoney(transaction)}</td>
                    ${showBalance && html`<td class="number wide">${money(transaction.balanceAfter)}</td>`}
                </tr>`;
            })}</tbody>
        </table>`;
}

/** Deposit and withdrawal share one dialog; only the wording, categories and endpoint differ. */
export function openCashDialog(kind, accounts, onDone, selectedNumber) {
    const depositing = kind === 'deposit';
    const usable = accounts.filter(account => account.status === 'ACTIVE');
    const dialog = openDialog(html`
        <form class="form" novalidate>
            <h2>${depositing ? 'Deposit money' : 'Withdraw money'}</h2>
            <p class="form-error" role="alert" hidden></p>
            <label class="field">
                <span>Account</span>
                <select name="account">${options(usable.map(account =>
                    [account.accountNumber, `${accountName(account)} · ${money(account.balance)}`]), selectedNumber)}</select>
            </label>
            ${amountField}
            <label class="field">
                <span>Category</span>
                <select name="category">${categoryOptions(depositing ? INCOME_CATEGORIES : EXPENSE_CATEGORIES)}</select>
            </label>
            <label class="field">
                <span>Description <small>optional</small></span>
                <input name="description" maxlength="140" autocomplete="off">
            </label>
            <div class="button-row end">
                <button type="button" class="button" data-close>Cancel</button>
                <button type="submit" class="button primary">${depositing ? 'Deposit' : 'Withdraw'}</button>
            </div>
        </form>`);
    dialog.querySelector('[name=amount]').focus();

    bindForm(dialog.querySelector('form'), async data => {
        const amount = parseAmount(data.amount);
        const path = `/api/accounts/${data.account}/${depositing ? 'deposits' : 'withdrawals'}`;
        await api.post(path, { amount, category: data.category, description: data.description });
        dialog.close();
        toast(`${money(amount)} ${depositing ? 'deposited' : 'withdrawn'}`);
        onDone();
    });
}

export function openAccountDialog(onDone) {
    const dialog = openDialog(html`
        <form class="form">
            <h2>Open an account</h2>
            <p class="muted">It is free, starts at $0.00 and is ready right away.</p>
            <p class="form-error" role="alert" hidden></p>
            <fieldset class="choices">
                <legend>Account type</legend>
                <label><input type="radio" name="type" value="CHECKING" checked>
                    <span><strong>Checking</strong><small>For everyday payments and your salary</small></span></label>
                <label><input type="radio" name="type" value="SAVINGS">
                    <span><strong>Savings</strong><small>To keep money you do not need today apart</small></span></label>
            </fieldset>
            <div class="button-row end">
                <button type="button" class="button" data-close>Cancel</button>
                <button type="submit" class="button primary">Open account</button>
            </div>
        </form>`);
    bindForm(dialog.querySelector('form'), async data => {
        const account = await api.post('/api/accounts', data);
        dialog.close();
        toast(`${accountName(account)} is open`);
        onDone();
    });
}
