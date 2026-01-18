@echo off
REM Build script for C++ Interpreter
REM Requires: JDK 11+ installed

echo === Building C++ Interpreter ===

REM Create build directory
if not exist build\classes mkdir build\classes

REM Compile all Java files
echo Compiling Java sources...
dir /s /b src\*.java > sources.txt
javac -d build\classes @sources.txt
del sources.txt

REM Create JAR file
echo Creating JAR file...
cd build\classes
jar cfe ..\cpp-interpreter.jar de.hsbi.cpp.Main de
cd ..\..

echo.
echo === Build complete! ===
echo JAR file: build\cpp-interpreter.jar
echo.
echo Usage:
echo   java -jar build\cpp-interpreter.jar              # Start REPL
echo   java -jar build\cpp-interpreter.jar file.cpp     # Execute file
echo   java -jar build\cpp-interpreter.jar -i file      # Load file and start REPL
