#!/bin/bash
# Requires Java 17+
echo "=== Building E-Commerce Order Engine ==="
mkdir -p out
find src -name "*.java" > sources.txt
javac -d out @sources.txt
if [ $? -eq 0 ]; then
    echo "✓ Build successful"
    echo ""
    echo "=== Run with: ==="
    echo "  java -cp out com.ecommerce.Main"
else
    echo "✗ Build failed"
fi
