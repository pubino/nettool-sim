# Network Simplex Pivoting Tool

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
3. The algorithm will determine the leaving arc and perform the pivot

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
