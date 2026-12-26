import { html } from './ui.js';
import { money, month } from './format.js';

const HEIGHT = 250;
const MARGIN = { top: 12, right: 4, bottom: 28, left: 52 };
const MAX_BAR_WIDTH = 22;
const SERIES = [
    { key: 'income', name: 'Income' },
    { key: 'expenses', name: 'Spending' },
];

const compact = new Intl.NumberFormat('en-US', { notation: 'compact' });

/** Rounds up to a friendly axis step: 1, 2, 2.5 or 5 times a power of ten. */
function axisStep(maximum, ticks) {
    const rough = maximum / ticks;
    const power = 10 ** Math.floor(Math.log10(rough));
    return [1, 2, 2.5, 5, 10].map(factor => factor * power).find(step => step >= rough);
}

/** Column with rounded top corners that stands flat on the baseline. */
function column(x, y, width, height) {
    const radius = Math.min(4, height, width / 2);
    return `M${x} ${y + height}V${y + radius}q0-${radius} ${radius}-${radius}h${width - 2 * radius}`
        + `q${radius} 0 ${radius} ${radius}V${y + height}z`;
}

function drawColumns(data, width) {
    const plotWidth = width - MARGIN.left - MARGIN.right;
    const plotHeight = HEIGHT - MARGIN.top - MARGIN.bottom;
    const baseline = MARGIN.top + plotHeight;
    const maximum = Math.max(100, ...data.flatMap(item => [item.income, item.expenses]));
    const step = axisStep(maximum, 4);
    const top = step * Math.ceil(maximum / step);
    const y = value => baseline - (value / top) * plotHeight;
    const band = plotWidth / data.length;
    const barWidth = Math.min(MAX_BAR_WIDTH, band / 3.2);

    const ticks = [];
    for (let value = 0; value <= top; value += step) ticks.push(value);

    return html`
        <svg width="${width}" height="${HEIGHT}" role="group" aria-label="Income and spending by month">
            ${ticks.map(value => html`
                <line class="${value === 0 ? 'axis' : 'grid'}" x1="${MARGIN.left}" x2="${width - MARGIN.right}" y1="${y(value)}" y2="${y(value)}"/>
                <text x="${MARGIN.left - 10}" y="${y(value) + 4}" text-anchor="end">$${top >= 10000 ? compact.format(value) : value.toLocaleString('en-US')}</text>`)}
            ${data.map((item, i) => {
                const center = MARGIN.left + band * (i + 0.5);
                return html`
                    <g class="band" tabindex="0" data-index="${i}" data-center="${center}" role="img"
                       aria-label="${month(item.month)}: income ${money(item.income)}, spending ${money(item.expenses)}">
                        <rect class="hit" x="${center - band / 2}" y="${MARGIN.top}" width="${band}" height="${plotHeight}" rx="6"/>
                        ${SERIES.map(({ key }, s) => item[key] > 0 && html`
                            <path class="${key}" d="${column(center + (s === 0 ? -barWidth - 1 : 1), y(item[key]), barWidth, baseline - y(item[key]))}"/>`)}
                        <text x="${center}" y="${HEIGHT - 8}" text-anchor="middle">${month(item.month, 'short')}</text>
                    </g>`;
            })}
        </svg>`;
}

/** Grouped columns with a legend, a tooltip for mouse and keyboard, and the same data as a table. */
export function cashFlowChart(container, data) {
    container.innerHTML = html`
        <ul class="legend">${SERIES.map(({ key, name }) => html`<li><i class="${key}"></i>${name}</li>`)}</ul>
        <div class="plot"><div class="canvas"></div><div class="tooltip" hidden></div></div>
        <details class="chart-table">
            <summary>View as table</summary>
            <table>
                <thead><tr><th>Month</th><th class="number">Income</th><th class="number">Spending</th></tr></thead>
                <tbody>${data.map(item => html`<tr><td>${month(item.month)}</td>
                    <td class="number">${money(item.income)}</td><td class="number">${money(item.expenses)}</td></tr>`)}</tbody>
            </table>
        </details>`;

    const plot = container.querySelector('.plot');
    const canvas = plot.querySelector('.canvas');
    const tooltip = plot.querySelector('.tooltip');

    const show = event => {
        const band = event.target.closest('.band');
        if (!band) return;
        const item = data[band.dataset.index];
        tooltip.innerHTML = html`<strong>${month(item.month)}</strong>
            ${SERIES.map(({ key, name }) => html`<span><i class="${key}"></i>${name}<b>${money(item[key])}</b></span>`)}`;
        tooltip.hidden = false;
        const half = tooltip.offsetWidth / 2;
        const center = Math.min(Math.max(Number(band.dataset.center), half), plot.clientWidth - half);
        tooltip.style.left = `${center - half}px`;
    };
    const hide = () => { tooltip.hidden = true; };
    canvas.addEventListener('pointerover', show);
    canvas.addEventListener('focusin', show);
    canvas.addEventListener('pointerleave', hide);
    canvas.addEventListener('focusout', hide);

    let drawnWidth = 0;
    new ResizeObserver(() => {
        const width = Math.floor(plot.clientWidth);
        if (width === 0 || width === drawnWidth) return;
        drawnWidth = width;
        canvas.innerHTML = drawColumns(data, width);
    }).observe(plot);
}
