import { api } from '../api.js';
import { cashFlowChart } from '../charts.js';
import { emptyState, html, options } from '../ui.js';
import { label, money, month } from '../format.js';

function comparison(summary, previousMonth) {
    const previous = summary.previousMonthExpenses;
    if (previous === 0) return `No spending in ${month(previousMonth)}`;
    const difference = summary.expenses - previous;
    if (difference === 0) return `Same as ${month(previousMonth)}`;
    return `${money(Math.abs(difference))} ${difference < 0 ? 'less' : 'more'} than ${month(previousMonth)}`;
}

function summaryCard(summary, previousMonth) {
    return html`
        <dl class="stats">
            <div><dt>Income</dt><dd>${money(summary.income)}</dd></div>
            <div><dt>Spending</dt><dd>${money(summary.expenses)}</dd><small>${comparison(summary, previousMonth)}</small></div>
            <div><dt>${summary.net < 0 ? 'Overspent' : 'Left over'}</dt><dd>${money(Math.abs(summary.net))}</dd></div>
        </dl>
        <h3>Spending by category</h3>
        ${summary.categories.length === 0
            ? emptyState('No spending this month', 'Withdrawals and outgoing transfers are grouped here.')
            : html`<ul class="category-bars">${summary.categories.map(item => html`
                <li>
                    <span>${label(item.category)}</span>
                    <svg height="12" aria-hidden="true"><rect class="track" width="100%" height="12" rx="4"/><rect class="fill" width="${item.amount / summary.categories[0].amount * 100}%" height="12" rx="4"/></svg>
                    <b>${money(item.amount)}</b><small>${item.share.toFixed(1)}%</small>
                </li>`)}</ul>`}`;
}

function monthBefore(value) {
    const [year, monthNumber] = value.split('-').map(Number);
    return monthNumber === 1 ? `${year - 1}-12` : `${year}-${String(monthNumber - 1).padStart(2, '0')}`;
}

export async function insightsView(page) {
    const cashFlow = await api.get('/api/analytics/cash-flow?months=6');
    const months = cashFlow.map(item => item.month).reverse();

    page.innerHTML = html`
        <header class="page-header">
            <h1>Insights</h1>
            <div class="filters"><select name="month" aria-label="Month">${options(months.map(value =>
                [value, month(value)]))}</select></div>
        </header>
        <section class="card"><h2 id="summary-title"></h2><div id="summary"></div></section>
        <section class="card">
            <div class="card-header"><h2>Income and spending, last six months</h2></div>
            <div id="cash-flow"></div>
            <p class="footnote">Transfers between your own accounts are not counted.</p>
        </section>`;

    const select = page.querySelector('select');
    async function load() {
        const value = select.value;
        const summary = await api.get(`/api/analytics/monthly-summary?month=${value}`);
        if (select.value !== value) return;
        page.querySelector('#summary-title').textContent = `${month(value)}${value === months[0] ? ' so far' : ''}`;
        page.querySelector('#summary').innerHTML = summaryCard(summary, monthBefore(value));
    }
    select.addEventListener('change', () => load().catch(error => {
        page.querySelector('#summary').innerHTML = emptyState('The summary could not be loaded', error.message);
    }));
    cashFlowChart(page.querySelector('#cash-flow'), cashFlow);
    await load();
}
