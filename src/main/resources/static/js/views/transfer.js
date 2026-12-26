import { api, ApiError } from '../api.js';
import { amountField, bindForm, confirmAction, emptyState, html, options, parseAmount, toast } from '../ui.js';
import { accountName, accountNumber, money } from '../format.js';
import { categoryOptions, EXPENSE_CATEGORIES } from './shared.js';

export async function transferView(page, { params }) {
    const accounts = await api.get('/api/accounts');
    const active = accounts.filter(account => account.status === 'ACTIVE');
    const header = html`<header class="page-header"><h1>Transfer money</h1></header>`;

    if (active.length === 0) {
        page.innerHTML = html`${header}<section class="card">${emptyState('No account to send from',
            'Open an account and make a deposit first.',
            html`<a class="button primary" href="#accounts">Go to accounts</a>`)}</section>`;
        return;
    }

    const accountOptions = list => options(list.map(account =>
        [account.accountNumber, `${accountName(account)} · ${money(account.balance)}`]), params.get('from'));

    page.innerHTML = html`${header}
        <section class="card narrow-card">
            <form class="form" novalidate>
                <p class="form-error" role="alert" hidden></p>
                <label class="field">
                    <span>From</span>
                    <select name="fromAccountNumber">${accountOptions(active)}</select>
                </label>
                <fieldset class="segments">
                    <legend>To</legend>
                    <label><input type="radio" name="target" value="other" checked><span>Another customer</span></label>
                    <label><input type="radio" name="target" value="own" ${active.length < 2 && 'disabled'}><span>My own account</span></label>
                </fieldset>
                <div class="only-other form">
                    <label class="field">
                        <span>Account number</span>
                        <input name="toAccountNumber" inputmode="numeric" autocomplete="off" placeholder="10 digits" maxlength="14">
                        <small id="recipient" aria-live="polite">Demo: try 2093 847 561</small>
                    </label>
                    <label class="field">
                        <span>Category</span>
                        <select name="category">${categoryOptions(EXPENSE_CATEGORIES, 'OTHER_EXPENSE')}</select>
                    </label>
                </div>
                <label class="field only-own" hidden>
                    <span>Own account</span>
                    <select name="ownAccountNumber"></select>
                </label>
                ${amountField}
                <label class="field">
                    <span>Description <small>optional, the recipient can see it</small></span>
                    <input name="description" maxlength="140" autocomplete="off">
                </label>
                <button class="button primary" type="submit">Review transfer</button>
            </form>
        </section>`;

    const form = page.querySelector('form');
    const { fromAccountNumber: from, toAccountNumber: to, ownAccountNumber: own } = form.elements;
    const recipientNote = page.querySelector('#recipient');
    const digits = text => text.replace(/\s/g, '');

    function updateTarget() {
        const toOwn = form.elements.target.value === 'own';
        page.querySelector('.only-other').hidden = toOwn;
        page.querySelector('.only-own').hidden = !toOwn;
        const previous = own.value;
        own.innerHTML = html`${options(active.filter(account => account.accountNumber !== from.value)
            .map(account => [account.accountNumber, accountName(account)]), previous)}`;
    }

    async function findRecipient(number) {
        if (!/^\d{10}$/.test(number)) {
            throw new ApiError(400, 'Invalid number', { toAccountNumber: 'Account numbers have exactly 10 digits' });
        }
        try {
            return await api.get(`/api/accounts/${number}/recipient`);
        } catch (error) {
            if (error.status === 404) throw new ApiError(404, error.message, { toAccountNumber: error.message });
            throw error;
        }
    }

    // Shows the recipient's name as soon as the number is complete.
    to.addEventListener('input', async () => {
        const number = digits(to.value);
        recipientNote.textContent = '';
        if (number.length !== 10) return;
        const found = await findRecipient(number).catch(() => null);
        if (digits(to.value) === number) {
            recipientNote.textContent = found ? `Recipient: ${found.displayName}` : 'No account with this number';
        }
    });
    from.addEventListener('change', updateTarget);
    form.querySelectorAll('[name=target]').forEach(radio => radio.addEventListener('change', updateTarget));
    updateTarget();

    bindForm(form, async data => {
        const toOwn = data.target === 'own';
        const amount = parseAmount(data.amount);
        const number = toOwn ? data.ownAccountNumber : digits(data.toAccountNumber);
        const source = active.find(account => account.accountNumber === data.fromAccountNumber);
        if (Number(amount) > source.balance) {
            throw new ApiError(422, 'Insufficient funds',
                { amount: `Insufficient funds. Available: ${money(source.balance)}` });
        }
        const recipientName = toOwn
            ? accountName(active.find(account => account.accountNumber === number))
            : (await findRecipient(number)).displayName;

        confirmAction({
            title: `Send ${money(amount)}?`,
            details: html`<dl class="details">
                <div><dt>From</dt><dd>${accountName(source)}</dd></div>
                <div><dt>To</dt><dd>${recipientName}</dd></div>
                <div><dt>Account number</dt><dd>${accountNumber(number)}</dd></div>
                ${data.description.trim() && html`<div><dt>Description</dt><dd>${data.description}</dd></div>`}
            </dl>`,
            confirmLabel: 'Send money',
            action: async () => {
                await api.post('/api/transfers', {
                    fromAccountNumber: data.fromAccountNumber,
                    toAccountNumber: number,
                    amount,
                    category: toOwn ? 'OWN_TRANSFER' : data.category,
                    description: data.description,
                });
                toast(`${money(amount)} sent to ${recipientName}`);
                location.hash = '#transactions';
            },
        });
    });
}
