# Maze Escape · ES234317
Three-week Swing game for teams of two or three. Open docs/Maze_Escape_Guide.pdf for the assignment. Page 2 shows the UML. The editable diagram is embedded in the standalone LaTeX file.

## Build and run
From this directory, using a JDK 17+ on a graphical desktop:

Double-click `run.bat`, or run it from Command Prompt/PowerShell:

    .\run.bat

The launcher compiles the sources and starts the game with the MP3 decoder on
the runtime classpath. To build or run individual commands manually:

    javac --release 17 -cp "lib\jlayer-1.0.1.jar" -d out "@sources.txt"
    java -cp "out;lib\jlayer-1.0.1.jar" maze.Checks
    java -cp "out;lib\jlayer-1.0.1.jar" maze.MazeApp

The game uses JLayer 1.0.1 to decode `bahan sound\jalan.mp3` and
`bahan sound\tabrak_tembok.mp3`. Keep the working directory at the repository
root when launching so the sound files can be found. JLayer's license and
matching source jar are in `lib/`.

In an IDE, mark src and test as source and test roots and run maze.MazeApp. Append new Java file paths to sources.txt.

## Student tasks
A. Maze.neighbours — define legal edges.  
B. GameState.move — apply legal moves and count steps.  
C. BfsFinder.path — discover cells and reconstruct a shortest path.  
D. Design and playtest one small improvement.

The starter renders a board and handles input. Movement and hints await the student implementations. After each change, recompile and run:

    java -cp "out;lib\jlayer-1.0.1.jar" maze.Checks milestones

This intentionally stops at the first unfinished contract. Extend the checks with the guide's cases.

## Instructor distribution
Upload the contents of the extracted maze-escape directory to a GitHub repository root. The handout compiles with pdfLaTeX.
