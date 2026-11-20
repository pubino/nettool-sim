/**
 * @template {Element} T
 * @param {string} id
 * @param {{new(): T}} constructor
 */
export function find(id, constructor) {
  const element = document.getElementById(id);
  if (!(element instanceof constructor)) throw new Error(`Missing element ${id}`);
  return element;
}

export const graph = find("graph", HTMLCanvasElement);
const labels = find("labels", HTMLElement);
const table = find("arc-values", HTMLTableSectionElement);
const radius = 10;

/** @param {number} index */
export function name(index) {
  return String.fromCharCode(97 + index);
}

/** @param {import("./protocol").Arc} arc */
export function arcName(arc) {
  return `${name(arc.tail)} → ${name(arc.head)}`;
}

/** @param {string} key */
function show(key) {
  const input = labels.querySelector(`input[name="${key}"]`);
  return input instanceof HTMLInputElement && input.checked;
}

/** @param {import("./protocol").Mode} mode */
export function defaultLabels(mode) {
  for (const input of labels.querySelectorAll("input")) {
    const defaults = mode === "pivot" ? ["flows", "slacks"] : mode === "edit" ? ["costs", "supplies"] : [];
    input.checked = defaults.includes(input.name);
  }
}

/** @param {import("./protocol").State} state @param {number} nodeSelected @param {number[]} arcsSelected */
export function draw(state, nodeSelected, arcsSelected) {
  const pen = graph.getContext("2d");
  if (!pen) throw new Error("Canvas unavailable.");
  const { width, height } = graph;
  pen.fillStyle = "#f5f8fb";
  pen.fillRect(0, 0, width, height);
  pen.textAlign = "center";
  pen.textBaseline = "middle";
  pen.font = "600 11px system-ui";
  state.arcs.forEach((arc, index) => {
    const tail = state.nodes[arc.tail], head = state.nodes[arc.head];
    const dx = head.x - tail.x, dy = head.y - tail.y;
    const length = Math.hypot(dx, dy);
    if (!length) return;
    const ux = dx / length, uy = dy / length;
    const ax = tail.x + (length - radius) * ux, ay = tail.y + (length - radius) * uy;
    const color = arcsSelected.includes(index) ? "#9b670b" : arc.basic ? "#a53644" : "#526c83";
    pen.strokeStyle = pen.fillStyle = color;
    pen.lineWidth = arc.basic ? 2.4 : 1.5;
    pen.beginPath();
    pen.moveTo(tail.x + ux * radius, tail.y + uy * radius);
    pen.lineTo(ax, ay);
    pen.stroke();
    pen.beginPath();
    pen.moveTo(ax, ay);
    pen.lineTo(ax - 7 * ux + 4 * uy, ay - 7 * uy - 4 * ux);
    pen.lineTo(ax - 7 * ux - 4 * uy, ay - 7 * uy + 4 * ux);
    pen.fill();
    const values = [];
    if (show(arc.basic ? "flows" : "slacks")) values.push(String(arc.value));
    if (show(arc.basic ? "artFlows" : "artSlacks")) values.push(`${arc.slope}μ`);
    if (show("costs")) values.push(`c=${arc.cost}`);
    if (show("artCosts")) values.push(`ĉ=${arc.art_cost}`);
    if (values.length) {
      const caption = values.join(" · ");
      const x = (tail.x + head.x) / 2, y = (tail.y + head.y) / 2;
      const w = pen.measureText(caption).width + 5;
      pen.fillStyle = "#f5f8fb";
      pen.fillRect(x - w / 2, y - 7, w, 14);
      pen.fillStyle = color;
      pen.fillText(caption, x, y);
    }
  });
  state.nodes.forEach((node, index) => {
    pen.fillStyle = index === nodeSelected ? "#ffe7b6" : "#fff";
    pen.strokeStyle = "#174f77";
    pen.lineWidth = 1.7;
    pen.beginPath();
    pen.arc(node.x, node.y, radius, 0, 2 * Math.PI);
    pen.fill();
    pen.stroke();
    pen.fillStyle = "#192e43";
    pen.fillText(name(index), node.x, node.y);
    const upper = [];
    if (show("supplies")) upper.push(String(node.supply));
    if (show("artSupplies")) upper.push(`${node.art_supply}μ`);
    if (upper.length) pen.fillText(upper.join(" · "), node.x, node.y - 17);
    if (show("duals")) pen.fillText(`y=${node.dual}`, node.x, node.y + 17);
  });
}

/** @param {import("./protocol").State} state */
export function values(state) {
  table.replaceChildren();
  for (const arc of state.arcs) {
    const row = table.insertRow();
    for (const value of [arcName(arc), arc.basic ? "Tree" : "Non-tree", arc.cost, arc.value, arc.slope]) {
      row.insertCell().textContent = String(value);
    }
  }
  find("objective", HTMLElement).textContent = String(state.objective);
  find("score", HTMLElement).textContent = String(state.score);
  const [lower, upper, empty] = state.bounds;
  const low = lower === null ? "−∞" : Number(lower.toPrecision(6)).toString();
  const high = upper === null ? "∞" : Number(upper.toPrecision(6)).toString();
  find("bounds", HTMLElement).textContent = empty ? "Empty" : `${low} ≤ μ ≤ ${high}`;
}

/** @param {import("./protocol").State} state @param {number} x @param {number} y */
export function hit(state, x, y) {
  const node = state.nodes.findIndex((point) => Math.hypot(x - point.x, y - point.y) <= radius + 4);
  if (node >= 0) return { node, arc: -1 };
  let arc = -1, distance = 8;
  state.arcs.forEach(({ tail, head }, index) => {
    const a = state.nodes[tail], b = state.nodes[head];
    const dx = b.x - a.x, dy = b.y - a.y;
    const lengthSquared = dx * dx + dy * dy;
    if (!lengthSquared) return;
    const fraction = ((x - a.x) * dx + (y - a.y) * dy) / lengthSquared;
    if (fraction <= 0 || fraction >= 1) return;
    const error = Math.hypot(x - a.x - fraction * dx, y - a.y - fraction * dy);
    if (error < distance) {
      distance = error;
      arc = index;
    }
  });
  return { node, arc };
}
