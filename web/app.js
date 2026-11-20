import { arcName, defaultLabels, draw, find, graph, hit, name, values } from "./view.js";

const mode = find("mode", HTMLSelectElement);
const build = find("build", HTMLFormElement);
const edit = find("edit", HTMLFormElement);
const pivot = find("pivot", HTMLFormElement);
const generator = find("generator", HTMLFormElement);
const checks = find("checks", HTMLFieldSetElement);
const size = find("size", HTMLInputElement);
const seed = find("seed", HTMLInputElement);
const anchor = find("anchor", HTMLSelectElement);
const target = find("target", HTMLSelectElement);
const reverse = find("reverse", HTMLInputElement);
const editKind = find("edit-kind", HTMLSelectElement);
const editTarget = find("edit-target", HTMLSelectElement);
const editValue = find("edit-value", HTMLInputElement);
const saveEdit = find("save-edit", HTMLButtonElement);
const entering = find("entering", HTMLSelectElement);
const leaving = find("leaving", HTMLSelectElement);
const exchange = find("exchange", HTMLButtonElement);
const reset = find("reset", HTMLButtonElement);
const undo = find("undo", HTMLButtonElement);
const retry = find("retry", HTMLButtonElement);
const status = find("status", HTMLElement);
const error = find("error", HTMLElement);
const worker = new Worker(new URL("./worker.js", import.meta.url));

/** @type {import("./protocol").State | null} */
let state = null;
let pending = true;
let selectedAnchor = false;
/** @type {{node: number, x: number, y: number} | null} */
let pointer = null;

function currentMode() {
  return /** @type {import("./protocol").Mode} */ (mode.value);
}

/** @param {import("./protocol").Request} action */
function send(action) {
  if (!state || pending) return;
  pending = true;
  error.hidden = true;
  controls();
  worker.postMessage(action);
}

function controls() {
  mode.disabled = pending;
  for (const field of document.querySelectorAll("form fieldset")) {
    if (field instanceof HTMLFieldSetElement) field.disabled = pending;
  }
  checks.disabled = pending;
  undo.disabled = !state?.canUndo;
  exchange.disabled = !entering.value || !leaving.value;
  saveEdit.disabled = !editTarget.value;
  size.disabled = currentMode() === "edit";
}

/** @param {HTMLSelectElement} select @param {HTMLOptionElement[]} options */
function fill(select, options) {
  const previous = select.value;
  select.replaceChildren(...options);
  if (options.some((option) => option.value === previous)) select.value = previous;
}

function updateEdit() {
  if (!state) return;
  const choices = editKind.value === "supply"
    ? state.nodes.slice(1).map((_, index) => new Option(name(index + 1), String(index + 1)))
    : state.arcs.map((arc, index) => new Option(arcName(arc), String(index)));
  fill(editTarget, choices);
  const index = Number(editTarget.value);
  editValue.value = editTarget.value
    ? String(editKind.value === "supply" ? state.nodes[index].supply : state.arcs[index].cost)
    : "";
  saveEdit.disabled = !editTarget.value;
}

function populate() {
  if (!state) return;
  const nodes = state.nodes.map((_, index) => new Option(name(index), String(index)));
  fill(anchor, nodes);
  fill(target, [new Option("New node", ""), ...nodes.map((option) => new Option(option.text, option.value))]);
  const arcs = state.arcs;
  fill(entering, [new Option("Select an arc", ""), ...arcs.flatMap((arc, index) =>
    arc.basic ? [] : [new Option(arcName(arc), String(index))])]);
  fill(leaving, [new Option("Select an arc", ""), ...arcs.flatMap((arc, index) =>
    arc.basic ? [new Option(arcName(arc), String(index))] : [])]);
  updateEdit();
}

function render() {
  if (!state) return;
  const selected = currentMode() === "pivot"
    ? [entering.value, leaving.value].filter(Boolean).map(Number)
    : currentMode() === "edit" && editKind.value === "cost" && editTarget.value
      ? [Number(editTarget.value)] : [];
  const node = currentMode() === "build" && selectedAnchor ? Number(anchor.value)
    : currentMode() === "edit" && editKind.value === "supply" && editTarget.value
      ? Number(editTarget.value) : -1;
  draw(state, node, selected);
}

function changeMode() {
  const selected = currentMode();
  build.hidden = selected !== "build";
  edit.hidden = selected !== "edit";
  pivot.hidden = checks.hidden = selected !== "pivot";
  selectedAnchor = false;
  defaultLabels(selected);
  updateEdit();
  controls();
  render();
}

function fatal() {
  worker.terminate();
  pending = true;
  controls();
  status.textContent = "";
  error.textContent = "Python could not load. Reload to try again.";
  error.hidden = retry.hidden = false;
}

worker.onerror = fatal;
worker.onmessage = (/** @type {MessageEvent<import("./protocol").Reply>} */ { data }) => {
  if (data.type === "fatal") { fatal(); return; }
  pending = false;
  if (data.type === "failed") {
    error.textContent = data.message;
    error.hidden = false;
  } else {
    state = data.result.state;
    const message = data.result.message;
    status.textContent = data.result.correct ? (message || "Ready to practice.") : "";
    error.textContent = message;
    error.hidden = data.result.correct;
    populate();
    values(state);
    render();
  }
  controls();
};

mode.addEventListener("change", changeMode);
retry.addEventListener("click", () => window.location.reload());
reset.addEventListener("click", () => { selectedAnchor = false; send({ action: "reset", mode: currentMode() }); });
undo.addEventListener("click", () => send({ action: "undo" }));
generator.addEventListener("submit", (event) => {
  event.preventDefault();
  selectedAnchor = false;
  send({ action: "generate", count: size.valueAsNumber, seed: seed.valueAsNumber, mode: currentMode() });
});
for (const button of checks.querySelectorAll("button[data-check]")) {
  if (button instanceof HTMLButtonElement) {
    button.addEventListener("click", () => send({ action: "check", choice: button.dataset.check ?? "" }));
  }
}
for (const select of [entering, leaving, anchor]) select.addEventListener("change", () => {
  if (select === anchor) selectedAnchor = true;
  controls();
  render();
});
find("labels", HTMLElement).addEventListener("change", render);
editKind.addEventListener("change", () => { updateEdit(); render(); });
editTarget.addEventListener("change", () => { updateEdit(); render(); });

edit.addEventListener("submit", (event) => {
  event.preventDefault();
  if (editTarget.value) send({
    action: editKind.value === "supply" ? "supply" : "cost",
    index: Number(editTarget.value), value: editValue.valueAsNumber,
  });
});
pivot.addEventListener("submit", (event) => {
  event.preventDefault();
  if (entering.value && leaving.value) {
    send({ action: "pivot", entering: Number(entering.value), leaving: Number(leaving.value) });
  }
});
build.addEventListener("submit", (event) => {
  event.preventDefault();
  if (!state) return;
  const origin = state.nodes[Number(anchor.value)];
  const positions = Array.from({ length: 104 }, (_, index) => [30 + (index % 13) * 39, 29 + Math.floor(index / 13) * 34]);
  const free = positions.filter(([x, y]) => state?.nodes.every((node) => Math.hypot(x - node.x, y - node.y) > 33));
  free.sort(([x, y], [xx, yy]) => Math.hypot(x - origin.x, y - origin.y) - Math.hypot(xx - origin.x, yy - origin.y));
  const [x, y] = free[0] ?? [20, 20];
  send({
    action: "build", anchor: Number(anchor.value), head: target.value ? Number(target.value) : null,
    x, y, reverse: reverse.checked,
  });
  selectedAnchor = false;
});

/** @param {PointerEvent} event */
function location(event) {
  const rect = graph.getBoundingClientRect();
  return {
    x: Math.round(Math.min(graph.width - 12, Math.max(12, (event.clientX - rect.left) * graph.width / rect.width))),
    y: Math.round(Math.min(graph.height - 12, Math.max(12, (event.clientY - rect.top) * graph.height / rect.height))),
  };
}
graph.addEventListener("pointerdown", (event) => {
  if (!state || pending || event.button !== 0) return;
  const { x, y } = location(event);
  pointer = { node: hit(state, x, y).node, x, y };
  graph.setPointerCapture(event.pointerId);
});
graph.addEventListener("pointercancel", () => { pointer = null; });
graph.addEventListener("pointerup", (event) => {
  if (!pointer || !state || pending) return;
  const start = pointer;
  pointer = null;
  const { x, y } = location(event);
  if (start.node >= 0 && Math.hypot(x - start.x, y - start.y) > 4) {
    send({ action: "move", node: start.node, x, y });
    return;
  }
  const { node, arc } = hit(state, x, y);
  if (currentMode() === "build") {
    if (selectedAnchor && node !== Number(anchor.value)) {
      send({
        action: "build", anchor: Number(anchor.value), head: node < 0 ? null : node,
        x, y, reverse: reverse.checked || event.shiftKey,
      });
      selectedAnchor = false;
    } else if (node >= 0) {
      anchor.value = String(node);
      selectedAnchor = true;
    }
  } else if (currentMode() === "edit") {
    if (node > 0 || arc >= 0) {
      editKind.value = node > 0 ? "supply" : "cost";
      updateEdit();
      editTarget.value = String(node > 0 ? node : arc);
      updateEdit();
    }
  } else if (arc >= 0) {
    const select = state.arcs[arc].basic ? leaving : entering;
    select.value = String(arc);
  }
  controls();
  render();
});
