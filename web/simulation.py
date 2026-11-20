"""Vanderbei’s network simplex basis updates and random exercise generator."""

import json
from copy import deepcopy
from dataclasses import asdict, dataclass
from fractions import Fraction
from math import cos, sin, sqrt, tau
from typing import Any

WIDTH, HEIGHT = 530, 300
MAX_NODES, MAX_ARCS = 20, 100
EPSILON = 1e-4


@dataclass
class Node:
    x: int
    y: int
    supply: int = 0
    art_supply: int = 0
    dual: int = 0
    art_dual: int = 0


@dataclass
class Arc:
    tail: int
    head: int
    basic: bool
    cost: int = 0
    art_cost: int = 0
    value: int = 0
    slope: int = 1

    def other(self, node: int) -> int:
        return self.tail if self.head == node else self.head


class JavaRandom:
    def __init__(self, seed: int) -> None:
        self.state = (seed ^ 0x5DEECE66D) & ((1 << 48) - 1)

    def bits(self, count: int) -> int:
        self.state = (self.state * 0x5DEECE66D + 11) & ((1 << 48) - 1)
        return self.state >> (48 - count)

    def random(self) -> float:
        return ((self.bits(26) << 27) + self.bits(27)) / (1 << 53)

    def pick(self, limit: int) -> int:
        return int(limit * self.random())


class Network:
    def __init__(self) -> None:
        self.nodes = [Node(250, 150)]
        self.arcs: list[Arc] = []
        self.score = 0
        self.history: list[tuple[list[Node], list[Arc], bool]] = []

    def snapshot(self, pivot: bool = False) -> None:
        self.history.append((deepcopy(self.nodes), deepcopy(self.arcs), pivot))
        if len(self.history) > 250:
            self.history.pop(0)

    def undo(self) -> None:
        if not self.history:
            raise ValueError("There is no change to undo.")
        self.nodes, self.arcs, pivot = self.history.pop()
        self.score += int(pivot)

    def adjacency(self, basic_only: bool = False, skip: int = -1) -> list[list[int]]:
        adjacent: list[list[int]] = [[] for _ in self.nodes]
        for index, arc in enumerate(self.arcs):
            if index != skip and (arc.basic or not basic_only):
                adjacent[arc.tail].append(index)
                adjacent[arc.head].append(index)
        return adjacent

    def rooted_tree(self) -> tuple[list[int], list[int]]:
        adjacent = self.adjacency(basic_only=True)
        parent = [-1] * len(self.nodes)
        order = [0]
        seen = {0}
        for node in order:
            for index in adjacent[node]:
                if parent[node] == index:
                    continue
                other = self.arcs[index].other(node)
                if other in seen:
                    raise ValueError("Those arcs do not form a spanning tree.")
                seen.add(other)
                parent[other] = index
                order.append(other)
        if len(order) != len(self.nodes):
            raise ValueError("Those arcs do not form a spanning tree.")
        return order, parent

    def recalculate(self, *, initialize: bool = False) -> None:
        order, parent = self.rooted_tree()
        for index in order[1:]:
            arc = self.arcs[parent[index]]
            direction = 1 if arc.head == index else -1
            node, parent_node = self.nodes[index], self.nodes[arc.other(index)]
            node.dual = parent_node.dual + direction * arc.cost
            if not initialize:
                node.art_dual = parent_node.art_dual + direction * arc.art_cost

        supplies = [node.supply for node in self.nodes]
        artificial = [node.art_supply for node in self.nodes]
        for index in reversed(order[1:]):
            arc = self.arcs[parent[index]]
            direction = 1 if arc.head == index else -1
            above = arc.other(index)
            arc.value = -direction * supplies[index]
            supplies[above] += supplies[index]
            if not initialize:
                arc.slope = -direction * artificial[index]
                artificial[above] += artificial[index]

        if initialize:
            for node in self.nodes:
                node.art_supply = 0
        for arc in self.arcs:
            tail, head = self.nodes[arc.tail], self.nodes[arc.head]
            if arc.basic:
                if initialize:
                    tail.art_supply += arc.slope
                    head.art_supply -= arc.slope
                continue
            arc.value = tail.dual + arc.cost - head.dual
            if initialize:
                arc.art_cost = arc.slope - tail.art_dual + head.art_dual
            else:
                arc.slope = tail.art_dual + arc.art_cost - head.art_dual

    def add_connection(
        self, anchor: int, head: int | None, x: int, y: int, reverse: bool
    ) -> None:
        if len(self.arcs) >= MAX_ARCS or (
            head is None and len(self.nodes) >= MAX_NODES
        ):
            raise ValueError("This network has reached the original size limit.")
        if head is not None:
            pair = {anchor, head}
            if len(pair) != 2 or any({arc.tail, arc.head} == pair for arc in self.arcs):
                raise ValueError("Choose two different nodes without an existing arc.")
        self.snapshot()
        new_node = head is None
        if head is None:
            head = len(self.nodes)
            self.nodes.append(Node(x, y))
        tail, end = (head, anchor) if reverse else (anchor, head)
        self.arcs.append(Arc(tail, end, new_node))
        self.recalculate(initialize=True)

    def move(self, index: int, x: int, y: int) -> None:
        if (x, y) != (self.nodes[index].x, self.nodes[index].y):
            self.snapshot()
            self.nodes[index].x, self.nodes[index].y = x, y

    def supply(self, index: int, value: int) -> None:
        if index == 0:
            raise ValueError("Node a balances the other supplies automatically.")
        self.snapshot()
        self.nodes[0].supply += self.nodes[index].supply - value
        self.nodes[index].supply = value
        self.recalculate(initialize=True)

    def cost(self, index: int, value: int) -> None:
        self.snapshot()
        self.arcs[index].cost = value
        self.recalculate(initialize=True)

    def pivot(self, entering: int, leaving: int) -> bool:
        self.score += 1
        enter, leave = self.arcs[entering], self.arcs[leaving]
        if enter.basic or not leave.basic:
            return False
        enter.basic, leave.basic = True, False
        try:
            self.rooted_tree()
        except ValueError:
            enter.basic, leave.basic = False, True
            return False
        enter.basic, leave.basic = False, True
        self.snapshot(pivot=True)
        enter.basic, leave.basic = True, False
        self.recalculate()
        return True

    def reset(self, mode: str) -> None:
        if mode == "edit":
            for node in self.nodes:
                node.supply = node.art_supply = node.dual = node.art_dual = 0
            for arc in self.arcs:
                arc.cost = arc.value = 0
                arc.slope = 1
        else:
            self.nodes = [Node(self.nodes[0].x, self.nodes[0].y)]
            self.arcs = []
        self.history.clear()
        self.score = 0

    def primal_infeasible(self) -> bool:
        for index, arc in enumerate(self.arcs):
            if not arc.basic or arc.value >= 0:
                continue
            reachable = {arc.head}
            frontier = [arc.head]
            adjacent = self.adjacency(basic_only=True, skip=index)
            for node in frontier:
                for successor in adjacent[node]:
                    other = self.arcs[successor].other(node)
                    if other not in reachable:
                        reachable.add(other)
                        frontier.append(other)
            if not any(
                edge.tail in reachable and edge.head not in reachable
                for edge in self.arcs
            ):
                return True
        return False

    def dual_infeasible(self) -> bool:
        adjacent = self.adjacency(basic_only=True)
        for edge in self.arcs:
            if edge.basic or edge.value >= 0:
                continue
            # The entering arc is part of a directed cycle of basic arcs.
            reachable = {edge.head}
            frontier = [edge.head]
            for node in frontier:
                for index in adjacent[node]:
                    arc = self.arcs[index]
                    if arc.tail == node and arc.head not in reachable:
                        reachable.add(arc.head)
                        frontier.append(arc.head)
            if edge.tail in reachable:
                return True
        return False

    def check(self, choice: str) -> tuple[str, bool]:
        if choice == "optimal":
            correct = all(arc.value >= 0 for arc in self.arcs)
            message = "The current basis is optimal."
        elif choice == "primal":
            correct = self.primal_infeasible()
            message = "The tree cut certifies primal infeasibility."
        elif choice == "dual":
            correct = self.dual_infeasible()
            message = "A negative-cost directed cycle certifies dual infeasibility."
        else:
            raise ValueError("Choose a valid solution check.")
        if not correct:
            self.score += 1
            message = "The current basis does not support that conclusion."
        return message, correct

    def planar(self, x0: int, y0: int, x1: int, y1: int) -> bool:
        for arc in self.arcs:
            a, b = self.nodes[arc.tail], self.nodes[arc.head]
            a11, a12 = a.y - b.y, b.x - a.x
            a21, a22 = y0 - y1, x1 - x0
            b1, b2 = x1 - b.x, y1 - b.y
            det = a11 * a22 - a21 * a12
            if det == 0:
                return False
            s = (a11 * b1 + a12 * b2) / det
            t = (a21 * b1 + a22 * b2) / det
            if EPSILON < s < 1 - EPSILON and EPSILON < t < 1 - EPSILON:
                return False
        return True

    def grazing(self, x0: int, y0: int, x1: int, y1: int) -> bool:
        for node in self.nodes:
            ax, ay = x0 - node.x, y0 - node.y
            bx, by = x1 - node.x, y1 - node.y
            first, second = sqrt(ax * ax + ay * ay), sqrt(bx * bx + by * by)
            if first and second and (ax * bx + ay * by) / (first * second) < -0.8:
                return True
        return False

    def rand_topology(self, count: int, rng: JavaRandom) -> None:
        rad = (WIDTH + HEIGHT) / 8
        while len(self.nodes) < count:
            index = len(self.nodes)
            for _ in range(20_000):
                parent = rng.pick(index)
                origin = self.nodes[parent]
                theta = tau * rng.random()
                x = int(origin.x + rad * cos(theta))
                y = int(origin.y + rad * sin(theta))
                if not (
                    0.1 * WIDTH <= x < 0.9 * WIDTH and 0.1 * HEIGHT <= y < 0.9 * HEIGHT
                ):
                    continue
                if any(
                    (node.x - x) ** 2 + (node.y - y) ** 2 < (rad / 2) ** 2
                    for node in self.nodes
                ):
                    continue
                if not self.planar(origin.x, origin.y, x, y) or self.grazing(
                    origin.x, origin.y, x, y
                ):
                    continue
                self.nodes.append(Node(x, y))
                tail, head = (parent, index) if rng.random() < 0.5 else (index, parent)
                self.arcs.append(Arc(tail, head, True))
                break
            else:
                raise ValueError(
                    "That seed did not produce the requested layout. Try another seed."
                )

        for tail, a in enumerate(self.nodes):
            for head in range(tail + 1, count):
                b = self.nodes[head]
                if self.planar(a.x, a.y, b.x, b.y) and not self.grazing(
                    a.x, a.y, b.x, b.y
                ):
                    left, right = (tail, head) if rng.random() < 0.5 else (head, tail)
                    self.arcs.append(Arc(left, right, False))
        self.recalculate(initialize=True)

    def rand_data(self, rng: JavaRandom) -> None:
        if len(self.nodes) < 2:
            raise ValueError("Add a second node before generating supplies and costs.")
        rounds = rng.pick(10) + 3
        self.reset("edit")
        if rng.random() < 0.7:
            adjacent = self.adjacency()
            for _ in range(rounds):
                start = rng.pick(len(self.nodes))
                source = self.walk(start, adjacent, rng, backward=True)
                sink = self.walk(start, adjacent, rng, backward=False)
                if source != sink:
                    value = rng.pick(9) + 1
                    self.nodes[source].supply += value
                    self.nodes[sink].supply -= value
            potentials = [rng.pick(10) for _ in self.nodes]
            self.nodes[0].dual = potentials[0]
            for arc in self.arcs:
                arc.cost = rng.pick(11) + potentials[arc.head] - potentials[arc.tail]
        else:
            for node in self.nodes[1:-1]:
                if rng.random() < 0.2:
                    node.supply = rng.pick(9) - 4
            self.nodes[-1].supply = 2 * rng.pick(6) - 5
            self.nodes[0].supply = -sum(node.supply for node in self.nodes[1:])
            for arc in self.arcs:
                arc.cost = rng.pick(11) - 3
        self.recalculate(initialize=True)

    def walk(
        self, start: int, adjacent: list[list[int]], rng: JavaRandom, *, backward: bool
    ) -> int:
        current = start
        for _ in range(5):
            for _ in range(5):
                arc = self.arcs[adjacent[current][rng.pick(len(adjacent[current]))]]
                match = arc.head if backward else arc.tail
                if match == current:
                    current = arc.other(current)
                    break
            else:
                break
        return current

    def generate(self, count: int, seed: int, mode: str) -> None:
        rng = JavaRandom(seed)
        next_net = Network()
        if mode == "edit":
            next_net.nodes, next_net.arcs = deepcopy(self.nodes), deepcopy(self.arcs)
        else:
            next_net.nodes[0].x, next_net.nodes[0].y = self.nodes[0].x, self.nodes[0].y
            next_net.rand_topology(count, rng)
        if mode != "build":
            next_net.rand_data(rng)
        self.nodes, self.arcs = next_net.nodes, next_net.arcs
        self.history.clear()
        self.score = 0

    def bounds(self) -> tuple[float | None, float | None, bool]:
        lower: Fraction | None = None
        upper: Fraction | None = None
        for arc in self.arcs:
            if not arc.slope:
                if arc.value < 0:
                    return None, None, True
                continue
            edge = Fraction(-arc.value, arc.slope)
            if arc.slope > 0:
                lower = edge if lower is None else max(edge, lower)
            else:
                upper = edge if upper is None else min(edge, upper)
        empty = lower is not None and upper is not None and lower > upper
        return (
            float(lower) if lower is not None else None,
            float(upper) if upper is not None else None,
            empty,
        )

    def state(self) -> dict[str, Any]:
        return {
            "nodes": [asdict(node) for node in self.nodes],
            "arcs": [asdict(arc) for arc in self.arcs],
            "objective": sum(arc.cost * arc.value for arc in self.arcs if arc.basic),
            "score": self.score,
            "bounds": self.bounds(),
            "canUndo": bool(self.history),
        }

    def apply(self, raw: str) -> str:
        data = json.loads(raw)
        if not isinstance(data, dict):
            raise ValueError("Choose a network action.")
        action = data.get("action")
        message, correct = "", True
        if action in ("generate", "reset"):
            mode = data.get("mode")
            if mode not in ("build", "edit", "pivot"):
                raise ValueError("Choose a valid mode.")
            if action == "generate":
                count = (
                    len(self.nodes)
                    if mode == "edit"
                    else integer(data, "count", 2, MAX_NODES)
                )
                seed = integer(data, "seed", -(2**31), 2**31 - 1)
                self.generate(count, seed, mode)
                message = "Network generated."
            else:
                self.reset(mode)
                message = "Network reset."
        elif action == "undo":
            self.undo()
            message = "Previous change undone."
        elif action == "build":
            anchor = integer(data, "anchor", 0, len(self.nodes) - 1)
            head = (
                None
                if data.get("head") is None
                else integer(data, "head", 0, len(self.nodes) - 1)
            )
            x, y = coordinates(data)
            self.add_connection(anchor, head, x, y, data.get("reverse") is True)
            message = "Arc added."
        elif action == "move":
            self.move(integer(data, "node", 0, len(self.nodes) - 1), *coordinates(data))
        elif action in ("supply", "cost"):
            value = integer(data, "value", -1_000_000, 1_000_000)
            if action == "supply":
                self.supply(integer(data, "index", 0, len(self.nodes) - 1), value)
            else:
                self.cost(integer(data, "index", 0, len(self.arcs) - 1), value)
            message = "Value updated."
        elif action == "pivot":
            entering = integer(data, "entering", 0, len(self.arcs) - 1)
            leaving = integer(data, "leaving", 0, len(self.arcs) - 1)
            correct = self.pivot(entering, leaving)
            message = (
                "Basis updated."
                if correct
                else "Those arcs do not form a spanning tree."
            )
        elif action == "check":
            choice = data.get("choice")
            if not isinstance(choice, str):
                raise ValueError("Choose a valid solution check.")
            message, correct = self.check(choice)
        elif action != "state":
            raise ValueError("Choose a network action.")
        return json.dumps(
            {"state": self.state(), "message": message, "correct": correct}
        )


def integer(data: dict[str, Any], name: str, minimum: int, maximum: int) -> int:
    value = data.get(name)
    if type(value) is not int or not minimum <= value <= maximum:
        raise ValueError(f"Use a whole number from {minimum} to {maximum} for {name}.")
    return value


def coordinates(data: dict[str, Any]) -> tuple[int, int]:
    return integer(data, "x", 0, WIDTH), integer(data, "y", 0, HEIGHT)


def create() -> Network:
    network = Network()
    network.generate(7, 524, "pivot")
    return network
