#!/bin/bash

# Build script for C++ Interpreter
# Requires: JDK 11+ installed

set -e

echo "=== Building C++ Interpreter ==="

# Create build directory
mkdir -p build/classes

# Compile all Java files
echo "Compiling Java sources..."
find src -name "*.java" > sources.txt
javac -d build/classes @sources.txt
rm sources.txt

# Create JAR file
echo "Creating JAR file..."
cd build/classes
jar cfe ../cpp-interpreter.jar de.hsbi.cpp.Main de
cd ../..

echo ""
echo "=== Build complete! ==="
echo "JAR file: build/cpp-interpreter.jar"
echo ""
echo "Usage:"
echo "  java -jar build/cpp-interpreter.jar              # Start REPL"
echo "  java -jar build/cpp-interpreter.jar <file.cpp>   # Execute file"
echo "  java -jar build/cpp-interpreter.jar -i <file>    # Load file and start REPL"
