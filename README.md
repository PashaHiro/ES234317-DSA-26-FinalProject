# Maze Escape · ES234317
Three-week Swing game for teams of two or three. Open docs/Maze_Escape_Guide.pdf for the assignment. Page 2 shows the UML. The editable diagram is embedded in the standalone LaTeX file.

## Build and run
From this directory, using a JDK 17+ on a graphical desktop:

Double-click `run.bat`, or run it from Command Prompt/PowerShell:

    .\run.bat

The launcher compiles the sources and starts the game. To build or run
individual commands manually:

Each game and restart generates a new 5-by-7 maze with randomized traffic-cone
obstacles and a distant exit. The cones force a detour, and the shortest route
takes at least 12 moves. The road uses dark asphalt and dashed yellow markings,
with orange traffic cones, a chequered finish tile, and metallic guardrails
with orange reflectors. Spectators are drawn over the guardrails in the outer
margin around the grid.
Hint highlights the full shortest route for 2 seconds and can be used twice
per round; restarting resets the hint limit.

    javac --release 17 -d out "@sources.txt"
    java -cp "out" maze.Checks
    java -cp "out" maze.MazeApp

In an IDE, mark src and test as source and test roots and run maze.MazeApp. Append new Java file paths to sources.txt.

## Student tasks
A. Maze.neighbours — define legal edges.  
B. GameState.move — apply legal moves and count steps.  
C. BfsFinder.path — discover cells and reconstruct a shortest path.  
D. Design and playtest one small improvement.

The game renders the board and handles movement and BFS hints. After each
change, recompile and run:

    java -cp "out" maze.Checks milestones

This intentionally stops at the first unfinished contract. Extend the checks with the guide's cases.

## Instructor distribution
Upload the contents of the extracted maze-escape directory to a GitHub repository root. The handout compiles with pdfLaTeX.
