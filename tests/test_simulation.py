import json
import subprocess
import tempfile
import unittest
from dataclasses import astuple
from pathlib import Path
from typing import Any

from web.simulation import Network

ROOT = Path(__file__).resolve().parents[1]


class NetworkTest(unittest.TestCase):
    def compare(self, graph: Network, reference: dict[str, Any]) -> None:
        self.assertEqual(
            [list(astuple(node)) for node in graph.nodes], reference["nodes"]
        )
        self.assertEqual([list(astuple(arc)) for arc in graph.arcs], reference["arcs"])
        self.assertEqual(graph.state()["objective"], reference["objective"])
        lower, upper, empty = graph.bounds()
        if not empty and reference["bounds"][0] < reference["bounds"][1]:
            self.assertEqual(
                [
                    lower if lower is not None else -10_000,
                    upper if upper is not None else 10_000,
                ],
                reference["bounds"],
            )
        baseline = graph.score
        for name in ("optimal", "primal", "dual"):
            _, result = graph.check(name)
            self.assertEqual(result, reference[name], name)
        graph.score = baseline

    def test_generators_pivots_and_edits_match_java(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            subprocess.run(
                [
                    "javac",
                    "--release",
                    "25",
                    "-d",
                    directory,
                    *sorted((ROOT / "network").rglob("*.java")),
                    *sorted((ROOT / "myutil").glob("*.java")),
                    ROOT / "tests/NetworkReference.java",
                ],
                check=True,
                timeout=60,
            )
            for count, seed in ((7, 524), (9, 17), (10, 0), (5, -2911)):
                with self.subTest(count=count, seed=seed):
                    output = subprocess.check_output(
                        [
                            "java",
                            "-Djava.awt.headless=true",
                            "-cp",
                            directory,
                            "network.nettool.NetworkReference",
                            str(count),
                            str(seed),
                        ],
                        text=True,
                        timeout=20,
                    )
                    expected = json.loads(output.splitlines()[-1])
                    model = Network()
                    model.generate(count, seed, "pivot")
                    self.compare(model, expected["generated"])
                    self.assertGreaterEqual(expected["leaving"], 0)
                    self.assertTrue(
                        model.pivot(expected["entering"], expected["leaving"])
                    )
                    self.compare(model, expected["pivoted"])
                    model.supply(1, -5)
                    model.cost(len(model.arcs) - 1, -8)
                    self.compare(model, expected["edited"])

    def test_hand_built_network_can_pivot_and_undo(self) -> None:
        model = Network()
        model.add_connection(0, None, 100, 80, False)
        model.add_connection(1, None, 120, 210, False)
        model.add_connection(0, 2, 0, 0, False)
        model.supply(2, -6)
        model.cost(2, -5)
        self.assertEqual(model.nodes[0].supply, 6)
        original = model.state()
        self.assertFalse(model.pivot(1, 0))
        self.assertEqual(model.state()["arcs"], original["arcs"])
        self.assertTrue(model.pivot(2, 1))
        self.assertEqual(model.state()["objective"], -30)
        self.assertEqual(model.score, 2)
        model.undo()
        self.assertEqual(model.state()["arcs"], original["arcs"])
        self.assertEqual(model.score, 3)

    def test_certificates_and_empty_artificial_interval(self) -> None:
        model = Network()
        model.add_connection(0, None, 40, 50, False)
        model.supply(1, 5)
        self.assertTrue(model.primal_infeasible())
        model.add_connection(1, None, 200, 180, False)
        model.add_connection(2, 0, 0, 0, False)
        model.cost(2, -1)
        self.assertTrue(model.dual_infeasible())
        model.arcs[2].slope = 0
        self.assertEqual(model.bounds(), (None, None, True))

    def test_invalid_inputs_leave_the_model_unchanged(self) -> None:
        graph = Network()
        before = graph.state()
        with self.assertRaisesRegex(ValueError, "whole number"):
            graph.apply('{"action":"generate","mode":"pivot","count":21,"seed":1}')
        with self.assertRaisesRegex(ValueError, "two different nodes"):
            graph.apply('{"action":"build","anchor":0,"head":0,"x":10,"y":10}')
        self.assertEqual(graph.state(), before)
