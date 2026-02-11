#!/bin/bash

# myredis Build Script
# Sets up Java 25 and runs Gradle commands

set -e  # Exit on error

echo "=========================================="
echo "myredis Build Script"
echo "=========================================="

# Setup Java 25
echo "Setting up Java 25..."
export JAVA_HOME=/Users/sabyasachisahoo/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home
export PATH=$JAVA_HOME/bin:$PATH

# Verify Java version
echo "Java version:"
java -version
echo ""

# Verify JAVA_HOME
echo "JAVA_HOME: $JAVA_HOME"
echo ""

# Run Gradle command
# If arguments provided, use them; otherwise default to 'build'
if [ $# -eq 0 ]; then
    echo "Running: ./gradlew build"
    echo "=========================================="
    ./gradlew build
else
    echo "Running: ./gradlew $@"
    echo "=========================================="
    ./gradlew "$@"
fi

echo ""
echo "=========================================="
echo "Build completed!"
echo "=========================================="
