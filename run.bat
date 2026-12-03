@echo off
setlocal
cd /d "%~dp0"

if not exist "lib\jlayer-1.0.1.jar" (
    echo ERROR: Missing lib\jlayer-1.0.1.jar
    echo Keep this launcher in the project root with the lib folder.
    pause
    exit /b 1
)

if not exist "out" mkdir out

javac --release 17 -cp "lib\jlayer-1.0.1.jar" -d out "@sources.txt"
if errorlevel 1 (
    echo.
    echo Build failed.
    pause
    exit /b 1
)

java -cp "out;lib\jlayer-1.0.1.jar" maze.MazeApp
if errorlevel 1 (
    echo.
    echo Game exited with an error.
    pause
    exit /b 1
)
