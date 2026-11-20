export interface Node { x: number; y: number; supply: number; art_supply: number; dual: number; art_dual: number }
export interface Arc { tail: number; head: number; basic: boolean; cost: number; art_cost: number; value: number; slope: number }
export interface State {
  nodes: Node[];
  arcs: Arc[];
  objective: number;
  score: number;
  bounds: [number | null, number | null, boolean];
  canUndo: boolean;
}
export type Mode = "build" | "edit" | "pivot";
export type Request =
  | { action: "generate"; count: number; seed: number; mode: Mode }
  | { action: "reset"; mode: Mode }
  | { action: "undo" }
  | { action: "build"; anchor: number; head: number | null; x: number; y: number; reverse: boolean }
  | { action: "move"; node: number; x: number; y: number }
  | { action: "supply" | "cost"; index: number; value: number }
  | { action: "pivot"; entering: number; leaving: number }
  | { action: "check"; choice: string };
export interface Result { state: State; message: string; correct: boolean }
export type Reply =
  | { type: "state"; result: Result }
  | { type: "failed"; message: string }
  | { type: "fatal" };
export interface WorkerScope {
  importScripts(url: string): void;
  location: Location;
  loadPyodide(options: { indexURL: string }): Promise<{
    FS: { writeFile(path: string, contents: string): void };
    runPython(code: string): unknown;
  }>;
  onmessage: (event: MessageEvent<Request>) => void;
  postMessage(message: Reply): void;
}
