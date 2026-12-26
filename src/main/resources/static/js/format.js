const moneyFormat = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });
const dateFormat = new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
const timeFormat = new Intl.DateTimeFormat('en-US', { hour: 'numeric', minute: '2-digit' });

export const money = value => moneyFormat.format(value);
export const date = value => dateFormat.format(new Date(value));
export const time = value => timeFormat.format(new Date(value));

/** Formats a "2026-05" month from the API. */
export function month(value, style = 'long') {
    const [year, monthNumber] = value.split('-').map(Number);
    const options = style === 'short' ? { month: 'short' } : { month: 'long', year: 'numeric' };
    return new Intl.DateTimeFormat('en-US', options).format(new Date(year, monthNumber - 1, 1));
}

export const accountNumber = value => `${value.slice(0, 4)} ${value.slice(4, 7)} ${value.slice(7)}`;
export const lastFour = value => `•• ${value.slice(-4)}`;

/** Turns an enum constant such as OTHER_EXPENSE into "Other expense". */
export function label(constant) {
    const text = constant.replaceAll('_', ' ').toLowerCase();
    return text.charAt(0).toUpperCase() + text.slice(1);
}

export const accountName = account => `${label(account.type)} ${lastFour(account.accountNumber)}`;

export const isIncoming = transaction => ['DEPOSIT', 'TRANSFER_IN'].includes(transaction.type);

export const signedMoney = transaction =>
    (isIncoming(transaction) ? '+' : '\u2212') + money(transaction.amount);
