#!/bin/sh
# Compiles and starts the program. Examples: ./run.sh   ./run.sh a   ./run.sh all
cd "$(dirname "$0")" || exit 1
javac -encoding UTF-8 -d out src/pow/*.java && java -cp out pow.Main "$@"
