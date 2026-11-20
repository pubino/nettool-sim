# Network Simplex Pivoting Tool

[Run in your browser](https://pubino.github.io/nettool-sim/).

The browser starts with a reproducible exercise. Use Build to draw a directed
graph, Edit to change supplies and costs, and Pivot to exchange a non-tree
and tree arc. Node a balances supply. Generate follows the original
mode-specific topology and data generators. Reusing a seed reproduces
the exercise.

The Python model retains the Java tree flows, reduced costs, node potentials,
and artificial coefficients. The feasible μ display gives the interval on
which all affine flow and reduced-cost values are nonnegative. Use the
solution checks to practice recognizing optimal bases and infeasibility
certificates. The original score counts pivot attempts and incorrect checks.

The test suite compares the Python model with the original Java app and
exercises the browser controls.

### Browser development

```sh
docker-compose up --build preview
# Open http://localhost:8000
docker-compose run --build --rm js-check
docker-compose run --build --rm test
```

For a local test with JDK 25, uv and Node installed:

```sh
uv sync --locked --python 3.13.12
uv run python scripts/build_site.py
uv run playwright install --only-shell chromium
uv run python -m unittest discover -s tests -v
npm ci
npm run check
```

Part of [Prof. Robert Vanderbei's Java Applications](https://pubino.github.io/vanderbei-apps#nettool-sim).

An interactive Java application for learning and practicing the network simplex algorithm. Originally developed by Robert Vanderbei at Princeton University (1997).

## Overview

This educational tool allows users to:
- Build custom network flow graphs
- Edit node supplies and arc costs
- Perform manual pivoting operations
- Check solutions for optimality and feasibility

The network simplex algorithm is a specialized version of the simplex method for solving minimum cost network flow problems.

## Features

- **Build Network Mode**: Create nodes and arcs by clicking on the canvas
- **Edit Mode**: Modify supplies at nodes and costs on arcs
- **Pivot Mode**: Manually select entering and leaving arcs to perform simplex pivots
- **Random Problem Generator**: Create random network problems for practice
- **Optimality Check**: Verify if the current solution is optimal
- **Feasibility Check**: Check for primal and dual feasibility
- **Show Menu**: Toggle display of flow variables, slack variables, dual variables, costs, and supplies

## Requirements

- Java 14+ (for running the JAR)
- Java 14+ with `jpackage` (for building macOS app bundle)

## Building

```bash
# Build the JAR file
make jar

# Build macOS .app bundle (unsigned)
make app
```

## Running

```bash
# Run the JAR
make run

# Or run directly
java -jar dist/NetToolSim.jar
```

## Usage

### Building a Network
1. Select "Build Network" mode from the dropdown
2. Click on the canvas to add nodes
3. Click and drag from one node to another to create arcs

### Editing Supplies and Costs
1. Select "Edit Supplies/Costs" mode
2. Click on a node to edit its supply value
3. Click on an arc to edit its cost

### Performing Pivots
1. Select "Pivot" mode
2. Click on a non-tree arc to make it the entering arc
3. Choose a tree arc to leave the basis and perform the pivot

### Checking Solution Quality
- Click "Optimal" to check if the current basis is optimal
- Click "Primal Infeas" to check for primal infeasibility
- Click "Dual Infeas" to check for dual infeasibility

## Project Structure

```
nettool-sim/
├── network/
│   ├── nettool/
│   │   ├── NetSimp.java      # Main application entry point
│   │   ├── NetFrame.java     # Main window and UI
│   │   └── NetCanvas.java    # Network drawing canvas
│   └── common/
│       ├── Arc.java          # Arc data structure
│       ├── Node.java         # Node data structure
│       ├── DataField.java    # Input field component
│       └── Undo.java         # Undo functionality
├── myutil/
│   ├── AppletFrame.java      # Applet-to-Frame wrapper
│   └── Format.java           # Number formatting utilities
├── Makefile                  # Build configuration
└── .github/workflows/        # CI/CD configuration
```

## Algorithm Background

The network simplex algorithm maintains:
- A **spanning tree** representing the basic variables
- **Flow values** on tree arcs
- **Dual variables** (node potentials) computed from the tree

Each pivot operation:
1. Selects a non-tree arc with negative reduced cost (entering arc)
2. Finds the cycle created by adding this arc
3. Determines the blocking arc in the cycle (leaving arc)
4. Updates the spanning tree and recomputes flows
