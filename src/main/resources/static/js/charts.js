import { formatNumber } from "./ui.js";

/**
 * Gráficos estatísticos em SVG puro (sem biblioteca), alimentados por
 * GET /api/v1/estatisticas/demanda. Todo texto entra via textContent/setAttribute.
 */
const NS = "http://www.w3.org/2000/svg";

function el(tag, attrs = {}, text) {
  const node = document.createElementNS(NS, tag);
  Object.entries(attrs).forEach(([key, value]) => node.setAttribute(key, String(value)));
  if (text !== undefined) node.textContent = text;
  return node;
}

function chartSvg(width, height, label) {
  return el("svg", {
    viewBox: `0 0 ${width} ${height}`, class: "chart-svg", role: "img",
    "aria-label": label, preserveAspectRatio: "xMidYMid meet"
  });
}

function emptyMessage(container, text) {
  container.replaceChildren();
  const p = document.createElement("p");
  p.className = "chart-empty";
  p.textContent = text;
  container.append(p);
}

function legend(items) {
  const list = document.createElement("ul");
  list.className = "chart-legend";
  items.forEach(({ cls, label }) => {
    const li = document.createElement("li");
    const swatch = document.createElement("span");
    swatch.className = `chart-swatch ${cls}`;
    li.append(swatch, document.createTextNode(label));
    list.append(li);
  });
  return list;
}

function yAxis(svg, margin, plotW, plotH, maxValue, steps = 4) {
  const step = Math.max(1, Math.ceil(maxValue / steps));
  for (let value = 0; value <= maxValue + 0.0001; value += step) {
    const y = margin.t + plotH - (value / maxValue) * plotH;
    svg.append(el("line", { x1: margin.l, x2: margin.l + plotW, y1: y, y2: y, class: "chart-grid" }));
    svg.append(el("text", { x: margin.l - 6, y: y + 3, class: "chart-tick", "text-anchor": "end" }, formatNumber(value)));
  }
}

/** Histograma (regra de Sturges): faixas = [{rotulo, frequencia}]. */
export function renderHistograma(container, faixas) {
  if (!container) return;
  container.replaceChildren();
  if (!faixas || faixas.length === 0) return emptyMessage(container, "Sem requisições para montar o histograma.");
  const W = 520, H = 250, margin = { l: 40, r: 12, t: 22, b: 48 };
  const plotW = W - margin.l - margin.r, plotH = H - margin.t - margin.b;
  const max = Math.max(1, ...faixas.map(f => f.frequencia));
  const svg = chartSvg(W, H, "Histograma da quantidade solicitada por requisição");
  yAxis(svg, margin, plotW, plotH, max);
  const slot = plotW / faixas.length, gap = Math.min(10, slot * 0.2);
  faixas.forEach((faixa, i) => {
    const h = (faixa.frequencia / max) * plotH;
    const x = margin.l + i * slot + gap / 2, y = margin.t + plotH - h;
    const bar = el("rect", { x, y, width: slot - gap, height: h, class: "chart-bar", rx: 2 });
    bar.append(el("title", {}, `${faixa.rotulo}: ${faixa.frequencia} requisição(ões)`));
    svg.append(bar);
    svg.append(el("text", { x: x + (slot - gap) / 2, y: y - 5, class: "chart-value", "text-anchor": "middle" }, formatNumber(faixa.frequencia)));
    svg.append(el("text", { x: x + (slot - gap) / 2, y: margin.t + plotH + 16, class: "chart-tick", "text-anchor": "middle" }, faixa.rotulo));
  });
  svg.append(el("line", { x1: margin.l, x2: margin.l + plotW, y1: margin.t + plotH, y2: margin.t + plotH, class: "chart-axis" }));
  svg.append(el("text", { x: margin.l + plotW / 2, y: H - 6, class: "chart-axis-title", "text-anchor": "middle" }, "unidades por requisição (classes)"));
  container.append(svg);
}

/** Boxplot horizontal a partir de {minimo, q1, mediana, q3, maximo}. */
export function renderBoxplot(container, q) {
  if (!container) return;
  container.replaceChildren();
  if (!q || q.n === 0 || q.minimo == null) return emptyMessage(container, "Sem dados para o boxplot.");
  const W = 520, H = 150, left = 30, right = 30;
  const lo = q.minimo, hi = q.maximo > q.minimo ? q.maximo : q.minimo + 1;
  const x = v => left + ((v - lo) / (hi - lo)) * (W - left - right);
  const svg = chartSvg(W, H, "Boxplot da quantidade solicitada por requisição");
  const mid = 52;
  svg.append(el("line", { x1: x(lo), x2: x(q.maximo), y1: mid, y2: mid, class: "chart-whisker" }));
  [lo, q.maximo].forEach(v => svg.append(el("line", { x1: x(v), x2: x(v), y1: mid - 12, y2: mid + 12, class: "chart-whisker" })));
  const box = el("rect", { x: x(q.q1), y: mid - 22, width: Math.max(2, x(q.q3) - x(q.q1)), height: 44, class: "chart-box", rx: 3 });
  box.append(el("title", {}, `Q1 ${q.q1} · Q3 ${q.q3}`));
  svg.append(box);
  svg.append(el("line", { x1: x(q.mediana), x2: x(q.mediana), y1: mid - 22, y2: mid + 22, class: "chart-median" }));
  // Rótulos: se dois ficarem muito próximos, o seguinte desce para a 2ª linha.
  const labels = [["mín", lo], ["Q1", q.q1], ["mediana", q.mediana], ["Q3", q.q3], ["máx", q.maximo]];
  let lastRow0X = -999;
  labels.forEach(([name, value]) => {
    const px = x(value);
    const row = px - lastRow0X >= 56 ? 0 : 1;
    if (row === 0) lastRow0X = px;
    svg.append(el("line", { x1: px, x2: px, y1: mid + 24, y2: mid + 30 + row * 14, class: "chart-axis" }));
    svg.append(el("text", { x: px, y: mid + 42 + row * 14, class: "chart-tick", "text-anchor": "middle" }, `${name} ${formatNumber(value, { maximumFractionDigits: 2 })}`));
  });
  container.append(svg);
}

/** Série diária de demanda com média móvel (3 dias) e reta de tendência. */
export function renderSerie(container, serie, tendencia) {
  if (!container) return;
  container.replaceChildren();
  if (!serie || serie.length === 0) return emptyMessage(container, "Sem série diária de demanda.");
  const W = 720, H = 290, margin = { l: 40, r: 12, t: 20, b: 48 };
  const plotW = W - margin.l - margin.r, plotH = H - margin.t - margin.b;
  const trend = i => tendencia ? tendencia.intercepto + tendencia.inclinacaoUnidadesPorDia * i : null;
  const maxData = Math.max(1, ...serie.map(p => p.unidades), ...serie.map(p => p.mediaMovel3 ?? 0), ...serie.map((p, i) => trend(i) ?? 0));
  const max = Math.ceil(maxData * 1.1);
  const slot = plotW / serie.length, gap = Math.min(8, slot * 0.25);
  const cx = i => margin.l + i * slot + slot / 2;
  const cy = v => margin.t + plotH - (v / max) * plotH;
  const svg = chartSvg(W, H, "Série diária da demanda com média móvel e tendência");
  yAxis(svg, margin, plotW, plotH, max);
  const labelEvery = serie.length > 20 ? 2 : 1;
  serie.forEach((ponto, i) => {
    const h = (ponto.unidades / max) * plotH;
    const bar = el("rect", { x: cx(i) - (slot - gap) / 2, y: margin.t + plotH - h, width: slot - gap, height: h, class: "chart-bar", rx: 2 });
    bar.append(el("title", {}, `${ponto.data}: ${ponto.unidades} unidade(s)`));
    svg.append(bar);
    if (i % labelEvery === 0) {
      const [, month, day] = ponto.data.split("-");
      svg.append(el("text", { x: cx(i), y: margin.t + plotH + 16, class: "chart-tick", "text-anchor": "middle" }, `${day}/${month}`));
    }
  });
  svg.append(el("line", { x1: margin.l, x2: margin.l + plotW, y1: margin.t + plotH, y2: margin.t + plotH, class: "chart-axis" }));
  const legendItems = [{ cls: "chart-bar", label: "Unidades por dia" }];
  const pontosMedia = serie.map((p, i) => [i, p.mediaMovel3]).filter(([, v]) => v !== null && v !== undefined);
  if (pontosMedia.length > 1) {
    svg.append(el("polyline", { points: pontosMedia.map(([i, v]) => `${cx(i)},${cy(v)}`).join(" "), class: "chart-line" }));
    pontosMedia.forEach(([i, v]) => svg.append(el("circle", { cx: cx(i), cy: cy(v), r: 3, class: "chart-dot" })));
    legendItems.push({ cls: "chart-line-key", label: "Média móvel (3 dias)" });
  }
  if (tendencia) {
    svg.append(el("line", { x1: cx(0), y1: cy(trend(0)), x2: cx(serie.length - 1), y2: cy(trend(serie.length - 1)), class: "chart-trend" }));
    legendItems.push({ cls: "chart-trend-key", label: "Tendência (regressão linear)" });
  }
  svg.append(el("text", { x: margin.l + plotW / 2, y: H - 6, class: "chart-axis-title", "text-anchor": "middle" }, "dia da solicitação · unidades solicitadas"));
  container.append(svg, legend(legendItems));
}
