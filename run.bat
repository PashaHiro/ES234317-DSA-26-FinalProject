@echo off
setlocal
cd /d "%~dp0"

if not exist "out" mkdir out

javac --release 17 -d out "@sources.txt"
if errorlevel 1 (
    echo.
    echo Build failed.
    pause
    exit /b 1
)

java -cp "out" maze.MazeApp
if errorlevel 1 (
    echo.
    echo Game exited with an error.
    pause
    exit /b 1
)
