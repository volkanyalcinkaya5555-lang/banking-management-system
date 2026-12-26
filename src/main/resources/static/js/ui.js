import { ApiError } from './api.js';

/* ---------- Safe HTML templates ---------- */

class SafeHtml {
    constructor(value) {
        this.value = value;
    }

    toString() {
        return this.value;
    }
}

const ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };

function toHtml(value) {
    if (value instanceof SafeHtml) return value.value;
    if (Array.isArray(value)) return value.map(toHtml).join('');
    if (value === null || value === undefined || value === false) return '';
    return String(value).replace(/[&<>"']/g, character => ESCAPES[character]);
}

/** Template tag that escapes every inserted value, so user input can never become markup. */
export function html(strings, ...values) {
    return new SafeHtml(strings.reduce((result, part, i) => result + toHtml(values[i - 1]) + part));
}

/* ---------- Icons ---------- */

const ICONS = {
    overview: 'M4 11 12 4l8 7v9h-5v-6H9v6H4z',
    accounts: 'M3 7h18v12H3zM3 11h18M7 15h3',
    transfer: 'M4 8h15l-4-4M20 16H5l4 4',
    history: 'M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01',
    insights: 'M5 20v-7M12 20V5M19 20v-10',
    admin: 'M12 3 5 6v5c0 5 3 8 7 10 4-2 7-5 7-10V6z',
    logout: 'M14 4h5v16h-5M10 8l-4 4 4 4M6 12h9',
    deposit: 'M12 4v12M7 11l5 5 5-5M5 20h14',
    withdraw: 'M12 16V4M7 9l5-5 5 5M5 20h14',
    plus: 'M12 5v14M5 12h14',
};

export const icon = name => html`<svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="${ICONS[name]}"/></svg>`;

/* ---------- Feedback ---------- */

let toastTimer;

export function toast(message) {
    const element = document.getElementById('toast');
    element.textContent = message;
    element.classList.add('visible');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => element.classList.remove('visible'), 4000);
}

export const emptyState = (title, text, action = '') =>
    html`<div class="empty"><strong>${title}</strong><p>${text}</p>${action}</div>`;

/* ---------- Dialogs ---------- */

/** Opens the shared dialog with the given content and returns it for further setup. */
export function openDialog(content) {
    const dialog = document.getElementById('dialog');
    dialog.innerHTML = content;
    dialog.querySelectorAll('[data-close]').forEach(button =>
        button.addEventListener('click', () => dialog.close()));
    dialog.showModal();
    return dialog;
}

/** Asks for confirmation. The dialog stays open and shows the problem when the action fails. */
export function confirmAction({ title, text, details = '', confirmLabel, action }) {
    const dialog = openDialog(html`
        <form class="form">
            <h2>${title}</h2>
            ${text && html`<p class="muted">${text}</p>`}
            ${details}
            <p class="form-error" role="alert" hidden></p>
            <div class="button-row end">
                <button type="button" class="button" data-close>Cancel</button>
                <button type="submit" class="button primary">${confirmLabel}</button>
            </div>
        </form>`);
    bindForm(dialog.querySelector('form'), async () => {
        await action();
        dialog.close();
    });
}

/* ---------- Forms ---------- */

function showFieldError(form, name, message) {
    const input = form.elements[name];
    if (!input) return false;
    const field = input.closest('.field');
    const error = document.createElement('em');
    error.className = 'field-error';
    error.id = `${name}-error`;
    error.textContent = message;
    field.append(error);
    field.classList.add('invalid');
    input.setAttribute('aria-invalid', 'true');
    input.setAttribute('aria-describedby', error.id);
    return true;
}

function clearErrors(form) {
    form.querySelectorAll('.field-error').forEach(error => error.remove());
    form.querySelectorAll('.invalid').forEach(field => field.classList.remove('invalid'));
    form.querySelectorAll('[aria-invalid]').forEach(input => {
        input.removeAttribute('aria-invalid');
        input.removeAttribute('aria-describedby');
    });
    form.querySelector('.form-error').hidden = true;
}

/** Handles submit: blocks double clicks, clears old errors and shows new ones next to their fields. */
export function bindForm(form, onSubmit) {
    form.addEventListener('submit', async event => {
        event.preventDefault();
        const button = form.querySelector('[type=submit]');
        if (button.disabled) return;
        clearErrors(form);
        button.disabled = true;
        try {
            await onSubmit(Object.fromEntries(new FormData(form)));
        } catch (error) {
            if (!(error instanceof ApiError)) throw error;
            const shown = Object.entries(error.fieldErrors)
                .filter(([name, message]) => showFieldError(form, name, message));
            if (shown.length === 0) {
                const summary = form.querySelector('.form-error');
                summary.textContent = error.message;
                summary.hidden = false;
            } else {
                form.querySelector('[aria-invalid]').focus();
            }
        } finally {
            button.disabled = false;
        }
    });
}

/** Checks an amount in the browser. It stays a string, so no precision is lost on the way to the server. */
export function parseAmount(text) {
    const amount = text.trim();
    if (!/^\d+(\.\d{1,2})?$/.test(amount) || Number(amount) === 0) {
        throw new ApiError(400, 'Invalid amount', { amount: 'Enter an amount such as 250 or 49.90' });
    }
    return amount;
}

export const amountField = html`
    <label class="field">
        <span>Amount (USD)</span>
        <input name="amount" inputmode="decimal" autocomplete="off" placeholder="0.00" maxlength="9">
    </label>`;

export const options = (items, selected) => items.map(([value, text]) =>
    html`<option value="${value}" ${value === selected && 'selected'}>${text}</option>`);
