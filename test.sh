#!/bin/sh
# Compiles and runs all tests.
cd "$(dirname "$0")" || exit 1
javac -encoding UTF-8 -d out src/pow/*.java test/pow/*.java && java -cp out pow.AllTests
